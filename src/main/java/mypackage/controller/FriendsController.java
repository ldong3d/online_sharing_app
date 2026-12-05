package mypackage.controller;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

/**
 * My Friends (static/views/friends.html): your groups of friends. Make groups, add and
 * remove friends (any registered user), and then share a folder (home page) or your blog
 * with a whole group. Every change answers with all your groups: {"groups": [{id, name,
 * members: [{user, name, date}]}]}.
 * <p>
 * Removing a friend, or deleting a group, takes away what was shared with that group;
 * a friend's open blog page stops updating at once unless the blog is still shared with
 * them another way.
 */
@Controller
public class FriendsController {

	static final String USER_EXISTS = "select 1 from users where user_name=?";
	static final String OWNER_NAME = "select firstname,lastname from users where user_name=?";

	static final int MAX_NAME = 100;
	static final int MAX_GROUPS = 50;
	static final int MAX_MEMBERS = 200;
	static final String NO_GROUP = "There is no such group of yours";

	@Autowired
	private FriendGroups groups;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDs;

	@Autowired(required = false)
	private LiveEvents events;

	@RequestMapping(value = "/friends.do", method = RequestMethod.GET)
	public String getFriendsPage() {
		return "friends";
	}

	@RequestMapping(value = "/friends/groups", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> list(HttpServletRequest request) {
		try {
			return groupsResponse(HttpStatus.OK, request.getRemoteUser());
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load your groups"));
		}
	}

	/** {"name"}: a new, empty group. */
	@RequestMapping(value = "/friends/group", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, String> form, HttpServletRequest request) {
		String me = request.getRemoteUser();
		String name = trim(form.get("name"));
		try {
			String problem = checkName(me, name, -1);
			if (problem == null && groups.count(me) >= MAX_GROUPS) {
				problem = "You can have at most " + MAX_GROUPS + " groups";
			}
			if (problem != null) {
				return respond(HttpStatus.BAD_REQUEST, error(problem));
			}
			groups.create(me, name);
			return groupsResponse(HttpStatus.CREATED, me);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not create the group"));
		}
	}

	/** ?id= {"name"}: renames your group. */
	@RequestMapping(value = "/friends/group", method = RequestMethod.PUT, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> rename(@RequestParam(value = "id", required = false) Long id,
			@RequestBody Map<String, String> form, HttpServletRequest request) {
		String me = request.getRemoteUser();
		try {
			if (id == null || groups.nameOf(me, id) == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_GROUP));
			}
			String name = trim(form.get("name"));
			String problem = checkName(me, name, id);
			if (problem != null) {
				return respond(HttpStatus.BAD_REQUEST, error(problem));
			}
			groups.rename(me, id, name);
			return groupsResponse(HttpStatus.OK, me);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not rename the group"));
		}
	}

	/** ?id=: deletes your group; what was shared with it is no longer shared with its friends. */
	@RequestMapping(value = "/friends/group", method = RequestMethod.DELETE, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> delete(@RequestParam(value = "id", required = false) Long id,
			HttpServletRequest request) {
		String me = request.getRemoteUser();
		try {
			if (id == null || groups.nameOf(me, id) == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_GROUP));
			}
			List<String> members = groups.members(me, id);
			groups.delete(me, id);
			dropBlogReaders(me, members);
			return groupsResponse(HttpStatus.OK, me);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not delete the group"));
		}
	}

	/** ?group= {"user"}: adds a friend to your group. */
	@RequestMapping(value = "/friends/member", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> addMember(@RequestParam(value = "group", required = false) Long group,
			@RequestBody Map<String, String> form, HttpServletRequest request) {
		String me = request.getRemoteUser();
		String user = trim(form.get("user"));
		try {
			if (group == null || groups.nameOf(me, group) == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_GROUP));
			}
			if (user.isEmpty()) {
				return respond(HttpStatus.BAD_REQUEST, error("Please type in a username"));
			}
			if (user.equals(me)) {
				return respond(HttpStatus.BAD_REQUEST, error("You cannot add yourself"));
			}
			if (!userExists(user)) {
				return respond(HttpStatus.NOT_FOUND, error("There is no user called " + user));
			}
			List<String> members = groups.members(me, group);
			if (!members.contains(user) && members.size() >= MAX_MEMBERS) {
				return respond(HttpStatus.BAD_REQUEST, error("A group can have at most " + MAX_MEMBERS + " friends"));
			}
			groups.addMember(me, group, user);
			return groupsResponse(HttpStatus.OK, me);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not add the friend"));
		}
	}

	/** ?group=&user=: takes a friend out of your group (and so out of what is shared with it). */
	@RequestMapping(value = "/friends/member", method = RequestMethod.DELETE, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> removeMember(@RequestParam(value = "group", required = false) Long group,
			@RequestParam(value = "user", required = false) String user, HttpServletRequest request) {
		String me = request.getRemoteUser();
		try {
			if (group == null || groups.nameOf(me, group) == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_GROUP));
			}
			if (user == null) {
				return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
			}
			groups.removeMember(me, group, user);
			dropBlogReaders(me, List.of(user));
			return groupsResponse(HttpStatus.OK, me);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not remove the friend"));
		}
	}

	// ------------------------------------------------------------------ helpers

	/** Their open pages on owner's blog stop updating, unless they can still read it another way. */
	private void dropBlogReaders(String owner, List<String> users) throws SQLException {
		if (events == null) {
			return;
		}
		for (String user : users) {
			if (!groups.blogSharedWith(owner, user)) {
				events.drop(LiveEvents.blog(owner), user);
			}
		}
	}

	@SuppressWarnings("unchecked")
	private ResponseEntity<Map<String, Object>> groupsResponse(HttpStatus status, String owner) throws SQLException {
		List<Map<String, Object>> list = groups.groupsOf(owner);
		Map<String, String> names = new HashMap<String, String>();
		for (Map<String, Object> group : list) {
			for (Map<String, Object> member : (List<Map<String, Object>>) group.get("members")) {
				member.put("name", names.computeIfAbsent((String) member.get("user"), this::nameOf));
			}
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("groups", list);
		return respond(status, body);
	}

	private String checkName(String owner, String name, long except) throws SQLException {
		if (name.isEmpty()) {
			return "Please type in a name for the group";
		}
		if (name.length() > MAX_NAME) {
			return "A group's name can be at most " + MAX_NAME + " characters";
		}
		if (groups.nameTaken(owner, name, except)) {
			return "You already have a group called " + name;
		}
		return null;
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
		try (Connection con = authDs.getConnection(); PreparedStatement ps = con.prepareStatement(OWNER_NAME)) {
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

	private static Map<String, Object> error(String message) {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("error", message);
		return body;
	}

	private static ResponseEntity<Map<String, Object>> respond(HttpStatus status, Map<String, Object> body) {
		return new ResponseEntity<Map<String, Object>>(body, status);
	}
}
