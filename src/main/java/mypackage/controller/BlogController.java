package mypackage.controller;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import javax.sql.DataSource;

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

import mypackage.model.BlogPostForm;

/**
 * Blog list and post pages (AngularJS, see js/blog.js and js/blogpost.js) and their
 * JSON endpoints. A post is identified by its topic, the table's key together with the user.
 */
@Controller
public class BlogController {

	static final String LIST_BY_DATE = "select post_topic,post_date,modify_date from user_blog"
			+ " where user_name=? and post_date>=? and post_date<? order by post_date";
	static final String LIST_BY_TOPIC = "select post_topic,post_date,modify_date from user_blog"
			+ " where user_name=? and post_topic like ? order by post_date";
	static final String GET_POST = "select post_topic,post_date,modify_date,post_text from user_blog"
			+ " where user_name=? and post_topic=?";
	static final String INSERT_POST = "insert into user_blog(user_name,post_topic,post_date,modify_date,post_text)"
			+ " values(?,?,?,?,?)";
	static final String UPDATE_POST = "update user_blog set post_topic=?,modify_date=?,post_text=?"
			+ " where user_name=? and post_topic=?";
	static final String RENAME_POST = "update user_blog set post_topic=?,modify_date=? where user_name=? and post_topic=?";
	static final String DELETE_POST = "delete from user_blog where user_name=? and post_topic=?";

	// blogs shared with other users (Share My Blog): they can read the posts, not change them
	/** Whether the blog of ?1 is shared with ?2, directly or through a group of ?1's (?3 = ?1, ?4 = ?2). */
	static final String BLOG_GRANT_EXISTS = "select 1 from user_blog_grant where owner_name=? and shared_with=?"
			+ " union select 1 from user_blog_group_grant g" + FriendGroups.MEMBERS_OF_GRANT + " where g.owner_name=? and m.member_name=?";
	static final String DIRECT_BLOG_GRANT_EXISTS = "select 1 from user_blog_grant where owner_name=? and shared_with=?";
	static final String LIST_BLOG_GROUP_GRANTS = "select g.group_id,f.name,g.share_date from user_blog_group_grant g"
			+ " join friend_group f on f.group_id=g.group_id and f.owner_name=g.owner_name where g.owner_name=? order by f.name";
	static final String BLOG_GROUP_GRANT_EXISTS = "select 1 from user_blog_group_grant where owner_name=? and group_id=?";
	static final String INSERT_BLOG_GROUP_GRANT = "insert into user_blog_group_grant(owner_name,group_id,share_date) values(?,?,?)";
	static final String DELETE_BLOG_GROUP_GRANT = "delete from user_blog_group_grant where owner_name=? and group_id=?";
	static final String LIST_BLOG_GRANTS = "select shared_with,share_date from user_blog_grant where owner_name=?"
			+ " order by shared_with";
	static final String INSERT_BLOG_GRANT = "insert into user_blog_grant(owner_name,shared_with,share_date) values(?,?,?)";
	static final String DELETE_BLOG_GRANT = "delete from user_blog_grant where owner_name=? and shared_with=?";
	static final String USER_EXISTS = "select 1 from users where user_name=?";
	static final String OWNER_NAME = "select firstname,lastname from users where user_name=?";

	static final int MAX_TOPIC_LENGTH = 255;

	private static final String NOT_SHARED = "This blog is not shared with you";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDs;

	/** Pushes saved changes to open blog pages (live updates). */
	@Autowired(required = false)
	private LiveEvents events;

	/** Sharing the blog with a group of friends. */
	@Autowired(required = false)
	private FriendGroups groups;

	@RequestMapping(value = "/blog.do", method = RequestMethod.GET)
	public String getBlogPage() {
		return "blog";
	}

	@RequestMapping(value = "/blogpost.do", method = RequestMethod.GET)
	public String getBlogPostPage() {
		return "blogpost";
	}

	/**
	 * Posts whose topic matches ?search= (SQL wildcards % and _ allowed), or else
	 * posts dated ?from= to ?to= inclusive (yyyy-MM-dd; both default to today).
	 */
	@RequestMapping(value = "/blog/posts", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> listPosts(@RequestParam(value = "search", required = false) String search,
			@RequestParam(value = "from", required = false) String from,
			@RequestParam(value = "to", required = false) String to,
			@RequestParam(value = "owner", required = false) String owner, HttpServletRequest request) {
		String user = readableBlog(owner, request);
		if (user == null) {
			return respond(HttpStatus.NOT_FOUND, error(NOT_SHARED));
		}
		String sql;
		Object[] params;
		if (search != null && !search.trim().isEmpty()) {
			sql = LIST_BY_TOPIC;
			params = new Object[] { user, "%" + BlogText.encode(search.trim()) + "%" };
		} else {
			LocalDate start;
			LocalDate end;
			try {
				start = (from == null || from.isEmpty()) ? LocalDate.now() : LocalDate.parse(from);
				end = (to == null || to.isEmpty()) ? start : LocalDate.parse(to);
			} catch (DateTimeParseException e) {
				return respond(HttpStatus.BAD_REQUEST, error("Dates must look like 2010-12-31"));
			}
			if (end.isBefore(start)) {
				return respond(HttpStatus.BAD_REQUEST, error("The end date is before the start date"));
			}
			sql = LIST_BY_DATE;
			params = new Object[] { user, Timestamp.valueOf(start.atStartOfDay()),
					Timestamp.valueOf(end.plusDays(1).atStartOfDay()) };
		}
		List<Map<String, Object>> posts = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
			for (int i = 0; i < params.length; i++) {
				ps.setObject(i + 1, params[i]);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					posts.add(post(rs, user, false));
				}
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load posts"));
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("owner", user);
		if (!user.equals(request.getRemoteUser())) {
			body.put("ownerName", ownerName(user));
		}
		body.put("posts", posts);
		return respond(HttpStatus.OK, body);
	}

	@RequestMapping(value = "/blog/post", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> getPost(@RequestParam("topic") String topic,
			@RequestParam(value = "owner", required = false) String owner, HttpServletRequest request) {
		String user = readableBlog(owner, request);
		if (user == null) {
			return respond(HttpStatus.NOT_FOUND, error(NOT_SHARED));
		}
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(GET_POST)) {
			ps.setString(1, user);
			ps.setString(2, BlogText.encode(topic));
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next()) {
					return respond(HttpStatus.NOT_FOUND, error("This post does not exist"));
				}
				return respond(HttpStatus.OK, post(rs, user, true));
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load the post"));
		}
	}

	@RequestMapping(value = "/blog/post", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> createPost(@RequestBody BlogPostForm form, HttpServletRequest request) {
		String user = request.getRemoteUser();
		String topic = form.getTopic() == null ? "" : form.getTopic().trim();
		String problem = checkTopic(topic);
		if (problem != null) {
			return respond(HttpStatus.BAD_REQUEST, error(problem));
		}
		Timestamp now = new Timestamp(System.currentTimeMillis());
		try (Connection con = ds.getConnection()) {
			if (exists(con, user, topic)) {
				return respond(HttpStatus.CONFLICT, error("You already have a post with this title"));
			}
			try (PreparedStatement ps = con.prepareStatement(INSERT_POST)) {
				Timestamp posted = postedOn(form.getPostDate(), now);
				ps.setString(1, user);
				ps.setString(2, BlogText.encode(topic));
				ps.setTimestamp(3, posted);
				ps.setTimestamp(4, now);
				ps.setString(5, BlogText.encode(form.getText()));
				ps.executeUpdate();
			}
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("topic", topic);
			body.put("post", publish(con, user, "created", topic, null, request));
			return respond(HttpStatus.CREATED, body);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not save the post"));
		}
	}

	/** Changes the title and text of ?topic=; with no "text" in the body only the title changes. */
	@RequestMapping(value = "/blog/post", method = RequestMethod.PUT, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> updatePost(@RequestParam("topic") String oldTopic,
			@RequestBody BlogPostForm form, HttpServletRequest request) {
		String user = request.getRemoteUser();
		String topic = form.getTopic() == null ? "" : form.getTopic().trim();
		String problem = checkTopic(topic);
		if (problem != null) {
			return respond(HttpStatus.BAD_REQUEST, error(problem));
		}
		Timestamp now = new Timestamp(System.currentTimeMillis());
		try (Connection con = ds.getConnection()) {
			if (!exists(con, user, oldTopic)) {
				return respond(HttpStatus.NOT_FOUND, error("This post does not exist"));
			}
			if (!topic.equals(oldTopic) && exists(con, user, topic)) {
				return respond(HttpStatus.CONFLICT, error("You already have a post with this title"));
			}
			boolean renameOnly = form.getText() == null;
			try (PreparedStatement ps = con.prepareStatement(renameOnly ? RENAME_POST : UPDATE_POST)) {
				int i = 1;
				ps.setString(i++, BlogText.encode(topic));
				ps.setTimestamp(i++, now);
				if (!renameOnly) {
					ps.setString(i++, BlogText.encode(form.getText()));
				}
				ps.setString(i++, user);
				ps.setString(i, BlogText.encode(oldTopic));
				ps.executeUpdate();
			}
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("topic", topic);
			body.put("post", publish(con, user, "updated", topic, oldTopic, request));
			return respond(HttpStatus.OK, body);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not save the post"));
		}
	}

	@RequestMapping(value = "/blog/post", method = RequestMethod.DELETE, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> deletePost(@RequestParam("topic") String topic, HttpServletRequest request) {
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(DELETE_POST)) {
			ps.setString(1, request.getRemoteUser());
			ps.setString(2, BlogText.encode(topic));
			if (ps.executeUpdate() == 0) {
				return respond(HttpStatus.NOT_FOUND, error("This post does not exist"));
			}
			publish(con, request.getRemoteUser(), "deleted", topic, null, request);
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("deleted", topic);
			return respond(HttpStatus.OK, body);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not delete the post"));
		}
	}

	/** The date a restored post was first posted (not in the future), or now. */
	static Timestamp postedOn(String postDate, Timestamp now) {
		if (postDate == null || postDate.isEmpty()) {
			return now;
		}
		try {
			Timestamp posted = Timestamp.valueOf(LocalDateTime.parse(postDate));
			return posted.after(now) ? now : posted;
		} catch (DateTimeException e) {
			return now;
		}
	}

	// ------------------------------------------------------------------ live updates

	/**
	 * Server-Sent Events for an open blog page: event "post" with
	 * {"type":"created|updated|deleted","topic":..,"oldTopic":..,"post":{..with text..},"client":..}
	 * whenever the blog's owner saves, renames or deletes a post. ?owner= as for reading.
	 */
	@RequestMapping(value = "/blog/events", method = RequestMethod.GET, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	@ResponseBody // also when the stream ends: no page to show
	public Object events(@RequestParam(value = "owner", required = false) String owner, HttpServletRequest request) {
		String user = readableBlog(owner, request);
		if (user == null || events == null) {
			return ResponseEntity.notFound().build(); // the page's EventSource gives up
		}
		return events.subscribe(LiveEvents.blog(user), request.getRemoteUser());
	}

	/**
	 * Tells the open pages on user's blog what changed, and returns the stored post (null
	 * for "deleted"). "client" is the X-Client-Id of the page that saved, so that page can
	 * ignore its own change.
	 */
	private Map<String, Object> publish(Connection con, String user, String type, String topic, String oldTopic,
			HttpServletRequest request) throws SQLException {
		Map<String, Object> saved = null;
		if (!"deleted".equals(type)) {
			try (PreparedStatement ps = con.prepareStatement(GET_POST)) {
				ps.setString(1, user);
				ps.setString(2, BlogText.encode(topic));
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						saved = post(rs, user, true);
					}
				}
			}
		}
		if (events != null) {
			Map<String, Object> event = new LinkedHashMap<String, Object>();
			event.put("type", type);
			event.put("topic", topic);
			if (oldTopic != null) {
				event.put("oldTopic", oldTopic);
			}
			if (saved != null) {
				event.put("post", saved);
			}
			String client = request.getHeader("X-Client-Id");
			if (client != null) {
				event.put("client", client);
			}
			events.publish(LiveEvents.blog(user), event);
		}
		return saved;
	}

	// ------------------------------------------------------------------ share my blog

	/** Who your blog is shared with. */
	@RequestMapping(value = "/blog/grants", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> grants(HttpServletRequest request) {
		SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
		List<Map<String, Object>> grants = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(LIST_BLOG_GRANTS)) {
			ps.setString(1, request.getRemoteUser());
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> grant = new LinkedHashMap<String, Object>();
					Timestamp date = rs.getTimestamp("share_date");
					grant.put("user", rs.getString("shared_with"));
					grant.put("date", date == null ? null : iso.format(date));
					grants.add(grant);
				}
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load the sharing"));
		}
		List<Map<String, Object>> groupGrants = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(LIST_BLOG_GROUP_GRANTS)) {
			ps.setString(1, request.getRemoteUser());
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> grant = new LinkedHashMap<String, Object>();
					Timestamp date = rs.getTimestamp("share_date");
					grant.put("id", rs.getLong("group_id"));
					grant.put("name", rs.getString("name"));
					grant.put("date", date == null ? null : iso.format(date));
					groupGrants.add(grant);
				}
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load the sharing"));
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("grants", grants);
		body.put("groups", groupGrants);
		return respond(HttpStatus.OK, body);
	}

	/**
	 * Shares your whole blog with {"user": ...}, or with everyone in one of your groups of
	 * friends ({"group": id}): they can read your posts, not change them.
	 */
	@RequestMapping(value = "/blog/grant", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> grant(@RequestBody Map<String, String> form, HttpServletRequest request) {
		String me = request.getRemoteUser();
		Long group = groupOf(form);
		if (group != null) {
			try {
				if (groups == null || groups.nameOf(me, group) == null) {
					return respond(HttpStatus.NOT_FOUND, error("There is no such group of yours"));
				}
				try (Connection con = ds.getConnection()) {
					if (!exists(con, BLOG_GROUP_GRANT_EXISTS, me, group)) {
						try (PreparedStatement ps = con.prepareStatement(INSERT_BLOG_GROUP_GRANT)) {
							ps.setString(1, me);
							ps.setLong(2, group);
							ps.setTimestamp(3, new Timestamp(System.currentTimeMillis()));
							ps.executeUpdate();
						}
					}
				}
			} catch (SQLException e) {
				return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not share the blog"));
			}
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("success", true);
			return respond(HttpStatus.OK, body);
		}
		String other = form.get("user") == null ? "" : form.get("user").trim();
		if (other.isEmpty()) {
			return respond(HttpStatus.BAD_REQUEST, error("Please type in a username"));
		}
		if (other.equals(me)) {
			return respond(HttpStatus.BAD_REQUEST, error("This is your own blog"));
		}
		try (Connection auth = authDs.getConnection(); PreparedStatement ps = auth.prepareStatement(USER_EXISTS)) {
			ps.setString(1, other);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next()) {
					return respond(HttpStatus.NOT_FOUND, error("There is no user called " + other));
				}
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not share the blog"));
		}
		try (Connection con = ds.getConnection()) {
			if (!exists(con, DIRECT_BLOG_GRANT_EXISTS, me, other)) { // a share through a group stays separate
				try (PreparedStatement ps = con.prepareStatement(INSERT_BLOG_GRANT)) {
					ps.setString(1, me);
					ps.setString(2, other);
					ps.setTimestamp(3, new Timestamp(System.currentTimeMillis()));
					ps.executeUpdate();
				}
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not share the blog"));
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("success", true);
		return respond(HttpStatus.OK, body);
	}

	/** Stops sharing your blog with {"user": ...} or {"group": id}. */
	@RequestMapping(value = "/blog/revoke", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> revoke(@RequestBody Map<String, String> form, HttpServletRequest request) {
		String me = request.getRemoteUser();
		Long group = groupOf(form);
		if (form.get("user") == null && group == null) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
		}
		try {
			List<String> lost = new ArrayList<String>();
			try (Connection con = ds.getConnection()) {
				if (group != null) {
					try (PreparedStatement ps = con.prepareStatement(DELETE_BLOG_GROUP_GRANT)) {
						ps.setString(1, me);
						ps.setLong(2, group);
						ps.executeUpdate();
					}
					if (groups != null) {
						lost.addAll(groups.members(me, group));
					}
				} else {
					try (PreparedStatement ps = con.prepareStatement(DELETE_BLOG_GRANT)) {
						ps.setString(1, me);
						ps.setString(2, form.get("user"));
						ps.executeUpdate();
					}
					lost.add(form.get("user"));
				}
			}
			// their open pages stop updating now, unless they can still read it (another share)
			dropReadersWhoLostAccess(me, lost);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not stop sharing"));
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("success", true);
		return respond(HttpStatus.OK, body);
	}

	/**
	 * Whose blog to read: your own (no ?owner=, or yourself), or the owner's when they
	 * shared their blog with you; null when you may not read it.
	 */
	private String readableBlog(String owner, HttpServletRequest request) {
		String me = request.getRemoteUser();
		if (owner == null || owner.isEmpty() || owner.equals(me)) {
			return me;
		}
		if (me == null || !UploadController.isSafeName(owner)) {
			return null;
		}
		try (Connection con = ds.getConnection()) {
			return sharedWith(con, owner, me) ? owner : null;
		} catch (SQLException e) {
			return null;
		}
	}

	/** Directly, or through one of owner's groups. */
	private static boolean sharedWith(Connection con, String owner, String reader) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(BLOG_GRANT_EXISTS)) {
			ps.setString(1, owner);
			ps.setString(2, reader);
			ps.setString(3, owner);
			ps.setString(4, reader);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	private static boolean exists(Connection con, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			for (int i = 0; i < params.length; i++) {
				ps.setObject(i + 1, params[i]);
			}
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	/** Closes the live blog streams of those who can no longer read owner's blog. */
	private void dropReadersWhoLostAccess(String owner, List<String> users) throws SQLException {
		if (events == null) {
			return;
		}
		try (Connection con = ds.getConnection()) {
			for (String user : users) {
				if (!sharedWith(con, owner, user)) {
					events.drop(LiveEvents.blog(owner), user);
				}
			}
		}
	}

	/** The group id in a share request ({"group": "12"}), or null. */
	private static Long groupOf(Map<String, String> form) {
		try {
			return form.get("group") == null ? null : Long.valueOf(form.get("group").trim());
		} catch (NumberFormatException e) {
			return -1L;
		}
	}

	private String ownerName(String owner) {
		try (Connection con = authDs.getConnection(); PreparedStatement ps = con.prepareStatement(OWNER_NAME)) {
			ps.setString(1, owner);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					String name = ((rs.getString("lastname") == null ? "" : rs.getString("lastname")) + "  "
							+ (rs.getString("firstname") == null ? "" : rs.getString("firstname"))).trim();
					return name.isEmpty() ? owner : name;
				}
			}
		} catch (SQLException e) {
			// fall back to the login name
		}
		return owner;
	}

	private static String checkTopic(String topic) {
		if (topic.isEmpty()) {
			return "Please type in a title";
		}
		if (BlogText.encode(topic).length() > MAX_TOPIC_LENGTH) {
			return "The title is too long";
		}
		return null;
	}

	private static boolean exists(Connection con, String user, String topic) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(GET_POST)) {
			ps.setString(1, user);
			ps.setString(2, BlogText.encode(topic));
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	/** Dates are local times like "2024-05-01T13:45:00", which AngularJS's date filter reads. */
	private static Map<String, Object> post(ResultSet rs, String user, boolean withText) throws SQLException {
		SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
		Map<String, Object> post = new LinkedHashMap<String, Object>();
		post.put("topic", BlogText.decode(rs.getString("post_topic")));
		post.put("author", user);
		Timestamp posted = rs.getTimestamp("post_date");
		Timestamp modified = rs.getTimestamp("modify_date");
		post.put("postDate", posted == null ? null : iso.format(posted));
		post.put("modifyDate", modified == null ? null : iso.format(modified));
		if (withText) {
			post.put("text", BlogText.decode(rs.getString("post_text")));
		}
		return post;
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
