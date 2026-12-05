package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.google.gson.Gson;

/** Booking, answering and cancelling events: who may do what, and what is accepted. EventStore is a mock. */
public class EventsControllerTest {

	private static final String TOMORROW_10 = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0).toString();
	private static final String TOMORROW_11 = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0).withSecond(0).withNano(0).toString();

	private EventStore store;
	private FriendGroups groups;
	private LiveEvents live;
	private PreparedStatement userExists;
	private MockMvc mvc;

	@Before
	public void setUp() throws Exception {
		EventsController controller = new EventsController();
		store = mock(EventStore.class);
		groups = mock(FriendGroups.class);
		live = mock(LiveEvents.class);
		JdbcMocks auth = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "store", store);
		ReflectionTestUtils.setField(controller, "groups", groups);
		ReflectionTestUtils.setField(controller, "events", live);
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();

		userExists = mock(PreparedStatement.class);
		when(auth.connection.prepareStatement(EventsController.USER_EXISTS)).thenReturn(userExists);
		when(userExists.executeQuery()).thenAnswer(i -> resultSet(row("1", 1)));
		when(auth.connection.prepareStatement(EventsController.USER_NAME)).thenReturn(auth.preparedStatement);
		when(auth.preparedStatement.executeQuery()).thenAnswer(i -> resultSet(row("firstname", "Some", "lastname", "One")));
		when(groups.nameOf("alice", 5)).thenReturn("Family");
		when(groups.members("alice", 5)).thenReturn(List.of("carol", "dave", "alice"));
		when(store.create(anyString(), anyString(), any(), any(), any(), any(), any())).thenReturn(42L);
	}

	private MvcResult send(String user, MockHttpServletRequestBuilder builder, String json) throws Exception {
		return mvc.perform(builder.with(r -> {
			r.setRemoteUser(user);
			return r;
		}).contentType(MediaType.APPLICATION_JSON).content(json)).andReturn();
	}

	private MvcResult book(String json) throws Exception {
		return send("alice", post("/events/event"), json);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	private static String error(MvcResult result) throws Exception {
		return (String) body(result).get("error");
	}

	private static Map<String, Object> event(long id, String organizer, String start, String end, String status, String... invites) {
		Map<String, Object> event = new LinkedHashMap<String, Object>();
		event.put("id", id);
		event.put("organizer", organizer);
		event.put("title", "Event " + id);
		event.put("start", start);
		event.put("end", end);
		event.put("status", status);
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		for (int i = 0; i < invites.length; i += 2) {
			Map<String, Object> invite = new LinkedHashMap<String, Object>();
			invite.put("user", invites[i]);
			invite.put("status", invites[i + 1]);
			list.add(invite);
		}
		event.put("invites", list);
		return event;
	}

	// ----- booking -----

	@Test
	@SuppressWarnings("unchecked")
	public void bookingInvitesUsersAndEveryoneInAGroup() throws Exception {
		MvcResult result = book("{\"title\":\" Kickoff \",\"place\":\"Room 3\",\"notes\":\"Ideas\",\"start\":\"" + TOMORROW_10 + "\",\"end\":\""
				+ TOMORROW_11 + "\",\"invitees\":[\" bob \",\"carol\"],\"groups\":[5]}");

		assertEquals(201, result.getResponse().getStatus());
		ArgumentCaptor<Collection<String>> invited = ArgumentCaptor.forClass(Collection.class);
		verify(store).create(eq("alice"), eq("Kickoff"), eq("Room 3"), eq("Ideas"), eq(Timestamp.valueOf(LocalDateTime.parse(TOMORROW_10))),
				eq(Timestamp.valueOf(LocalDateTime.parse(TOMORROW_11))), invited.capture());
		assertEquals(List.of("bob", "carol", "dave"), new ArrayList<String>(invited.getValue())); // once each, not alice
		assertEquals(List.of("bob", "carol", "dave"), body(result).get("invited"));
		for (String user : new String[] { "alice", "bob", "carol", "dave" }) {
			verify(live).publish(eq(LiveEvents.eventsOf(user)), any());
		}
	}

	@Test
	public void bookingChecksTheEvent() throws Exception {
		String times = "\"start\":\"" + TOMORROW_10 + "\",\"end\":\"" + TOMORROW_11 + "\"";
		String past = LocalDateTime.now().minusDays(1).withSecond(0).withNano(0).toString();
		String[][] cases = {
				{ "{\"title\":\" \"," + times + ",\"invitees\":[\"bob\"]}", "Please type in a title for the event" },
				{ "{\"title\":\"x\",\"start\":\"tomorrow\",\"end\":\"" + TOMORROW_11 + "\",\"invitees\":[\"bob\"]}",
						"Please give the start and end, as yyyy-mm-ddThh:mm" },
				{ "{\"title\":\"x\",\"start\":\"" + TOMORROW_11 + "\",\"end\":\"" + TOMORROW_10 + "\",\"invitees\":[\"bob\"]}",
						"The event must end after it starts" },
				{ "{\"title\":\"x\",\"start\":\"" + past + "\",\"end\":\"" + TOMORROW_10 + "\",\"invitees\":[\"bob\"]}",
						"The event cannot start in the past" },
				{ "{\"title\":\"x\",\"start\":\"" + TOMORROW_10 + "\",\"end\":\"" + LocalDateTime.parse(TOMORROW_10).plusDays(15)
						+ "\",\"invitees\":[\"bob\"]}", "An event can last at most 14 days" },
				{ "{\"title\":\"x\"," + times + ",\"invitees\":[]}", "Please invite at least one person" },
				{ "{\"title\":\"x\"," + times + ",\"invitees\":[\"alice\"]}", "You are the organizer: you don't need inviting" },
				{ "{\"title\":\"x\"," + times + ",\"groups\":[6]}", "There is no such group of yours" },
				{ "{\"title\":\"" + "x".repeat(256) + "\"," + times + ",\"invitees\":[\"bob\"]}", "The title, place or notes are too long" } };
		for (String[] c : cases) {
			assertEquals(c[0], c[1], error(book(c[0])));
		}
		when(userExists.executeQuery()).thenReturn(emptyResultSet());
		assertEquals("There is no user called nobody", error(book("{\"title\":\"x\"," + times + ",\"invitees\":[\"nobody\"]}")));
		verify(store, never()).create(anyString(), anyString(), any(), any(), any(), any(), any());
	}

	// ----- answering and cancelling -----

	@Test
	public void inviteesConfirmOrDecline() throws Exception {
		when(store.find(7)).thenReturn(event(7, "alice", TOMORROW_10, TOMORROW_11, "booked", "bob", "waiting", "carol", "waiting"));

		assertEquals(200, send("bob", post("/events/reply").param("id", "7"), "{\"answer\":\"confirmed\"}").getResponse().getStatus());
		send("carol", post("/events/reply").param("id", "7"), "{\"answer\":\"declined\"}");

		verify(store).reply(7, "bob", "confirmed");
		verify(store).reply(7, "carol", "declined");
		verify(live, org.mockito.Mockito.atLeastOnce()).publish(eq(LiveEvents.eventsOf("alice")), any()); // the organizer sees it
		assertEquals("Please confirm or decline", error(send("bob", post("/events/reply").param("id", "7"), "{\"answer\":\"maybe\"}")));
		assertEquals("You are the organizer of this event", error(send("alice", post("/events/reply").param("id", "7"), "{\"answer\":\"confirmed\"}")));
		MvcResult stranger = send("mallory", post("/events/reply").param("id", "7"), "{\"answer\":\"confirmed\"}");
		assertEquals(404, stranger.getResponse().getStatus());
		verify(store, never()).reply(anyLong(), eq("mallory"), anyString());
	}

	@Test
	public void noAnswersToCancelledOrPastEvents() throws Exception {
		String yesterday = LocalDateTime.now().minusDays(1).withSecond(0).withNano(0).toString();
		when(store.find(7)).thenReturn(event(7, "alice", TOMORROW_10, TOMORROW_11, "cancelled", "bob", "waiting"));
		when(store.find(8)).thenReturn(event(8, "alice", yesterday, LocalDateTime.parse(yesterday).plusHours(1).toString(), "booked", "bob", "waiting"));

		MvcResult cancelled = send("bob", post("/events/reply").param("id", "7"), "{\"answer\":\"confirmed\"}");
		assertEquals(409, cancelled.getResponse().getStatus());
		assertEquals("This event has been cancelled", error(cancelled));
		assertEquals("This event is over", error(send("bob", post("/events/reply").param("id", "8"), "{\"answer\":\"confirmed\"}")));
		assertEquals("This event is over", error(send("alice", post("/events/cancel").param("id", "8"), "")));
		verify(store, never()).reply(anyLong(), anyString(), anyString());
	}

	@Test
	public void onlyTheOrganizerCancels() throws Exception {
		when(store.find(7)).thenReturn(event(7, "alice", TOMORROW_10, TOMORROW_11, "booked", "bob", "confirmed"));

		MvcResult invitee = send("bob", post("/events/cancel").param("id", "7"), "");
		MvcResult stranger = send("mallory", post("/events/cancel").param("id", "7"), "");
		MvcResult organizer = send("alice", post("/events/cancel").param("id", "7"), "");

		assertEquals(403, invitee.getResponse().getStatus());
		assertEquals("Only the organizer can cancel the event", error(invitee));
		assertEquals(404, stranger.getResponse().getStatus());
		assertEquals(200, organizer.getResponse().getStatus());
		verify(store).cancel(7);
		verify(live).publish(eq(LiveEvents.eventsOf("bob")), any());
	}

	// ----- the list -----

	@Test
	@SuppressWarnings("unchecked")
	public void theListSaysWhoIsComingAndWhatOverlaps() throws Exception {
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		list.add(event(1, "alice", TOMORROW_10, TOMORROW_11, "booked", "bob", "waiting"));
		list.add(event(2, "carol", LocalDateTime.parse(TOMORROW_10).plusMinutes(30).toString(), LocalDateTime.parse(TOMORROW_11).plusHours(1).toString(),
				"booked", "alice", "confirmed"));
		list.add(event(3, "dave", TOMORROW_10, TOMORROW_11, "booked", "alice", "declined")); // not going: no clash
		list.add(event(4, "dave", TOMORROW_10, TOMORROW_11, "cancelled", "alice", "confirmed")); // cancelled: no clash
		list.add(event(5, "erin", TOMORROW_11, LocalDateTime.parse(TOMORROW_11).plusHours(1).toString(), "booked", "alice", "waiting"));
		when(store.eventsFor("alice", false)).thenReturn(list);

		List<Map<String, Object>> events = (List<Map<String, Object>>) body(mvc.perform(get("/events/list").with(r -> {
			r.setRemoteUser("alice");
			return r;
		})).andReturn()).get("events");

		assertEquals(true, events.get(0).get("mine"));
		assertNull(events.get(0).get("myAnswer"));
		assertEquals("One  Some", events.get(0).get("organizerName"));
		assertEquals(false, events.get(1).get("mine"));
		assertEquals("confirmed", events.get(1).get("myAnswer"));
		assertEquals(List.of("Event 2"), events.get(0).get("overlaps"));
		assertEquals(List.of("Event 1", "Event 5"), events.get(1).get("overlaps"));
		assertEquals(List.of(), events.get(2).get("overlaps"));
		assertEquals(List.of(), events.get(3).get("overlaps"));
		assertEquals("ends 11:00 and starts 11:00 do not clash", List.of("Event 2"), events.get(4).get("overlaps"));
		assertEquals("One  Some", ((List<Map<String, Object>>) events.get(0).get("invites")).get(0).get("name"));
	}

	@Test
	public void thePageAndTimes() {
		assertEquals("events", new EventsController().getEventsPage());
		assertEquals(LocalDateTime.of(2026, 12, 18, 10, 0), EventsController.time("2026-12-18T10:00:59"));
		assertNull(EventsController.time("18/12/2026 10:00"));
		assertNull(EventsController.time(null));
	}
}
