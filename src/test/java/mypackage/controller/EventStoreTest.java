package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** EventStore against an in-memory H2 database with the dev schema (db/dev-web.sql). */
public class EventStoreTest {

	private EventStore store;

	@Before
	public void setUp() {
		store = new EventStore(new DriverManagerDataSource("jdbc:h2:mem:events-" + UUID.randomUUID()
				+ ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=RUNSCRIPT FROM 'classpath:db/dev-web.sql'"));
	}

	private static Timestamp inDays(int days, int hour) {
		return Timestamp.valueOf(LocalDateTime.now().plusDays(days).withHour(hour).withMinute(0).withSecond(0).withNano(0));
	}

	private static List<Object> titles(List<Map<String, Object>> events) {
		return events.stream().map(e -> e.get("title")).collect(Collectors.toList());
	}

	@SuppressWarnings("unchecked")
	private static Map<String, String> answers(Map<String, Object> event) {
		return ((List<Map<String, Object>>) event.get("invites")).stream()
				.collect(Collectors.toMap(i -> (String) i.get("user"), i -> (String) i.get("status")));
	}

	@Test
	public void aBookedEventWaitsForEveryInviteesAnswer() throws Exception {
		long id = store.create("alice", "Kickoff", "Room 3", "Bring ideas", inDays(2, 10), inDays(2, 11), List.of("bob", "carol"));

		Map<String, Object> event = store.find(id);
		assertEquals("Kickoff", event.get("title"));
		assertEquals("Room 3", event.get("place"));
		assertEquals("alice", event.get("organizer"));
		assertEquals(EventStore.BOOKED, event.get("status"));
		assertEquals(inDays(2, 10).toLocalDateTime().toString(), event.get("start")); // yyyy-MM-ddTHH:mm
		assertEquals(Map.of("bob", "waiting", "carol", "waiting"), answers(event));
		assertNull(store.find(id + 1000));
	}

	@Test
	public void inviteesAnswerAndMayChangeTheirMind() throws Exception {
		long id = store.create("alice", "Kickoff", null, null, inDays(2, 10), inDays(2, 11), List.of("bob", "carol"));

		store.reply(id, "bob", EventStore.CONFIRMED);
		store.reply(id, "carol", EventStore.DECLINED);
		assertEquals(Map.of("bob", "confirmed", "carol", "declined"), answers(store.find(id)));

		store.reply(id, "bob", EventStore.DECLINED); // cancels his attendance
		store.reply(id, "mallory", EventStore.CONFIRMED); // not invited: nothing
		assertEquals(Map.of("bob", "declined", "carol", "declined"), answers(store.find(id)));
	}

	@Test
	public void cancelledEventsStayListed() throws Exception {
		long id = store.create("alice", "Kickoff", null, null, inDays(2, 10), inDays(2, 11), List.of("bob"));

		store.cancel(id);

		assertEquals(EventStore.CANCELLED, store.find(id).get("status"));
		assertEquals(List.of("Kickoff"), titles(store.eventsFor("bob", false)));
	}

	@Test
	public void everyoneSeesTheEventsTheyAreInSoonestFirstAndOnlyThose() throws Exception {
		store.create("alice", "Later", null, null, inDays(5, 9), inDays(5, 10), List.of("bob"));
		store.create("carol", "Sooner", null, null, inDays(1, 9), inDays(1, 10), List.of("bob", "alice"));
		store.create("dave", "Not ours", null, null, inDays(1, 9), inDays(1, 10), List.of("erin"));
		store.create("alice", "Long over", null, null, inDays(-10, 9), inDays(-10, 10), List.of("bob"));
		store.create("alice", "Over", null, null, inDays(-2, 9), inDays(-2, 10), List.of("bob"));

		assertEquals(List.of("Sooner", "Later"), titles(store.eventsFor("bob", false)));
		assertEquals(List.of("Sooner", "Later"), titles(store.eventsFor("alice", false))); // invited, and organizing
		assertEquals(List.of("Over", "Long over"), titles(store.eventsFor("bob", true))); // most recent first
		assertTrue(store.eventsFor("mallory", false).isEmpty());
		Map<String, Object> sooner = store.eventsFor("bob", false).get(0);
		assertEquals(Map.of("alice", "waiting", "bob", "waiting"), answers(sooner));
	}
}
