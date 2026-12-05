package mypackage.controller;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Groups of friends (tables friend_group and friend_group_member). Each user makes their
 * own groups and puts other users in them; a folder or the blog shared with a group
 * (user_folder_group_grant, user_blog_group_grant) is shared with whoever is in the group
 * at the time, so adding or removing a friend gives or takes away that access.
 * <p>
 * The checks that use the groups live with what they protect: FileController and
 * SharedController for folders, BlogController for the blog (their SQL joins the group
 * tables, and only counts a group that belongs to the owner of what is shared).
 */
@Component
public class FriendGroups {

	/** Joins a group grant (alias g) to the members of the group, only if the group is the owner's. */
	static final String MEMBERS_OF_GRANT = " join friend_group f on f.group_id=g.group_id and f.owner_name=g.owner_name"
			+ " join friend_group_member m on m.group_id=g.group_id";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	public FriendGroups() {
	}

	FriendGroups(DataSource ds) {
		this.ds = ds;
	}

	private static Timestamp now() {
		return new Timestamp(System.currentTimeMillis());
	}

	private static String iso(Timestamp time) {
		return time == null ? null : new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(time);
	}

	private static int update(Connection con, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			for (int i = 0; i < params.length; i++) {
				ps.setObject(i + 1, params[i]);
			}
			return ps.executeUpdate();
		}
	}

	/** [{id, name, members: [{user, date}]}], by name. */
	public List<Map<String, Object>> groupsOf(String owner) throws SQLException {
		List<Map<String, Object>> groups = new ArrayList<Map<String, Object>>();
		Map<Long, List<Map<String, Object>>> members = new LinkedHashMap<Long, List<Map<String, Object>>>();
		try (Connection con = ds.getConnection()) {
			try (PreparedStatement ps = con.prepareStatement("select group_id,name from friend_group where owner_name=? order by name,group_id")) {
				ps.setString(1, owner);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						Map<String, Object> group = new LinkedHashMap<String, Object>();
						List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
						group.put("id", rs.getLong("group_id"));
						group.put("name", rs.getString("name"));
						group.put("members", list);
						members.put(rs.getLong("group_id"), list);
						groups.add(group);
					}
				}
			}
			try (PreparedStatement ps = con.prepareStatement("select m.group_id,m.member_name,m.add_date from friend_group_member m"
					+ " join friend_group f on f.group_id=m.group_id where f.owner_name=? order by m.member_name")) {
				ps.setString(1, owner);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						Map<String, Object> member = new LinkedHashMap<String, Object>();
						member.put("user", rs.getString("member_name"));
						member.put("date", iso(rs.getTimestamp("add_date")));
						members.get(rs.getLong("group_id")).add(member);
					}
				}
			}
		}
		return groups;
	}

	/** The name of owner's group, or null when there is no such group of theirs. */
	public String nameOf(String owner, long groupId) throws SQLException {
		try (Connection con = ds.getConnection();
				PreparedStatement ps = con.prepareStatement("select name from friend_group where group_id=? and owner_name=?")) {
			ps.setLong(1, groupId);
			ps.setString(2, owner);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getString(1) : null;
			}
		}
	}

	/** True when owner already has a group called name (ignoring case), other than except. */
	public boolean nameTaken(String owner, String name, long except) throws SQLException {
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(
				"select 1 from friend_group where owner_name=? and lower(name)=lower(?) and group_id<>?")) {
			ps.setString(1, owner);
			ps.setString(2, name);
			ps.setLong(3, except);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	public int count(String owner) throws SQLException {
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement("select count(*) from friend_group where owner_name=?")) {
			ps.setString(1, owner);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		}
	}

	public long create(String owner, String name) throws SQLException {
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(
				"insert into friend_group(owner_name,name,create_date) values(?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, owner);
			ps.setString(2, name);
			ps.setTimestamp(3, now());
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return keys.getLong(1);
			}
		}
	}

	public void rename(String owner, long groupId, String name) throws SQLException {
		try (Connection con = ds.getConnection()) {
			update(con, "update friend_group set name=? where group_id=? and owner_name=?", name, groupId, owner);
		}
	}

	/** Who is in owner's group. */
	public List<String> members(String owner, long groupId) throws SQLException {
		List<String> users = new ArrayList<String>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement("select m.member_name from friend_group_member m"
				+ " join friend_group f on f.group_id=m.group_id where m.group_id=? and f.owner_name=? order by m.member_name")) {
			ps.setLong(1, groupId);
			ps.setString(2, owner);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					users.add(rs.getString(1));
				}
			}
		}
		return users;
	}

	/** The group, its members, and everything shared with it. */
	public void delete(String owner, long groupId) throws SQLException {
		try (Connection con = ds.getConnection()) {
			boolean auto = con.getAutoCommit();
			con.setAutoCommit(false);
			try {
				if (update(con, "delete from friend_group where group_id=? and owner_name=?", groupId, owner) > 0) {
					update(con, "delete from friend_group_member where group_id=?", groupId);
					update(con, "delete from user_folder_group_grant where group_id=? and owner_name=?", groupId, owner);
					update(con, "delete from user_blog_group_grant where group_id=? and owner_name=?", groupId, owner);
				}
				con.commit();
			} catch (SQLException | RuntimeException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(auto);
			}
		}
	}

	/** Puts user in owner's group (once). */
	public void addMember(String owner, long groupId, String user) throws SQLException {
		if (nameOf(owner, groupId) == null || members(owner, groupId).contains(user)) {
			return;
		}
		try (Connection con = ds.getConnection()) {
			update(con, "insert into friend_group_member(group_id,member_name,add_date) values(?,?,?)", groupId, user, now());
		}
	}

	public void removeMember(String owner, long groupId, String user) throws SQLException {
		if (nameOf(owner, groupId) == null) {
			return;
		}
		try (Connection con = ds.getConnection()) {
			update(con, "delete from friend_group_member where group_id=? and member_name=?", groupId, user);
		}
	}

	/** Whether owner's blog is shared with reader, directly or through one of owner's groups. */
	public boolean blogSharedWith(String owner, String reader) throws SQLException {
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(BlogController.BLOG_GRANT_EXISTS)) {
			ps.setString(1, owner);
			ps.setString(2, reader);
			ps.setString(3, owner);
			ps.setString(4, reader);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}
}
