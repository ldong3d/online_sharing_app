package mypackage.controller;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import mypackage.model.EventForm;

/**
 * My Events (static/views/events.html): book events and meetings with other users.
 * <p>
 * The organizer books an event (title, start and end, place, notes) and invites users,
 * or groups of friends (everyone in the group at the time is invited). Each invitee
 * confirms or declines, and may change their answer while the event is still to come.
 * The organizer can cancel the event; it stays listed, as cancelled. Only the organizer
 * and the invitees see an event. The events page of everyone involved updates live
 * ({"type":"events"} on /events/live).
 */
@Controller
public class EventsController {

	static final String USER_EXISTS = "select 1 from users where user_name=?";
	static final String USER_NAME = "select firstname,lastname from users where user_name=?";

	static final String NO_EVENT = "There is no such event of yours";
	static final int MAX_TITLE = 255;
	static final int MAX_PLACE = 255;
	static final int MAX_NOTES = 4000;
	static final int MAX_INVITEES = 100;
	static final Duration MAX_LENGTH = Duration.ofDays(14);

	@Autowired
	private EventStore store;

	@Autowired
	private FriendGroups groups;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDs;

	@Autowired(required = false)
	private LiveEvents events;

	@RequestMapping(value = "/events.do", method = RequestMethod.GET)
	public String getEventsPage() {
		return "events";
	}

	/** Live updates of your events page: {"type":"events"} when something changed. */
	@RequestMapping(value = "/events/live", method = RequestMethod.GET, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	@ResponseBody // also when the stream ends: no page to show
	public Object live(HttpServletRequest request) {
		if (events == null) {
			return ResponseEntity.notFound().build();
		}
		return events.subscribe(LiveEvents.eventsOf(request.getRemoteUser()), request.getRemoteUser());
	}

	/**
	 * {"events": [{id, title, place, notes, start, end, status, organizer, organizerName,
	 * mine, myAnswer, invites: [{user, name, status}], overlaps: [titles]}]}: the events you
	 * organize or are invited to, still to come (soonest first) or, with ?past=true, over.
	 */
	@RequestMapping(value = "/events/list", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	@SuppressWarnings("unchecked")
	public ResponseEntity<Map<String, Object>> list(@RequestParam(value = "past", required = false) boolean past,
			HttpServletRequest request) {
		String me = request.getRemoteUser();
		try {
			List<Map<String, Object>> list = store.eventsFor(me, past);
			Map<String, String> names = new HashMap<String, String>();
			for (Map<String, Object> event : list) {
				String organizer = (String) event.get("organizer");
				event.put("organizerName", names.computeIfAbsent(organizer, this::nameOf));
				event.put("mine", organizer.equals(me));
				for (Map<String, Object> invite : (List<Map<String, Object>>) event.get("invites")) {
					invite.put("name", names.computeIfAbsent((String) invite.get("user"), this::nameOf));
					if (me.equals(invite.get("user"))) {
						event.put("myAnswer", invite.get("status"));
					}
				}
			}
			markOverlaps(list);
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("events", list);
			return respond(HttpStatus.OK, body);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load your events"));
		}
	}

	/** Books an event and invites the users and groups in the body. */
	@RequestMapping(value = "/events/event", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> book(@RequestBody EventForm form, HttpServletRequest request) {
		String me = request.getRemoteUser();
		String title = trim(form.getTitle());
		String place = trim(form.getPlace());
		String notes = form.getNotes() == null ? "" : form.getNotes();
		if (title.isEmpty()) {
			return respond(HttpStatus.BAD_REQUEST, error("Please type in a title for the event"));
		}
		if (title.length() > MAX_TITLE || place.length() > MAX_PLACE || notes.length() > MAX_NOTES) {
			return respond(HttpStatus.BAD_REQUEST, error("The title, place or notes are too long"));
		}
		LocalDateTime start = time(form.getStart());
		LocalDateTime end = time(form.getEnd());
		if (start == null || end == null) {
			return respond(HttpStatus.BAD_REQUEST, error("Please give the start and end, as yyyy-mm-ddThh:mm"));
		}
		if (!end.isAfter(start)) {
			return respond(HttpStatus.BAD_REQUEST, error("The event must end after it starts"));
		}
		if (start.isBefore(LocalDateTime.now().minusMinutes(5))) {
			return respond(HttpStatus.BAD_REQUEST, error("The event cannot start in the past"));
		}
		if (Duration.between(start, end).compareTo(MAX_LENGTH) > 0) {
			return respond(HttpStatus.BAD_REQUEST, error("An event can last at most 14 days"));
		}
		try {
			Set<String> invitees = new LinkedHashSet<String>();
			for (String user : form.getInvitees()) {
				user = trim(user);
				if (user.isEmpty()) {
					continue;
				}
				if (user.equals(me)) {
					return respond(HttpStatus.BAD_REQUEST, error("You are the organizer: you don't need inviting"));
				}
				if (!userExists(user)) {
					return respond(HttpStatus.NOT_FOUND, error("There is no user called " + user));
				}
				invitees.add(user);
			}
			for (Long group : form.getGroups()) {
				if (group == null || groups.nameOf(me, group) == null) {
					return respond(HttpStatus.NOT_FOUND, error("There is no such group of yours"));
				}
				invitees.addAll(groups.members(me, group));
			}
			invitees.remove(me);
			if (invitees.isEmpty()) {
				return respond(HttpStatus.BAD_REQUEST, error("Please invite at least one person"));
			}
			if (invitees.size() > MAX_INVITEES) {
				return respond(HttpStatus.BAD_REQUEST, error("You can invite at most " + MAX_INVITEES + " people"));
			}
			long id = store.create(me, title, place.isEmpty() ? null : place, notes.isEmpty() ? null : notes,
					Timestamp.valueOf(start), Timestamp.valueOf(end), invitees);
			List<String> everyone = new ArrayList<String>(invitees);
			everyone.add(me);
			changed(everyone);
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("id", id);
			body.put("invited", new ArrayList<String>(invitees));
			return respond(HttpStatus.CREATED, body);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not book the event"));
		}
	}

	/** ?id=: the organizer cancels the event (everyone invited sees it cancelled). */
	@RequestMapping(value = "/events/cancel", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> cancel(@RequestParam(value = "id", required = false) Long id,
			HttpServletRequest request) {
		String me = request.getRemoteUser();
		try {
			Map<String, Object> event = visible(id, me);
			if (event == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_EVENT));
			}
			if (!me.equals(event.get("organizer"))) {
				return respond(HttpStatus.FORBIDDEN, error("Only the organizer can cancel the event"));
			}
			if (over(event)) {
				return respond(HttpStatus.BAD_REQUEST, error("This event is over"));
			}
			if (!EventStore.CANCELLED.equals(event.get("status"))) {
				store.cancel(id);
				changed(everyone(event));
			}
			return success();
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not cancel the event"));
		}
	}

	/** ?id= {"answer": "confirmed" or "declined"}: an invitee's answer (and they may change it). */
	@RequestMapping(value = "/events/reply", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> reply(@RequestParam(value = "id", required = false) Long id,
			@RequestBody EventForm form, HttpServletRequest request) {
		String me = request.getRemoteUser();
		String answer = form.getAnswer();
		if (!EventStore.CONFIRMED.equals(answer) && !EventStore.DECLINED.equals(answer)) {
			return respond(HttpStatus.BAD_REQUEST, error("Please confirm or decline"));
		}
		try {
			Map<String, Object> event = visible(id, me);
			if (event == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_EVENT));
			}
			if (me.equals(event.get("organizer"))) {
				return respond(HttpStatus.BAD_REQUEST, error("You are the organizer of this event"));
			}
			if (EventStore.CANCELLED.equals(event.get("status"))) {
				return respond(HttpStatus.CONFLICT, error("This event has been cancelled"));
			}
			if (over(event)) {
				return respond(HttpStatus.BAD_REQUEST, error("This event is over"));
			}
			store.reply(id, me, answer);
			changed(everyone(event));
			return success();
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not save your answer"));
		}
	}

	// ------------------------------------------------------------------ helpers

	/** The event, if me organizes it or is invited to it. */
	@SuppressWarnings("unchecked")
	private Map<String, Object> visible(Long id, String me) throws SQLException {
		Map<String, Object> event = id == null ? null : store.find(id);
		if (event == null) {
			return null;
		}
		if (me.equals(event.get("organizer"))) {
			return event;
		}
		for (Map<String, Object> invite : (List<Map<String, Object>>) event.get("invites")) {
			if (me.equals(invite.get("user"))) {
				return event;
			}
		}
		return null;
	}

	@SuppressWarnings("unchecked")
	private static List<String> everyone(Map<String, Object> event) {
		List<String> users = new ArrayList<String>();
		users.add((String) event.get("organizer"));
		for (Map<String, Object> invite : (List<Map<String, Object>>) event.get("invites")) {
			users.add((String) invite.get("user"));
		}
		return users;
	}

	private static boolean over(Map<String, Object> event) {
		return !LocalDateTime.parse((String) event.get("end")).isAfter(LocalDateTime.now());
	}

	/**
	 * "overlaps": the titles of your other events at the same time, among the booked ones you
	 * organize or have not declined (those you will be at, or may be).
	 */
	static void markOverlaps(List<Map<String, Object>> list) {
		List<Map<String, Object>> going = new ArrayList<Map<String, Object>>();
		for (Map<String, Object> event : list) {
			event.put("overlaps", new ArrayList<String>());
			if (EventStore.BOOKED.equals(event.get("status")) && !EventStore.DECLINED.equals(event.get("myAnswer"))) {
				going.add(event);
			}
		}
		for (int i = 0; i < going.size(); i++) {
			for (int j = i + 1; j < going.size(); j++) {
				Map<String, Object> a = going.get(i);
				Map<String, Object> b = going.get(j);
				// "yyyy-MM-ddTHH:mm" strings compare in time order
				if (((String) a.get("start")).compareTo((String) b.get("end")) < 0
						&& ((String) b.get("start")).compareTo((String) a.get("end")) < 0) {
					overlaps(a).add((String) b.get("title"));
					overlaps(b).add((String) a.get("title"));
				}
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static List<String> overlaps(Map<String, Object> event) {
		return (List<String>) event.get("overlaps");
	}

	/** These users' events pages look again. */
	private void changed(List<String> users) {
		if (events != null) {
			Map<String, Object> event = new LinkedHashMap<String, Object>();
			event.put("type", "events");
			for (String user : new LinkedHashSet<String>(users)) {
				events.publish(LiveEvents.eventsOf(user), event);
			}
		}
	}

	/** "yyyy-MM-ddTHH:mm" (seconds allowed), or null. */
	static LocalDateTime time(String text) {
		try {
			return text == null ? null : LocalDateTime.parse(text.trim()).withSecond(0).withNano(0);
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	private boolean userExists(String user) throws SQLException {
		try (Connection con = authDs.getConnection(); PreparedStatement ps = con.prepareStatement(USER_EXISTS)) {
			ps.setString(1, user);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	/** "lastname  firstname", or the login name. */
	private String nameOf(String user) {
		try (Connection con = authDs.getConnection(); PreparedStatement ps = con.prepareStatement(USER_NAME)) {
			ps.setString(1, user);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					String name = ((rs.getString("lastname") == null ? "" : rs.getString("lastname")) + "  "
							+ (rs.getString("firstname") == null ? "" : rs.getString("firstname"))).trim();
					return name.isEmpty() ? user : name;
				}
			}
		} catch (SQLException e) {
			// fall back to the login name
		}
		return user;
	}

	private static String trim(String text) {
		return text == null ? "" : text.trim();
	}

	private static ResponseEntity<Map<String, Object>> success() {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("success", true);
		return respond(HttpStatus.OK, body);
	}

	private static Map<String, Object> error(String message) {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("error", message);
		return body;
	}

	private static ResponseEntity<Map<String, Object>> respond(HttpStatus status, Map<String, Object> body) {
		return new ResponseEntity<Map<String, Object>>(body, status);
	}
}
