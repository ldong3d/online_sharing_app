package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.google.gson.Gson;

public class BlogControllerTest {

	private BlogController controller;
	private JdbcMocks db;
	private MockMvc mvc;
	private PreparedStatement byDate;
	private PreparedStatement byTopic;
	private PreparedStatement getPost;
	private PreparedStatement insert;
	private PreparedStatement update;
	private PreparedStatement rename;
	private PreparedStatement remove;

	private static final Timestamp POSTED = Timestamp.valueOf("2024-05-01 13:45:00");
	private static final Timestamp EDITED = Timestamp.valueOf("2024-05-02 08:05:09");

	@Before
	public void setUp() throws SQLException {
		controller = new BlogController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
		byDate = statementFor(BlogController.LIST_BY_DATE);
		byTopic = statementFor(BlogController.LIST_BY_TOPIC);
		getPost = statementFor(BlogController.GET_POST);
		insert = statementFor(BlogController.INSERT_POST);
		update = statementFor(BlogController.UPDATE_POST);
		rename = statementFor(BlogController.RENAME_POST);
		remove = statementFor(BlogController.DELETE_POST);
		when(byDate.executeQuery()).thenReturn(emptyResultSet());
		when(byTopic.executeQuery()).thenReturn(emptyResultSet());
		when(getPost.executeQuery()).thenReturn(emptyResultSet());
		when(remove.executeUpdate()).thenReturn(1);
		auth = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		grantExists = statementFor(BlogController.BLOG_GRANT_EXISTS);
		listGrants = statementFor(BlogController.LIST_BLOG_GRANTS);
		insertGrant = statementFor(BlogController.INSERT_BLOG_GRANT);
		deleteGrant = statementFor(BlogController.DELETE_BLOG_GRANT);
		when(grantExists.executeQuery()).thenReturn(emptyResultSet());
		directGrant = statementFor(BlogController.DIRECT_BLOG_GRANT_EXISTS);
		when(directGrant.executeQuery()).thenReturn(emptyResultSet());
		when(statementFor(BlogController.LIST_BLOG_GROUP_GRANTS).executeQuery()).thenReturn(emptyResultSet());
		when(listGrants.executeQuery()).thenReturn(emptyResultSet());
		userExists = mock(PreparedStatement.class);
		when(auth.connection.prepareStatement(BlogController.USER_EXISTS)).thenReturn(userExists);
		when(userExists.executeQuery()).thenReturn(resultSet(row("1", 1)));
		when(auth.connection.prepareStatement(BlogController.OWNER_NAME)).thenReturn(auth.preparedStatement);
		when(auth.preparedStatement.executeQuery()).thenReturn(resultSet(row("firstname", "Bob", "lastname", "Jones")));
	}

	private JdbcMocks auth;
	private PreparedStatement grantExists;
	private PreparedStatement directGrant;
	private PreparedStatement listGrants;
	private PreparedStatement insertGrant;
	private PreparedStatement deleteGrant;
	private PreparedStatement userExists;

	private PreparedStatement statementFor(String sql) throws SQLException {
		PreparedStatement ps = mock(PreparedStatement.class);
		when(db.connection.prepareStatement(sql)).thenReturn(ps);
		return ps;
	}

	private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder builder) {
		return builder.with(r -> {
			r.setRemoteUser("alice");
			return r;
		});
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, String body) {
		return as(builder).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	@SuppressWarnings("unchecked")
	private static List<Map<String, Object>> posts(MvcResult result) throws Exception {
		return (List<Map<String, Object>>) body(result).get("posts");
	}

	private static Map<String, Object> storedPost(String topic, String text) {
		return row("post_topic", topic, "post_date", POSTED, "modify_date", EDITED, "post_text", text);
	}

	// ----- pages -----

	@Test
	public void pagesReturnTheirViews() {
		assertEquals("blog", controller.getBlogPage());
		assertEquals("blogpost", controller.getBlogPostPage());
	}

	// ----- list -----

	@Test
	public void listsPostsOfADateRangeInclusive() throws Exception {
		when(byDate.executeQuery()).thenReturn(resultSet(storedPost("Trip &lt;day 1&gt;", "ignored")));

		MvcResult result = mvc.perform(as(get("/blog/posts")).param("from", "2024-05-01").param("to", "2024-05-03"))
				.andReturn();

		assertEquals(200, result.getResponse().getStatus());
		verify(byDate).setObject(1, "alice");
		verify(byDate).setObject(2, Timestamp.valueOf("2024-05-01 00:00:00"));
		verify(byDate).setObject(3, Timestamp.valueOf("2024-05-04 00:00:00"));
		Map<String, Object> post = posts(result).get(0);
		assertEquals("Trip <day 1>", post.get("topic"));
		assertEquals("alice", post.get("author"));
		assertEquals("2024-05-01T13:45:00", post.get("postDate"));
		assertEquals("2024-05-02T08:05:09", post.get("modifyDate"));
		assertFalse("the list leaves the text out", post.containsKey("text"));
	}

	@Test
	public void listDefaultsToToday() throws Exception {
		mvc.perform(as(get("/blog/posts")));

		verify(byDate).setObject(2, Timestamp.valueOf(LocalDate.now().atStartOfDay()));
		verify(byDate).setObject(3, Timestamp.valueOf(LocalDate.now().plusDays(1).atStartOfDay()));
	}

	@Test
	public void oneDayWhenOnlyFromIsGiven() throws Exception {
		mvc.perform(as(get("/blog/posts")).param("from", "2024-02-29"));

		verify(byDate).setObject(2, Timestamp.valueOf("2024-02-29 00:00:00"));
		verify(byDate).setObject(3, Timestamp.valueOf("2024-03-01 00:00:00"));
	}

	@Test
	public void searchMatchesEscapedTitlesWithWildcards() throws Exception {
		when(byTopic.executeQuery()).thenReturn(resultSet(storedPost("Tom&#039;s trip", "x")));

		MvcResult result = mvc.perform(as(get("/blog/posts")).param("search", " Tom's%trip ")).andReturn();

		verify(byTopic).setObject(2, "%Tom&#039;s%trip%");
		verify(byDate, never()).executeQuery();
		assertEquals("Tom's trip", posts(result).get(0).get("topic"));
	}

	@Test
	public void badDatesAreRejected() throws Exception {
		MvcResult bad = mvc.perform(as(get("/blog/posts")).param("from", "2024/05/01")).andReturn();
		MvcResult backwards = mvc.perform(as(get("/blog/posts")).param("from", "2024-05-03").param("to", "2024-05-01"))
				.andReturn();

		assertEquals(400, bad.getResponse().getStatus());
		assertEquals("Dates must look like 2010-12-31", body(bad).get("error"));
		assertEquals(400, backwards.getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void listClosesItsConnection() throws Exception {
		mvc.perform(as(get("/blog/posts")));

		verify(byDate).close();
		verify(db.connection).close();
	}

	@Test
	public void listFailureIsA500() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		MvcResult result = mvc.perform(as(get("/blog/posts"))).andReturn();

		assertEquals(500, result.getResponse().getStatus());
		assertEquals("Could not load posts", body(result).get("error"));
	}

	// ----- one post -----

	@Test
	public void getReturnsDecodedPostWithText() throws Exception {
		when(getPost.executeQuery()).thenReturn(resultSet(storedPost("A &#034;quote&#034;", "line 1\nC:&#92;temp &lt;b&gt;")));

		MvcResult result = mvc.perform(as(get("/blog/post")).param("topic", "A \"quote\"")).andReturn();

		verify(getPost).setString(1, "alice");
		verify(getPost).setString(2, "A &#034;quote&#034;");
		Map<String, Object> post = body(result);
		assertEquals("A \"quote\"", post.get("topic"));
		assertEquals("line 1\nC:\\temp <b>", post.get("text"));
	}

	@Test
	public void missingPostIsA404() throws Exception {
		MvcResult result = mvc.perform(as(get("/blog/post")).param("topic", "nope")).andReturn();

		assertEquals(404, result.getResponse().getStatus());
		assertEquals("This post does not exist", body(result).get("error"));
	}

	// ----- create -----

	@Test
	public void createStoresEscapedTitleAndText() throws Exception {
		MvcResult result = mvc.perform(json(post("/blog/post"), "{\"topic\":\" <Hi> \",\"text\":\"it's \\\"ok\\\"\"}"))
				.andReturn();

		assertEquals(201, result.getResponse().getStatus());
		assertEquals("<Hi>", body(result).get("topic"));
		verify(insert).setString(1, "alice");
		verify(insert).setString(2, "&lt;Hi&gt;");
		verify(insert).setString(5, "it&#039;s &#034;ok&#034;");
		verify(insert).setTimestamp(eq(3), any(Timestamp.class));
		verify(insert).setTimestamp(eq(4), any(Timestamp.class));
		verify(insert).executeUpdate();
	}

	@Test
	public void createRejectsDuplicateTitle() throws Exception {
		when(getPost.executeQuery()).thenReturn(resultSet(storedPost("Hi", "x")));

		MvcResult result = mvc.perform(json(post("/blog/post"), "{\"topic\":\"Hi\",\"text\":\"\"}")).andReturn();

		assertEquals(409, result.getResponse().getStatus());
		assertEquals("You already have a post with this title", body(result).get("error"));
		verify(insert, never()).executeUpdate();
	}

	@Test
	public void createRejectsBlankOrTooLongTitle() throws Exception {
		MvcResult blank = mvc.perform(json(post("/blog/post"), "{\"topic\":\"   \",\"text\":\"x\"}")).andReturn();
		// 60 quotes become 360 characters once escaped
		String quotes = new String(new char[60]).replace('\0', '"').replace("\"", "\\\"");
		MvcResult tooLong = mvc.perform(json(post("/blog/post"), "{\"topic\":\"" + quotes + "\",\"text\":\"x\"}")).andReturn();

		assertEquals(400, blank.getResponse().getStatus());
		assertEquals("Please type in a title", body(blank).get("error"));
		assertEquals(400, tooLong.getResponse().getStatus());
		assertEquals("The title is too long", body(tooLong).get("error"));
		verifyNoInteractions(db.dataSource);
	}

	// ----- update / rename -----

	@Test
	public void updateChangesTitleAndText() throws Exception {
		when(getPost.executeQuery()).thenReturn(resultSet(storedPost("Old", "x")), emptyResultSet());

		MvcResult result = mvc.perform(json(put("/blog/post").param("topic", "Old"), "{\"topic\":\"New\",\"text\":\"<p>\"}"))
				.andReturn();

		assertEquals(200, result.getResponse().getStatus());
		verify(update).setString(1, "New");
		verify(update).setTimestamp(eq(2), any(Timestamp.class));
		verify(update).setString(3, "&lt;p&gt;");
		verify(update).setString(4, "alice");
		verify(update).setString(5, "Old");
		verify(update).executeUpdate();
		verify(rename, never()).executeUpdate();
	}

	@Test
	public void updateWithoutTextOnlyRenames() throws Exception {
		when(getPost.executeQuery()).thenReturn(resultSet(storedPost("Old", "x")), emptyResultSet());

		mvc.perform(json(put("/blog/post").param("topic", "Old"), "{\"topic\":\"New\"}"));

		verify(rename).setString(1, "New");
		verify(rename).setString(3, "alice");
		verify(rename).setString(4, "Old");
		verify(rename).executeUpdate();
		verify(update, never()).executeUpdate();
	}

	@Test
	public void keepingTheSameTitleIsAllowed() throws Exception {
		when(getPost.executeQuery()).thenReturn(resultSet(storedPost("Same", "x")));

		MvcResult result = mvc.perform(json(put("/blog/post").param("topic", "Same"), "{\"topic\":\"Same\",\"text\":\"new\"}"))
				.andReturn();

		assertEquals(200, result.getResponse().getStatus());
		verify(update).executeUpdate();
	}

	@Test
	public void renamingOntoAnotherPostIsAConflict() throws Exception {
		when(getPost.executeQuery()).thenReturn(resultSet(storedPost("Old", "x")), resultSet(storedPost("Taken", "y")));

		MvcResult result = mvc.perform(json(put("/blog/post").param("topic", "Old"), "{\"topic\":\"Taken\"}")).andReturn();

		assertEquals(409, result.getResponse().getStatus());
		verify(rename, never()).executeUpdate();
	}

	@Test
	public void updatingAMissingPostIsA404() throws Exception {
		MvcResult result = mvc.perform(json(put("/blog/post").param("topic", "Gone"), "{\"topic\":\"New\"}")).andReturn();

		assertEquals(404, result.getResponse().getStatus());
		verify(rename, never()).executeUpdate();
	}

	// ----- delete -----

	@Test
	public void deleteRemovesThePost() throws Exception {
		MvcResult result = mvc.perform(as(delete("/blog/post")).param("topic", "<Hi>")).andReturn();

		assertEquals(200, result.getResponse().getStatus());
		verify(remove).setString(1, "alice");
		verify(remove).setString(2, "&lt;Hi&gt;");
		verify(db.connection).close();
	}

	@Test
	public void deletingAMissingPostIsA404() throws Exception {
		when(remove.executeUpdate()).thenReturn(0);

		MvcResult result = mvc.perform(as(delete("/blog/post")).param("topic", "Gone")).andReturn();

		assertEquals(404, result.getResponse().getStatus());
	}

	@Test
	public void valuesNeverGoIntoTheSqlText() throws Exception {
		mvc.perform(as(get("/blog/post")).param("topic", "x\" or \"1\"=\"1"));

		verify(db.connection, never()).createStatement();
		verify(db.connection, never()).prepareStatement(org.mockito.ArgumentMatchers.contains("x\""));
		verify(getPost).setString(2, "x&#034; or &#034;1&#034;=&#034;1");
		assertTrue(BlogController.GET_POST.endsWith("post_topic=?"));
	}

	// ----- sharing the blog -----

	@Test
	public void anotherUsersBlogIsReadableOnlyWhenShared() throws Exception {
		MvcResult refused = mvc.perform(as(get("/blog/posts")).param("owner", "bob")).andReturn();
		assertEquals(404, refused.getResponse().getStatus());
		assertEquals("This blog is not shared with you", body(refused).get("error"));
		verify(byDate, never()).executeQuery();

		when(grantExists.executeQuery()).thenReturn(resultSet(row("1", 1)));
		when(byDate.executeQuery()).thenReturn(resultSet(storedPost("Bob's trip", "x")));

		MvcResult allowed = mvc.perform(as(get("/blog/posts")).param("owner", "bob")).andReturn();

		assertEquals(200, allowed.getResponse().getStatus());
		verify(grantExists, org.mockito.Mockito.times(2)).setString(1, "bob"); // once per request
		verify(grantExists, org.mockito.Mockito.times(2)).setString(2, "alice");
		verify(byDate).setObject(1, "bob");
		assertEquals("bob", body(allowed).get("owner"));
		assertEquals("Jones  Bob", body(allowed).get("ownerName"));
		assertEquals("bob", posts(allowed).get(0).get("author"));
	}

	@Test
	public void aSharedPostCanBeReadButOthersNot() throws Exception {
		assertEquals(404, mvc.perform(as(get("/blog/post")).param("topic", "Trip").param("owner", "bob")).andReturn()
				.getResponse().getStatus());

		when(grantExists.executeQuery()).thenReturn(resultSet(row("1", 1)));
		when(getPost.executeQuery()).thenReturn(resultSet(storedPost("Trip", "day one")));
		MvcResult result = mvc.perform(as(get("/blog/post")).param("topic", "Trip").param("owner", "bob")).andReturn();

		assertEquals("day one", body(result).get("text"));
		verify(getPost).setString(1, "bob");
	}

	@Test
	public void readingYourOwnBlogNeedsNoShare() throws Exception {
		mvc.perform(as(get("/blog/posts")).param("owner", "alice"));

		verify(grantExists, never()).executeQuery();
		verify(byDate).setObject(1, "alice");
	}

	@Test
	public void unsafeOwnerNamesAreRefused() throws Exception {
		assertEquals(404, mvc.perform(as(get("/blog/posts")).param("owner", "../bob")).andReturn().getResponse().getStatus());
		verify(grantExists, never()).executeQuery();
	}

	@Test
	public void writingAlwaysGoesToYourOwnBlog() throws Exception {
		when(grantExists.executeQuery()).thenReturn(resultSet(row("1", 1)));

		mvc.perform(json(post("/blog/post").param("owner", "bob"), "{\"topic\":\"Mine\",\"text\":\"x\"}"));
		mvc.perform(as(delete("/blog/post")).param("topic", "Mine").param("owner", "bob"));

		verify(insert).setString(1, "alice");
		verify(remove).setString(1, "alice");
	}

	@Test
	public void sharingTheBlogRecordsAGrantOnce() throws Exception {
		MvcResult result = mvc.perform(json(post("/blog/grant"), "{\"user\":\" bob \"}")).andReturn();

		assertEquals(200, result.getResponse().getStatus());
		verify(userExists).setString(1, "bob");
		verify(insertGrant).setString(1, "alice");
		verify(insertGrant).setString(2, "bob");
		verify(insertGrant).setTimestamp(eq(3), any(Timestamp.class));

		when(directGrant.executeQuery()).thenReturn(resultSet(row("1", 1)));
		mvc.perform(json(post("/blog/grant"), "{\"user\":\"bob\"}"));
		verify(insertGrant).executeUpdate(); // still only the first time
	}

	@Test
	public void sharingChecksTheUser() throws Exception {
		when(userExists.executeQuery()).thenReturn(emptyResultSet());
		MvcResult unknown = mvc.perform(json(post("/blog/grant"), "{\"user\":\"nobody\"}")).andReturn();
		MvcResult self = mvc.perform(json(post("/blog/grant"), "{\"user\":\"alice\"}")).andReturn();
		MvcResult blank = mvc.perform(json(post("/blog/grant"), "{\"user\":\" \"}")).andReturn();

		assertEquals(404, unknown.getResponse().getStatus());
		assertEquals("There is no user called nobody", body(unknown).get("error"));
		assertEquals("This is your own blog", body(self).get("error"));
		assertEquals("Please type in a username", body(blank).get("error"));
		verify(insertGrant, never()).executeUpdate();
	}

	@Test
	@SuppressWarnings("unchecked")
	public void listsAndStopsTheSharing() throws Exception {
		when(listGrants.executeQuery()).thenReturn(resultSet(row("shared_with", "bob", "share_date", EDITED)));

		Map<String, Object> grants = body(mvc.perform(as(get("/blog/grants"))).andReturn());
		mvc.perform(json(post("/blog/revoke"), "{\"user\":\"bob\"}"));

		assertEquals("bob", ((List<Map<String, Object>>) grants.get("grants")).get(0).get("user"));
		verify(listGrants).setString(1, "alice");
		verify(deleteGrant).setString(1, "alice");
		verify(deleteGrant).setString(2, "bob");
		verify(deleteGrant).executeUpdate();
	}

	// ----- live updates -----

	private static MockHttpServletRequestBuilder asUser(MockHttpServletRequestBuilder builder, String user) {
		return builder.with(r -> {
			r.setRemoteUser(user);
			return r;
		});
	}

	/** The stream's text once it contains what, waiting for the background sender. */
	private static String streamed(MvcResult stream, String what) throws Exception {
		for (int i = 0; i < 100 && !stream.getResponse().getContentAsString().contains(what); i++) {
			Thread.sleep(20);
		}
		return stream.getResponse().getContentAsString();
	}

	@Test
	public void savesReturnTheStoredPostAndReachOpenPages() throws Exception {
		LiveEvents events = new LiveEvents();
		ReflectionTestUtils.setField(controller, "events", events);
		try {
			MvcResult stream = mvc.perform(as(get("/blog/events"))).andReturn();
			assertTrue(stream.getRequest().isAsyncStarted());
			assertEquals(1, events.openStreams(LiveEvents.blog("alice")));
			assertTrue(streamed(stream, "event:ready").contains("event:ready"));

			// the title is free, then the saved post is read back
			when(getPost.executeQuery()).thenReturn(emptyResultSet(), resultSet(storedPost("Trip", "Day one")));
			MvcResult saved = mvc.perform(json(post("/blog/post"), "{\"topic\":\"Trip\",\"text\":\"Day one\"}")
					.header("X-Client-Id", "page-1")).andReturn();

			assertEquals("Day one", ((Map<?, ?>) body(saved).get("post")).get("text"));
			String text = streamed(stream, "event:post");
			assertTrue(text, text.contains("event:post"));
			assertTrue(text, text.contains("\"type\":\"created\""));
			assertTrue(text, text.contains("\"text\":\"Day one\""));
			assertTrue(text, text.contains("\"client\":\"page-1\""));

			mvc.perform(as(delete("/blog/post")).param("topic", "Trip"));
			assertTrue(streamed(stream, "deleted").contains("\"type\":\"deleted\",\"topic\":\"Trip\""));
		} finally {
			events.stop();
		}
	}

	@Test
	public void onlyReadersOfTheBlogGetItsStreamAndStoppingTheShareEndsIt() throws Exception {
		LiveEvents events = new LiveEvents();
		ReflectionTestUtils.setField(controller, "events", events);
		try {
			MvcResult refused = mvc.perform(asUser(get("/blog/events").param("owner", "alice"), "carol")).andReturn();
			assertEquals(404, refused.getResponse().getStatus());
			assertFalse(refused.getRequest().isAsyncStarted());
			assertEquals(0, events.openStreams(LiveEvents.blog("alice")));

			when(grantExists.executeQuery()).thenReturn(resultSet(row("1", 1)));
			MvcResult reader = mvc.perform(asUser(get("/blog/events").param("owner", "alice"), "bob")).andReturn();
			mvc.perform(as(get("/blog/events")));
			assertTrue(reader.getRequest().isAsyncStarted());
			assertEquals(2, events.openStreams(LiveEvents.blog("alice")));

			mvc.perform(json(post("/blog/revoke"), "{\"user\":\"bob\"}"));

			assertEquals("bob's page is closed, alice's own stays", 1, events.openStreams(LiveEvents.blog("alice")));
		} finally {
			events.stop();
		}
	}

	// ----- undo a delete: the post comes back with its first post date -----

	@Test
	public void aRestoredPostKeepsItsFirstPostDate() throws Exception {
		mvc.perform(json(post("/blog/post"), "{\"topic\":\"Old\",\"text\":\"x\",\"postDate\":\"2024-01-02T03:04:05\"}"));

		verify(insert).setTimestamp(3, Timestamp.valueOf("2024-01-02 03:04:05"));
	}

	@Test
	public void postDatesInTheFutureOrUnreadableMeanNow() {
		Timestamp now = Timestamp.valueOf("2026-12-05 10:00:00");

		assertEquals(now, BlogController.postedOn(null, now));
		assertEquals(now, BlogController.postedOn("", now));
		assertEquals(now, BlogController.postedOn("yesterday", now));
		assertEquals(now, BlogController.postedOn("2030-01-01T00:00:00", now));
		assertEquals(Timestamp.valueOf("2026-12-04 09:00:00"), BlogController.postedOn("2026-12-04T09:00:00", now));
	}

	// ----- sharing with a group of friends -----

	@Test
	@SuppressWarnings("unchecked")
	public void theBlogIsSharedWithAGroupOfYours() throws Exception {
		FriendGroups groups = mock(FriendGroups.class);
		ReflectionTestUtils.setField(controller, "groups", groups);
		when(groups.nameOf("alice", 5)).thenReturn("Family");
		PreparedStatement groupExists = statementFor(BlogController.BLOG_GROUP_GRANT_EXISTS);
		when(groupExists.executeQuery()).thenReturn(emptyResultSet());
		PreparedStatement insertGroup = statementFor(BlogController.INSERT_BLOG_GROUP_GRANT);
		when(statementFor(BlogController.LIST_BLOG_GROUP_GRANTS).executeQuery())
				.thenReturn(resultSet(row("group_id", 5L, "name", "Family", "share_date", EDITED)));

		MvcResult shared = mvc.perform(json(post("/blog/grant"), "{\"group\":\"5\"}")).andReturn();
		MvcResult notMine = mvc.perform(json(post("/blog/grant"), "{\"group\":\"6\"}")).andReturn();
		Map<String, Object> grants = body(mvc.perform(as(get("/blog/grants"))).andReturn());

		assertEquals(200, shared.getResponse().getStatus());
		verify(insertGroup).setString(1, "alice");
		verify(insertGroup).setLong(2, 5);
		verify(insertGroup).executeUpdate(); // not for group 6
		assertEquals(404, notMine.getResponse().getStatus());
		assertEquals("There is no such group of yours", body(notMine).get("error"));
		assertEquals("Family", ((List<Map<String, Object>>) grants.get("groups")).get(0).get("name"));
	}

	@Test
	public void stoppingAGroupShareClosesTheBlogPagesOfThoseWhoLostIt() throws Exception {
		FriendGroups groups = mock(FriendGroups.class);
		LiveEvents events = mock(LiveEvents.class);
		ReflectionTestUtils.setField(controller, "groups", groups);
		ReflectionTestUtils.setField(controller, "events", events);
		when(groups.members("alice", 5)).thenReturn(List.of("bob", "carol"));
		PreparedStatement deleteGroup = statementFor(BlogController.DELETE_BLOG_GROUP_GRANT);
		// carol can still read it (shared with her directly), bob cannot
		when(grantExists.executeQuery()).thenAnswer(i -> emptyResultSet());
		org.mockito.Mockito.doAnswer(i -> {
			when(grantExists.executeQuery()).thenAnswer(j -> "carol".equals(i.getArgument(1)) ? resultSet(row("1", 1)) : emptyResultSet());
			return null;
		}).when(grantExists).setString(org.mockito.ArgumentMatchers.eq(2), org.mockito.ArgumentMatchers.anyString());

		mvc.perform(json(post("/blog/revoke"), "{\"group\":\"5\"}"));

		verify(deleteGroup).setLong(2, 5);
		verify(events).drop(LiveEvents.blog("alice"), "bob");
		verify(events, never()).drop(LiveEvents.blog("alice"), "carol");
	}
}
