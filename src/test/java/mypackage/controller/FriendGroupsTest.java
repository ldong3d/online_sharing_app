package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.Before;
import org.junit.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * FriendGroups, and the access checks of the other controllers that count groups (their
 * SQL), against an in-memory H2 database with the dev schema.
 */
public class FriendGroupsTest {

	private DriverManagerDataSource ds;
	private FriendGroups groups;

	@Before
	public void setUp() {
		ds = new DriverManagerDataSource("jdbc:h2:mem:friends-" + UUID.randomUUID()
				+ ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=RUNSCRIPT FROM 'classpath:db/dev-web.sql'");
		groups = new FriendGroups(ds);
	}

	private void sql(String sql, Object... params) throws SQLException {
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			for (int i = 0; i < params.length; i++) {
				ps.setObject(i + 1, params[i]);
			}
			ps.executeUpdate();
		}
	}

	private List<String> column(String sql, Object... params) throws SQLException {
		List<String> values = new ArrayList<String>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			for (int i = 0; i < params.length; i++) {
				ps.setObject(i + 1, params[i]);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					values.add(rs.getString(1));
				}
			}
		}
		return values;
	}

	private void shareFolderWithGroup(String owner, String path, long group) throws SQLException {
		sql(FileController.INSERT_GROUP_GRANT, owner, path, group, new Timestamp(System.currentTimeMillis()));
	}

	@Test
	@SuppressWarnings("unchecked")
	public void groupsHaveNamesAndFriends() throws Exception {
		long family = groups.create("alice", "Family");
		long work = groups.create("alice", "Work");
		groups.create("carol", "Carol's own");
		groups.addMember("alice", family, "bob");
		groups.addMember("alice", family, "dave");
		groups.addMember("alice", family, "bob"); // once
		groups.addMember("carol", family, "mallory"); // not carol's group: nothing

		List<Map<String, Object>> mine = groups.groupsOf("alice");
		assertEquals(List.of("Family", "Work"), mine.stream().map(g -> g.get("name")).toList());
		List<Map<String, Object>> members = (List<Map<String, Object>>) mine.get(0).get("members");
		assertEquals(List.of("bob", "dave"), members.stream().map(m -> m.get("user")).toList());
		assertEquals(List.of(), groups.members("alice", work));
		assertEquals(2, groups.count("alice"));

		assertEquals("Family", groups.nameOf("alice", family));
		assertNull(groups.nameOf("carol", family));
		assertTrue(groups.nameTaken("alice", "family", -1));
		assertFalse(groups.nameTaken("alice", "family", family)); // its own name
		assertFalse(groups.nameTaken("carol", "Family", -1));

		groups.rename("alice", family, "Relatives");
		groups.rename("carol", work, "Hacked");
		groups.removeMember("alice", family, "dave");
		groups.removeMember("carol", family, "bob"); // not carol's: nothing
		assertEquals("Relatives", groups.nameOf("alice", family));
		assertEquals("Work", groups.nameOf("alice", work));
		assertEquals(List.of("bob"), groups.members("alice", family));
	}

	@Test
	public void aFolderSharedWithAGroupIsReadableByItsFriendsOnly() throws Exception {
		long family = groups.create("alice", "Family");
		groups.addMember("alice", family, "bob");
		shareFolderWithGroup("alice", "home/trip", family);

		assertEquals(List.of("home/trip"), column(SharedController.GRANTED_PATHS, "alice", "bob", "alice", "bob"));
		assertEquals(List.of(), column(SharedController.GRANTED_PATHS, "alice", "dave", "alice", "dave"));
		assertEquals(List.of("alice"), column(SharedController.SHARED_WITH_ME, "bob", "bob"));

		// bob also gets a share of his own: listed by the query twice, the page shows it once
		sql(FileController.INSERT_GRANT, "alice", "home/trip", "bob", new Timestamp(System.currentTimeMillis()));
		assertEquals(List.of("home/trip"), column(SharedController.GRANTED_PATHS, "alice", "bob", "alice", "bob"));

		// the Share column counts users and groups
		groups.addMember("alice", family, "dave");
		assertEquals(List.of("home/trip"), column(FileController.COUNT_GRANTS, "alice", "home/%", "alice", "home/%"));
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(FileController.COUNT_GRANTS)) {
			ps.setString(1, "alice");
			ps.setString(2, "home/%");
			ps.setString(3, "alice");
			ps.setString(4, "home/%");
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				assertEquals("one user share and one group share", 2, rs.getInt("shares"));
			}
		}

		groups.removeMember("alice", family, "dave");
		groups.removeMember("alice", family, "bob");
		assertEquals("still shared with bob directly", List.of("home/trip"), column(SharedController.GRANTED_PATHS, "alice", "bob", "alice", "bob"));
		sql(FileController.DELETE_GRANT, "alice", "home/trip", "bob");
		assertEquals(List.of(), column(SharedController.GRANTED_PATHS, "alice", "bob", "alice", "bob"));
	}

	@Test
	public void onlyTheOwnersOwnGroupsCount() throws Exception {
		// mallory makes a group with herself in it and points a grant of alice's folder at it
		long theirs = groups.create("mallory", "Sneaky");
		groups.addMember("mallory", theirs, "mallory");
		shareFolderWithGroup("alice", "home/secret", theirs);
		sql(BlogController.INSERT_BLOG_GROUP_GRANT, "alice", theirs, new Timestamp(System.currentTimeMillis()));

		assertEquals(List.of(), column(SharedController.GRANTED_PATHS, "alice", "mallory", "alice", "mallory"));
		assertFalse(groups.blogSharedWith("alice", "mallory"));
	}

	@Test
	public void theBlogSharedWithAGroupFollowsWhoIsInIt() throws Exception {
		long family = groups.create("alice", "Family");
		groups.addMember("alice", family, "bob");
		sql(BlogController.INSERT_BLOG_GROUP_GRANT, "alice", family, new Timestamp(System.currentTimeMillis()));

		assertTrue(groups.blogSharedWith("alice", "bob"));
		assertFalse(groups.blogSharedWith("alice", "dave"));
		assertEquals(List.of("alice"), column(SharedController.BLOGS_SHARED_WITH_ME, "bob", "bob"));
		groups.addMember("alice", family, "dave");
		assertTrue("a friend added later gets it too", groups.blogSharedWith("alice", "dave"));
		groups.removeMember("alice", family, "bob");
		assertFalse(groups.blogSharedWith("alice", "bob"));
	}

	@Test
	public void deletingAGroupEndsWhatWasSharedWithIt() throws Exception {
		long family = groups.create("alice", "Family");
		long kept = groups.create("alice", "Kept");
		groups.addMember("alice", family, "bob");
		groups.addMember("alice", kept, "dave");
		shareFolderWithGroup("alice", "home/trip", family);
		shareFolderWithGroup("alice", "home/trip", kept);
		sql(BlogController.INSERT_BLOG_GROUP_GRANT, "alice", family, new Timestamp(System.currentTimeMillis()));

		groups.delete("carol", family); // not hers: nothing
		assertEquals("Family", groups.nameOf("alice", family));
		groups.delete("alice", family);

		assertNull(groups.nameOf("alice", family));
		assertEquals(List.of(), column("select member_name from friend_group_member where group_id=?", family));
		assertEquals(List.of(), column(SharedController.GRANTED_PATHS, "alice", "bob", "alice", "bob"));
		assertFalse(groups.blogSharedWith("alice", "bob"));
		assertEquals(List.of("home/trip"), column(SharedController.GRANTED_PATHS, "alice", "dave", "alice", "dave"));
	}

	@Test
	public void groupSharesFollowTheFolderWhenItIsRenamedOrDeleted() throws Exception {
		long family = groups.create("alice", "Family");
		groups.addMember("alice", family, "bob");
		shareFolderWithGroup("alice", "home/trip", family);
		shareFolderWithGroup("alice", "home/trip/day1", family);

		sql(FileController.REPATH_GROUP_GRANTS, "home/holiday", "home/trip".length() + 1, "alice", "home/trip", FileController.likeInside("home/trip"));
		assertEquals(List.of("home/holiday", "home/holiday/day1"),
				column("select folder_path from user_folder_group_grant order by folder_path"));

		sql(FileController.DELETE_GROUP_GRANTS_INSIDE, "alice", "home/holiday", FileController.likeInside("home/holiday"));
		assertEquals(List.of(), column("select folder_path from user_folder_group_grant"));
	}
}
