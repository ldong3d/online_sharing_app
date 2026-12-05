package mypackage.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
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

import mypackage.model.Board;
import mypackage.model.Board.Role;
import mypackage.model.BoardForm;

/**
 * Project boards: Kanban columns of cards, with the board's own text, number, user and
 * date properties (static/views/boards.html lists them, static/views/board.html shows one).
 * A user property is set to one of the board's members: its owner or someone it is shared
 * with (to view or to edit).
 * <p>
 * Who may do what is checked on every request: the owner does everything; a user it is
 * shared with "can edit" adds, changes, moves and deletes cards; "can view" only looks.
 * Every change answers with the whole board as it now is: {"board": {...}}.
 * <p>
 * Live updates (LiveEvents): a board page listens on /boards/events?board=, and every
 * change is pushed to everyone viewing the board: {"type":"board","board":{...},"client"}
 * (the whole board, without the reader's role), "access" when its sharing changed (look
 * again: your role or the members may differ), "revoked" to the user it is no longer
 * shared with, "deleted" when the owner deleted it. The boards list listens on
 * /boards/events and gets {"type":"boards"} when it should look again.
 */
@Controller
public class BoardController {

	static final String USER_EXISTS = "select 1 from users where user_name=?";
	static final String OWNER_NAME = "select firstname,lastname from users where user_name=?";

	static final String NO_BOARD = "This board does not exist or is not shared with you";
	static final String VIEW_ONLY = "You can only view this board";
	static final String OWNER_ONLY = "Only the board's owner can do this";

	static final int MAX_TITLE = 255;
	static final int MAX_NAME = 100;
	static final int MAX_TEXT = 4000;
	static final int MAX_COLUMNS = 20;
	static final int MAX_PROPERTIES = 20;
	static final int MAX_CARDS = 500;
	/** numbers are kept with 4 decimals, below this size */
	static final BigDecimal MAX_NUMBER = new BigDecimal("1000000000000000");

	@Autowired
	private BoardStore store;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDs;

	@Autowired(required = false)
	private LiveEvents events;

	// ------------------------------------------------------------------ pages

	@RequestMapping(value = "/boards.do", method = RequestMethod.GET)
	public String getBoardsPage() {
		return "boards";
	}

	@RequestMapping(value = "/board.do", method = RequestMethod.GET)
	public String getBoardPage() {
		return "board";
	}

	// ------------------------------------------------------------------ boards

	/** {"mine": [{id, title, modifyDate, cards}], "shared": [{id, title, owner, ownerName, canEdit, date}]} */
	@RequestMapping(value = "/boards/list", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> list(HttpServletRequest request) {
		try {
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("mine", store.boardsOf(request.getRemoteUser()));
			List<Map<String, Object>> shared = store.boardsSharedWith(request.getRemoteUser());
			Map<String, String> names = new HashMap<String, String>();
			for (Map<String, Object> board : shared) {
				board.put("ownerName", names.computeIfAbsent((String) board.get("owner"), this::ownerName));
			}
			body.put("shared", shared);
			return respond(HttpStatus.OK, body);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load the boards"));
		}
	}

	@RequestMapping(value = "/boards/board", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> get(@RequestParam(value = "id", required = false) Long id,
			HttpServletRequest request) {
		try {
			Role role = id == null ? null : store.role(id, request.getRemoteUser());
			if (role == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_BOARD));
			}
			return boardResponse(HttpStatus.OK, id, role);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load the board"));
		}
	}

	/** Live updates of a board (?board=, for anyone who may view it), or of your list of boards (no board). */
	@RequestMapping(value = "/boards/events", method = RequestMethod.GET, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	@ResponseBody // also when the stream ends: no page to show
	public Object events(@RequestParam(value = "board", required = false) Long boardId, HttpServletRequest request)
			throws SQLException {
		String me = request.getRemoteUser();
		if (events == null) {
			return ResponseEntity.notFound().build();
		}
		if (boardId == null) {
			return events.subscribe(LiveEvents.boardsOf(me), me);
		}
		if (store.role(boardId, me) == null) {
			return ResponseEntity.notFound().build(); // the page's EventSource gives up
		}
		return events.subscribe(LiveEvents.board(boardId), me);
	}

	@RequestMapping(value = "/boards/board", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> create(@RequestBody BoardForm form, HttpServletRequest request) {
		String title = trim(form.getTitle());
		String problem = checkName(title, "board", MAX_TITLE);
		if (problem != null) {
			return respond(HttpStatus.BAD_REQUEST, error(problem));
		}
		try {
			ResponseEntity<Map<String, Object>> created = boardResponse(HttpStatus.CREATED, store.create(request.getRemoteUser(), title),
					Role.OWNER);
			listsChanged(List.of(request.getRemoteUser()));
			return created;
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not create the board"));
		}
	}

	@RequestMapping(value = "/boards/board", method = RequestMethod.PUT, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> rename(@RequestParam(value = "id", required = false) Long id,
			@RequestBody BoardForm form, HttpServletRequest request) {
		return change(id, request, true, board -> {
			String title = trim(form.getTitle());
			String problem = checkName(title, "board", MAX_TITLE);
			if (problem != null) {
				return respond(HttpStatus.BAD_REQUEST, error(problem));
			}
			store.rename(board.getId(), title);
			listsChanged(members(board));
			return null;
		});
	}

	@RequestMapping(value = "/boards/board", method = RequestMethod.DELETE, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> delete(@RequestParam(value = "id", required = false) Long id,
			HttpServletRequest request) {
		return change(id, request, true, board -> {
			store.delete(board.getId());
			if (events != null) {
				events.close(LiveEvents.board(board.getId()), event("deleted"));
			}
			listsChanged(members(board));
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("deleted", board.getId());
			return respond(HttpStatus.OK, body);
		});
	}

	// ------------------------------------------------------------------ columns (owner)

	@RequestMapping(value = "/boards/column", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> addColumn(@RequestParam(value = "board", required = false) Long boardId,
			@RequestBody BoardForm form, HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			String name = trim(form.getName());
			String problem = checkName(name, "column", MAX_NAME);
			if (problem == null && board.getColumns().size() >= MAX_COLUMNS) {
				problem = "A board can have at most " + MAX_COLUMNS + " columns";
			}
			if (problem != null) {
				return respond(HttpStatus.BAD_REQUEST, error(problem));
			}
			store.addColumn(board.getId(), name);
			return null;
		});
	}

	/** Renames the column ("name") and/or moves it ("position", 0 = first). */
	@RequestMapping(value = "/boards/column", method = RequestMethod.PUT, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> changeColumn(@RequestParam(value = "board", required = false) Long boardId,
			@RequestParam(value = "column", required = false) Long columnId, @RequestBody BoardForm form,
			HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			if (columnId == null || board.column(columnId) == null) {
				return respond(HttpStatus.NOT_FOUND, error("This column does not exist"));
			}
			if (form.getName() != null) {
				String name = trim(form.getName());
				String problem = checkName(name, "column", MAX_NAME);
				if (problem != null) {
					return respond(HttpStatus.BAD_REQUEST, error(problem));
				}
				store.renameColumn(board.getId(), columnId, name);
			}
			if (form.getPosition() != null) {
				store.moveColumn(board.getId(), columnId, form.getPosition());
			}
			return null;
		});
	}

	@RequestMapping(value = "/boards/column", method = RequestMethod.DELETE, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> deleteColumn(@RequestParam(value = "board", required = false) Long boardId,
			@RequestParam(value = "column", required = false) Long columnId, HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			if (columnId == null || board.column(columnId) == null) {
				return respond(HttpStatus.NOT_FOUND, error("This column does not exist"));
			}
			for (Board.Card card : board.getCards()) {
				if (card.getColumnId() == columnId) {
					return respond(HttpStatus.CONFLICT, error("Move or delete the cards in this column first"));
				}
			}
			if (board.getColumns().size() == 1) {
				return respond(HttpStatus.CONFLICT, error("A board needs at least one column"));
			}
			store.deleteColumn(board.getId(), columnId);
			return null;
		});
	}

	// ------------------------------------------------------------------ properties (owner)

	@RequestMapping(value = "/boards/property", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> addProperty(@RequestParam(value = "board", required = false) Long boardId,
			@RequestBody BoardForm form, HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			String name = trim(form.getName());
			String problem = checkName(name, "property", MAX_NAME);
			if (problem == null && !Board.isKind(form.getKind())) {
				problem = "A property is text, a number, a user or a date";
			}
			if (problem == null && sameName(board, name, -1)) {
				problem = "This board already has a property called " + name;
			}
			if (problem == null && board.getProperties().size() >= MAX_PROPERTIES) {
				problem = "A board can have at most " + MAX_PROPERTIES + " properties";
			}
			if (problem != null) {
				return respond(HttpStatus.BAD_REQUEST, error(problem));
			}
			store.addProperty(board.getId(), name, form.getKind());
			return null;
		});
	}

	/** Renames a property (its kind stays). */
	@RequestMapping(value = "/boards/property", method = RequestMethod.PUT, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> renameProperty(@RequestParam(value = "board", required = false) Long boardId,
			@RequestParam(value = "property", required = false) Long propertyId, @RequestBody BoardForm form,
			HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			if (propertyId == null || board.property(propertyId) == null) {
				return respond(HttpStatus.NOT_FOUND, error("This property does not exist"));
			}
			String name = trim(form.getName());
			String problem = checkName(name, "property", MAX_NAME);
			if (problem == null && sameName(board, name, propertyId)) {
				problem = "This board already has a property called " + name;
			}
			if (problem != null) {
				return respond(HttpStatus.BAD_REQUEST, error(problem));
			}
			store.renameProperty(board.getId(), propertyId, name);
			return null;
		});
	}

	/** Deletes the property and its value on every card. */
	@RequestMapping(value = "/boards/property", method = RequestMethod.DELETE, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> deleteProperty(@RequestParam(value = "board", required = false) Long boardId,
			@RequestParam(value = "property", required = false) Long propertyId, HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			if (propertyId == null || board.property(propertyId) == null) {
				return respond(HttpStatus.NOT_FOUND, error("This property does not exist"));
			}
			store.deleteProperty(board.getId(), propertyId);
			return null;
		});
	}

	// ------------------------------------------------------------------ cards (owner and editors)

	@RequestMapping(value = "/boards/card", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> addCard(@RequestParam(value = "board", required = false) Long boardId,
			@RequestBody BoardForm form, HttpServletRequest request) {
		return change(boardId, request, false, board -> {
			if (form.getColumnId() == null || board.column(form.getColumnId()) == null) {
				return respond(HttpStatus.BAD_REQUEST, error("This column does not exist"));
			}
			String title = trim(form.getTitle());
			String problem = checkName(title, "card", MAX_TITLE);
			if (problem == null && board.getCards().size() >= MAX_CARDS) {
				problem = "A board can have at most " + MAX_CARDS + " cards";
			}
			Map<Long, Object> values = new LinkedHashMap<Long, Object>();
			if (problem == null) {
				problem = readValues(board, null, form.getValues(), values);
			}
			if (problem != null) {
				return respond(HttpStatus.BAD_REQUEST, error(problem));
			}
			store.addCard(board.getId(), form.getColumnId(), title, values);
			listsChanged(List.of(board.getOwner())); // its card count
			return null;
		});
	}

	/** Changes what the body gives: title, columnId and/or position (moving it), values. */
	@RequestMapping(value = "/boards/card", method = RequestMethod.PUT, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> changeCard(@RequestParam(value = "board", required = false) Long boardId,
			@RequestParam(value = "card", required = false) Long cardId, @RequestBody BoardForm form,
			HttpServletRequest request) {
		return change(boardId, request, false, board -> {
			if (cardId == null || board.card(cardId) == null) {
				return respond(HttpStatus.NOT_FOUND, error("This card does not exist"));
			}
			if (form.getColumnId() != null && board.column(form.getColumnId()) == null) {
				return respond(HttpStatus.BAD_REQUEST, error("This column does not exist"));
			}
			String title = form.getTitle() == null ? null : trim(form.getTitle());
			String problem = title == null ? null : checkName(title, "card", MAX_TITLE);
			Map<Long, Object> values = form.getValues() == null ? null : new LinkedHashMap<Long, Object>();
			if (problem == null && values != null) {
				problem = readValues(board, board.card(cardId), form.getValues(), values);
			}
			if (problem != null) {
				return respond(HttpStatus.BAD_REQUEST, error(problem));
			}
			store.updateCard(board.getId(), cardId, title, form.getColumnId(), form.getPosition(), values);
			return null;
		});
	}

	@RequestMapping(value = "/boards/card", method = RequestMethod.DELETE, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> deleteCard(@RequestParam(value = "board", required = false) Long boardId,
			@RequestParam(value = "card", required = false) Long cardId, HttpServletRequest request) {
		return change(boardId, request, false, board -> {
			if (cardId == null || board.card(cardId) == null) {
				return respond(HttpStatus.NOT_FOUND, error("This card does not exist"));
			}
			store.deleteCard(board.getId(), cardId);
			listsChanged(List.of(board.getOwner()));
			return null;
		});
	}

	// ------------------------------------------------------------------ sharing (owner)

	/** {"grants": [{user, canEdit, date}]} */
	@RequestMapping(value = "/boards/grants", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> grants(@RequestParam(value = "board", required = false) Long boardId,
			HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			Map<String, Object> body = new LinkedHashMap<String, Object>();
			body.put("grants", store.grants(board.getId()));
			return respond(HttpStatus.OK, body);
		});
	}

	/** {"user", "canEdit"}: shares the board, or changes what that user may do. */
	@RequestMapping(value = "/boards/grant", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> grant(@RequestParam(value = "board", required = false) Long boardId,
			@RequestBody BoardForm form, HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			String user = trim(form.getUser());
			if (user.isEmpty()) {
				return respond(HttpStatus.BAD_REQUEST, error("Please type in a username"));
			}
			if (user.equals(request.getRemoteUser())) {
				return respond(HttpStatus.BAD_REQUEST, error("This is your own board"));
			}
			if (!userExists(user)) {
				return respond(HttpStatus.NOT_FOUND, error("There is no user called " + user));
			}
			store.grant(board.getId(), user, Boolean.TRUE.equals(form.getCanEdit()));
			accessChanged(board.getId());
			listsChanged(List.of(user));
			return success();
		});
	}

	@RequestMapping(value = "/boards/revoke", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> revoke(@RequestParam(value = "board", required = false) Long boardId,
			@RequestBody BoardForm form, HttpServletRequest request) {
		return change(boardId, request, true, board -> {
			if (form.getUser() == null) {
				return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
			}
			store.revoke(board.getId(), form.getUser());
			if (events != null) {
				events.drop(LiveEvents.board(board.getId()), form.getUser(), event("revoked")); // their open pages are told, then closed
			}
			accessChanged(board.getId());
			listsChanged(List.of(form.getUser()));
			return success();
		});
	}

	// ------------------------------------------------------------------ helpers

	/** A change to a board; null means "done: answer with the board". */
	private interface Change {
		ResponseEntity<Map<String, Object>> apply(Board board) throws SQLException;
	}

	/** Checks the user may make the change (ownerOnly, or editing cards), then makes it. */
	private ResponseEntity<Map<String, Object>> change(Long boardId, HttpServletRequest request, boolean ownerOnly,
			Change change) {
		try {
			Role role = boardId == null ? null : store.role(boardId, request.getRemoteUser());
			if (role == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_BOARD));
			}
			if (!role.canEditCards() || (ownerOnly && role != Role.OWNER)) {
				return respond(HttpStatus.FORBIDDEN, error(role.canEditCards() ? OWNER_ONLY : VIEW_ONLY));
			}
			Board board = store.load(boardId);
			if (board == null) {
				return respond(HttpStatus.NOT_FOUND, error(NO_BOARD));
			}
			ResponseEntity<Map<String, Object>> answer = change.apply(board);
			if (answer != null) {
				return answer;
			}
			boardChanged(boardId, request);
			return boardResponse(HttpStatus.OK, boardId, role);
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not save the board"));
		}
	}

	// ------------------------------------------------------------------ live updates

	private static Map<String, Object> event(String type) {
		Map<String, Object> event = new LinkedHashMap<String, Object>();
		event.put("type", type);
		return event;
	}

	/** Pushes the board as it now is to everyone viewing it ("client": the page that changed it). */
	private void boardChanged(long boardId, HttpServletRequest request) throws SQLException {
		if (events == null) {
			return;
		}
		Board board = store.load(boardId); // its own copy: it is sent later, from another thread
		if (board == null) {
			return;
		}
		named(board);
		Map<String, Object> event = event("board");
		event.put("board", board);
		if (request.getHeader("X-Client-Id") != null) {
			event.put("client", request.getHeader("X-Client-Id"));
		}
		events.publish(LiveEvents.board(boardId), event);
	}

	private void accessChanged(long boardId) {
		if (events != null) {
			events.publish(LiveEvents.board(boardId), event("access"));
		}
	}

	/** These users' lists of boards should look again. */
	private void listsChanged(Collection<String> users) {
		if (events != null) {
			for (String user : users) {
				events.publish(LiveEvents.boardsOf(user), event("boards"));
			}
		}
	}

	private static List<String> members(Board board) {
		List<String> users = new ArrayList<String>();
		for (Board.Member member : board.getMembers()) {
			users.add(member.getUser());
		}
		return users;
	}

	/** Fills in the names of the owner and the members. */
	private void named(Board board) {
		board.setOwnerName(ownerName(board.getOwner()));
		for (Board.Member member : board.getMembers()) {
			member.setName(member.getUser().equals(board.getOwner()) ? board.getOwnerName() : ownerName(member.getUser()));
		}
	}

	private ResponseEntity<Map<String, Object>> boardResponse(HttpStatus status, long boardId, Role role) throws SQLException {
		Board board = store.load(boardId);
		if (board == null) {
			return respond(HttpStatus.NOT_FOUND, error(NO_BOARD));
		}
		board.setRole(role);
		named(board);
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("board", board);
		return respond(status, body);
	}

	/**
	 * Checks the values against the board's properties and puts them, ready to store, in
	 * out (property id -> String, BigDecimal, or null to clear). Returns a problem, or null.
	 * A user must be a member of the board, unless the card (current, null for a new
	 * card) already has them: someone the board is no longer shared with stays assigned
	 * until it is changed.
	 */
	static String readValues(Board board, Board.Card current, Map<String, String> values, Map<Long, Object> out) {
		if (values == null) {
			return null;
		}
		for (Map.Entry<String, String> value : values.entrySet()) {
			Board.Property property;
			try {
				property = board.property(Long.parseLong(value.getKey()));
			} catch (NumberFormatException e) {
				property = null;
			}
			if (property == null) {
				return "This property does not exist";
			}
			String raw = value.getValue() == null ? "" : value.getValue();
			if (Board.USER.equals(property.getKind())) {
				String user = raw.trim();
				boolean kept = current != null && user.equals(current.value(property.getId()));
				if (!user.isEmpty() && !kept && !board.isMember(user)) {
					return property.getName() + " must be someone this board is shared with";
				}
				out.put(property.getId(), user.isEmpty() ? null : user);
				continue;
			}
			if (Board.DATE.equals(property.getKind())) {
				String day = raw.trim();
				try {
					out.put(property.getId(), day.isEmpty() ? null : LocalDate.parse(day).toString());
				} catch (DateTimeParseException e) {
					return property.getName() + " must be a date (yyyy-mm-dd)";
				}
				continue;
			}
			if (!property.isNumber()) {
				if (raw.length() > MAX_TEXT) {
					return property.getName() + " can be at most " + MAX_TEXT + " characters";
				}
				out.put(property.getId(), raw.trim().isEmpty() ? null : raw);
				continue;
			}
			raw = raw.trim();
			if (raw.isEmpty()) {
				out.put(property.getId(), null);
				continue;
			}
			BigDecimal number;
			try {
				number = new BigDecimal(raw).setScale(4, RoundingMode.HALF_UP);
			} catch (NumberFormatException | ArithmeticException e) {
				return property.getName() + " must be a number";
			}
			if (number.abs().compareTo(MAX_NUMBER) >= 0) {
				return property.getName() + " is too large";
			}
			out.put(property.getId(), number);
		}
		return null;
	}

	private static boolean sameName(Board board, String name, long except) {
		for (Board.Property property : board.getProperties()) {
			if (property.getId() != except && property.getName().equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	private static String checkName(String name, String what, int max) {
		if (name.isEmpty()) {
			return "Please type in a name for the " + what;
		}
		if (name.length() > max) {
			return "The " + what + "'s name can be at most " + max + " characters";
		}
		return null;
	}

	private static String trim(String text) {
		return text == null ? "" : text.trim();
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
