package mypackage.controller;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Events and meetings in the database (tables user_event and event_invite). An event is
 * booked by its organizer, who invites other users; each invitee confirms or declines.
 * EventsController checks who may do what.
 */
@Component
public class EventStore {

	public static final String BOOKED = "booked";
	public static final String CANCELLED = "cancelled";
	public static final String WAITING = "waiting";
	public static final String CONFIRMED = "confirmed";
	public static final String DECLINED = "declined";

	/** Events the user organizes or is invited to (?1, ?2), ending at or after ?3 ("upcoming") or before it ("past"). */
	static final String MY_EVENTS = "select event_id,organizer,title,place,notes,start_time,end_time,status from user_event e"
			+ " where (e.organizer=? or exists (select 1 from event_invite i where i.event_id=e.event_id and i.invitee=?))";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	public EventStore() {
	}

	EventStore(DataSource ds) {
		this.ds = ds;
	}

	private static String iso(Timestamp time) {
		return time == null ? null : new SimpleDateFormat("yyyy-MM-dd'T'HH:mm").format(time);
	}

	private static Timestamp now() {
		return new Timestamp(System.currentTimeMillis());
	}

	/** Books an event and invites everyone in invitees (waiting for their answer); returns its id. */
	public long create(String organizer, String title, String place, String notes, Timestamp start, Timestamp end,
			Collection<String> invitees) throws SQLException {
		try (Connection con = ds.getConnection()) {
			boolean auto = con.getAutoCommit();
			con.setAutoCommit(false);
			try {
				long id;
				try (PreparedStatement ps = con.prepareStatement("insert into user_event(organizer,title,place,notes,start_time,end_time,"
						+ "status,create_date,modify_date) values(?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
					Timestamp now = now();
					ps.setString(1, organizer);
					ps.setString(2, title);
					ps.setString(3, place);
					ps.setString(4, notes);
					ps.setTimestamp(5, start);
					ps.setTimestamp(6, end);
					ps.setString(7, BOOKED);
					ps.setTimestamp(8, now);
					ps.setTimestamp(9, now);
					ps.executeUpdate();
					try (ResultSet keys = ps.getGeneratedKeys()) {
						keys.next();
						id = keys.getLong(1);
					}
				}
				try (PreparedStatement ps = con.prepareStatement("insert into event_invite(event_id,invitee,status) values(?,?,?)")) {
					for (String invitee : invitees) {
						ps.setLong(1, id);
						ps.setString(2, invitee);
						ps.setString(3, WAITING);
						ps.executeUpdate();
					}
				}
				con.commit();
				return id;
			} catch (SQLException | RuntimeException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(auto);
			}
		}
	}

	/** One event with its invites, or null. */
	public Map<String, Object> find(long eventId) throws SQLException {
		try (Connection con = ds.getConnection()) {
			List<Map<String, Object>> events = events(con, "select event_id,organizer,title,place,notes,start_time,end_time,status"
					+ " from user_event where event_id=?", eventId);
			return events.isEmpty() ? null : events.get(0);
		}
	}

	/**
	 * The events user organizes or is invited to, with their invites: upcoming ones (not
	 * over yet) soonest first, or past ones most recent first.
	 */
	public List<Map<String, Object>> eventsFor(String user, boolean past) throws SQLException {
		try (Connection con = ds.getConnection()) {
			return events(con, MY_EVENTS + (past ? " and e.end_time<? order by e.start_time desc" : " and e.end_time>=? order by e.start_time"),
					user, user, now());
		}
	}

	private static List<Map<String, Object>> events(Connection con, String sql, Object... params) throws SQLException {
		List<Map<String, Object>> events = new ArrayList<Map<String, Object>>();
		Map<Long, List<Map<String, Object>>> invites = new LinkedHashMap<Long, List<Map<String, Object>>>();
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			for (int i = 0; i < params.length; i++) {
				ps.setObject(i + 1, params[i]);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> event = new LinkedHashMap<String, Object>();
					List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
					event.put("id", rs.getLong("event_id"));
					event.put("organizer", rs.getString("organizer"));
					event.put("title", rs.getString("title"));
					event.put("place", rs.getString("place"));
					event.put("notes", rs.getString("notes"));
					event.put("start", iso(rs.getTimestamp("start_time")));
					event.put("end", iso(rs.getTimestamp("end_time")));
					event.put("status", rs.getString("status"));
					event.put("invites", list);
					invites.put(rs.getLong("event_id"), list);
					events.add(event);
				}
			}
		}
		if (invites.isEmpty()) {
			return events;
		}
		StringBuilder in = new StringBuilder();
		for (int i = 0; i < invites.size(); i++) {
			in.append(i == 0 ? "?" : ",?");
		}
		try (PreparedStatement ps = con.prepareStatement("select event_id,invitee,status from event_invite where event_id in (" + in
				+ ") order by invitee")) {
			int i = 1;
			for (Long id : invites.keySet()) {
				ps.setLong(i++, id);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> invite = new LinkedHashMap<String, Object>();
					invite.put("user", rs.getString("invitee"));
					invite.put("status", rs.getString("status"));
					invites.get(rs.getLong("event_id")).add(invite);
				}
			}
		}
		return events;
	}

	/** The organizer calls the event off; it stays listed, as cancelled. */
	public void cancel(long eventId) throws SQLException {
		try (Connection con = ds.getConnection();
				PreparedStatement ps = con.prepareStatement("update user_event set status=?, modify_date=? where event_id=?")) {
			ps.setString(1, CANCELLED);
			ps.setTimestamp(2, now());
			ps.setLong(3, eventId);
			ps.executeUpdate();
		}
	}

	/** An invitee's answer: confirmed or declined. */
	public void reply(long eventId, String invitee, String answer) throws SQLException {
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(
				"update event_invite set status=?, reply_date=? where event_id=? and invitee=?")) {
			ps.setString(1, answer);
			ps.setTimestamp(2, now());
			ps.setLong(3, eventId);
			ps.setString(4, invitee);
			ps.executeUpdate();
		}
	}
}
