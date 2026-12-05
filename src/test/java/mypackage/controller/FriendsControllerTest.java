package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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

/** My Friends: what the group requests accept, and who they reach. FriendGroups is a mock. */
public class FriendsControllerTest {

	private static final long FAMILY = 5;

	private FriendGroups groups;
	private JdbcMocks auth;
	private PreparedStatement userExists;
	private LiveEvents events;
	private MockMvc mvc;

	@Before
	public void setUp() throws Exception {
		FriendsController controller = new FriendsController();
		groups = mock(FriendGroups.class);
		auth = new JdbcMocks();
		events = mock(LiveEvents.class);
		ReflectionTestUtils.setField(controller, "groups", groups);
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		ReflectionTestUtils.setField(controller, "events", events);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();

		when(groups.nameOf("alice", FAMILY)).thenReturn("Family");
		when(groups.members("alice", FAMILY)).thenReturn(List.of("bob", "carol"));
		Map<String, Object> bob = new LinkedHashMap<String, Object>();
		bob.put("user", "bob");
		Map<String, Object> family = new LinkedHashMap<String, Object>();
		family.put("id", FAMILY);
		family.put("name", "Family");
		family.put("members", new ArrayList<Map<String, Object>>(List.of(bob)));
		when(groups.groupsOf("alice")).thenAnswer(i -> List.of(family));

		userExists = mock(PreparedStatement.class);
		when(auth.connection.prepareStatement(FriendsController.USER_EXISTS)).thenReturn(userExists);
		when(userExists.executeQuery()).thenAnswer(i -> resultSet(row("1", 1)));
		when(auth.connection.prepareStatement(FriendsController.OWNER_NAME)).thenReturn(auth.preparedStatement);
		when(auth.preparedStatement.executeQuery()).thenAnswer(i -> resultSet(row("firstname", "Bob", "lastname", "Brown")));
	}

	private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder builder) {
		return builder.with(r -> {
			r.setRemoteUser("alice");
			return r;
		});
	}

	private MvcResult send(MockHttpServletRequestBuilder builder, String json) throws Exception {
		return mvc.perform(as(builder).contentType(MediaType.APPLICATION_JSON).content(json)).andReturn();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	private static String error(MvcResult result) throws Exception {
		return (String) body(result).get("error");
	}

	@Test
	public void theFriendsPage() {
		assertEquals("friends", new FriendsController().getFriendsPage());
	}

	@Test
	@SuppressWarnings("unchecked")
	public void listsMyGroupsWithTheirFriendsNames() throws Exception {
		Map<String, Object> list = body(mvc.perform(as(get("/friends/groups"))).andReturn());

		Map<String, Object> family = ((List<Map<String, Object>>) list.get("groups")).get(0);
		Map<String, Object> bob = ((List<Map<String, Object>>) family.get("members")).get(0);
		assertEquals("Family", family.get("name"));
		assertEquals("Brown  Bob", bob.get("name"));
	}

	@Test
	public void groupsNeedADistinctName() throws Exception {
		when(groups.nameTaken("alice", "Work", -1)).thenReturn(true);

		assertEquals(201, send(post("/friends/group"), "{\"name\":\" Hiking \"}").getResponse().getStatus());
		verify(groups).create("alice", "Hiking");
		assertEquals("Please type in a name for the group", error(send(post("/friends/group"), "{\"name\":\"  \"}")));
		assertEquals("You already have a group called Work", error(send(post("/friends/group"), "{\"name\":\"Work\"}")));
		assertEquals(400, send(post("/friends/group"), "{\"name\":\"" + "x".repeat(101) + "\"}").getResponse().getStatus());

		when(groups.count("alice")).thenReturn(FriendsController.MAX_GROUPS);
		assertEquals("You can have at most 50 groups", error(send(post("/friends/group"), "{\"name\":\"One more\"}")));
	}

	@Test
	public void onlyYourOwnGroupsCanBeChanged() throws Exception {
		MvcResult[] tries = { send(put("/friends/group").param("id", "99"), "{\"name\":\"x\"}"),
				mvc.perform(as(delete("/friends/group")).param("id", "99")).andReturn(),
				send(post("/friends/member").param("group", "99"), "{\"user\":\"bob\"}"),
				mvc.perform(as(delete("/friends/member")).param("group", "99").param("user", "bob")).andReturn() };
		for (MvcResult result : tries) {
			assertEquals(404, result.getResponse().getStatus());
			assertEquals(FriendsController.NO_GROUP, error(result));
		}
		verify(groups, never()).delete(anyString(), anyLong());
		verify(groups, never()).addMember(anyString(), anyLong(), anyString());
	}

	@Test
	public void friendsMustBeOtherRegisteredUsers() throws Exception {
		assertEquals(200, send(post("/friends/member").param("group", "5"), "{\"user\":\" dave \"}").getResponse().getStatus());
		verify(groups).addMember("alice", FAMILY, "dave");

		assertEquals("You cannot add yourself", error(send(post("/friends/member").param("group", "5"), "{\"user\":\"alice\"}")));
		assertEquals("Please type in a username", error(send(post("/friends/member").param("group", "5"), "{\"user\":\"\"}")));
		when(userExists.executeQuery()).thenReturn(emptyResultSet());
		assertEquals("There is no user called nobody", error(send(post("/friends/member").param("group", "5"), "{\"user\":\"nobody\"}")));
	}

	@Test
	public void removingAFriendClosesTheirBlogPageUnlessStillShared() throws Exception {
		when(groups.blogSharedWith("alice", "carol")).thenReturn(true); // shared with carol directly too

		mvc.perform(as(delete("/friends/member")).param("group", "5").param("user", "bob"));
		mvc.perform(as(delete("/friends/member")).param("group", "5").param("user", "carol"));

		verify(groups).removeMember("alice", FAMILY, "bob");
		verify(events).drop(LiveEvents.blog("alice"), "bob");
		verify(events, never()).drop(LiveEvents.blog("alice"), "carol");
	}

	@Test
	public void deletingAGroupClosesItsFriendsBlogPages() throws Exception {
		mvc.perform(as(delete("/friends/group")).param("id", "5"));

		verify(groups).delete("alice", FAMILY);
		verify(events).drop(LiveEvents.blog("alice"), "bob");
		verify(events).drop(LiveEvents.blog("alice"), "carol");
	}
}
