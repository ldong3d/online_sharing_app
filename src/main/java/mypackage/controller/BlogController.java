package mypackage.controller;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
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

	static final int MAX_TOPIC_LENGTH = 255;

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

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
			@RequestParam(value = "to", required = false) String to, HttpServletRequest request) {
		String user = request.getRemoteUser();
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
		body.put("posts", posts);
		return respond(HttpStatus.OK, body);
	}

	@RequestMapping(value = "/blog/post", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> getPost(@RequestParam("topic") String topic, HttpServletRequest request) {
		String user = request.getRemoteUser();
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
				ps.setString(1, user);
				ps.setString(2, BlogText.encode(topic));
				ps.setTimestamp(3, now);
				ps.setTimestamp(4, now);
				ps.setString(5, BlogText.encode(form.getText()));
				ps.executeUpdate();
			}
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("topic", topic);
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
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("deleted", topic);
			return respond(HttpStatus.OK, body);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not delete the post"));
		}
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
