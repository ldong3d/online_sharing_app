package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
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

import mypackage.model.Board;
import mypackage.model.Board.Role;

/** Who may do what with a board, and what the board requests accept. BoardStore is a mock. */
public class BoardControllerTest {

	private static final long BOARD = 7;
	private static final long TODO = 70;
	private static final long DONE = 71;
	private static final long OWNER_PROP = 80;
	private static final long HOURS = 81;
	private static final long ASSIGNEE = 82;
	private static final long DUE = 83;
	private static final long CARD = 90;

	private BoardStore store;
	private JdbcMocks auth;
	private PreparedStatement userExists;
	private MockMvc mvc;
	private Board board;

	@Before
	public void setUp() throws Exception {
		BoardController controller = new BoardController();
		store = mock(BoardStore.class);
		auth = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "store", store);
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();

		// alice's board: To do (one card) and Done; properties Owner (text) and Hours (number)
		board = new Board();
		board.setId(BOARD);
		board.setOwner("alice");
		board.setTitle("Website");
		board.getColumns().add(new Board.Column(TODO, "To do"));
		board.getColumns().add(new Board.Column(DONE, "Done"));
		board.getProperties().add(new Board.Property(OWNER_PROP, "Owner", Board.TEXT));
		board.getProperties().add(new Board.Property(HOURS, "Hours", Board.NUMBER));
		board.getProperties().add(new Board.Property(ASSIGNEE, "Assignee", Board.USER));
		board.getProperties().add(new Board.Property(DUE, "Due", Board.DATE));
		board.getMembers().add(new Board.Member("alice"));
		board.getMembers().add(new Board.Member("bob"));
		board.getMembers().add(new Board.Member("carol"));
		board.getCards().add(new Board.Card(CARD, TODO, "Design", null));
		when(store.load(BOARD)).thenReturn(board);
		when(store.role(BOARD, "alice")).thenReturn(Role.OWNER);
		when(store.role(BOARD, "bob")).thenReturn(Role.EDITOR);
		when(store.role(BOARD, "carol")).thenReturn(Role.VIEWER);

		userExists = mock(PreparedStatement.class);
		when(auth.connection.prepareStatement(BoardController.USER_EXISTS)).thenReturn(userExists);
		when(userExists.executeQuery()).thenAnswer(i -> resultSet(row("1", 1)));
		when(auth.connection.prepareStatement(BoardController.OWNER_NAME)).thenReturn(auth.preparedStatement);
		when(auth.preparedStatement.executeQuery()).thenAnswer(i -> resultSet(row("firstname", "Alice", "lastname", "Smith")));
	}

	private static MockHttpServletRequestBuilder as(String user, MockHttpServletRequestBuilder builder) {
		return builder.with(r -> {
			r.setRemoteUser(user);
			return r;
		});
	}

	private MvcResult send(String user, MockHttpServletRequestBuilder builder, String json) throws Exception {
		return mvc.perform(as(user, builder).contentType(MediaType.APPLICATION_JSON).content(json)).andReturn();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	private static String error(MvcResult result) throws Exception {
		return (String) body(result).get("error");
	}

	private static int status(MvcResult result) {
		return result.getResponse().getStatus();
	}

	// ----- pages and reading -----

	@Test
	public void pagesAreTheBoardViews() {
		BoardController controller = new BoardController();
		assertEquals("boards", controller.getBoardsPage());
		assertEquals("board", controller.getBoardPage());
	}

	@Test
	@SuppressWarnings("unchecked")
	public void anyoneItIsSharedWithReadsTheBoardAndLearnsTheirRole() throws Exception {
		Map<String, Object> asViewer = body(mvc.perform(as("carol", get("/boards/board")).param("id", "7")).andReturn());

		Map<String, Object> read = (Map<String, Object>) asViewer.get("board");
		assertEquals("Website", read.get("title"));
		assertEquals("viewer", read.get("role"));
		assertEquals("Smith  Alice", read.get("ownerName"));
		assertEquals(2, ((List<Object>) read.get("columns")).size());
		assertEquals("owner", ((Map<String, Object>) body(mvc.perform(as("alice", get("/boards/board")).param("id", "7")).andReturn())
				.get("board")).get("role"));
	}

	@Test
	public void strangersAndMissingBoardsGet404() throws Exception {
		MvcResult stranger = mvc.perform(as("mallory", get("/boards/board")).param("id", "7")).andReturn();
		MvcResult noId = mvc.perform(as("alice", get("/boards/board"))).andReturn();
		MvcResult change = send("mallory", put("/boards/card").param("board", "7").param("card", "90"), "{\"title\":\"x\"}");

		assertEquals(404, status(stranger));
		assertEquals(BoardController.NO_BOARD, error(stranger));
		assertEquals(404, status(noId));
		assertEquals(404, status(change));
		verify(store, never()).updateCard(anyLong(), anyLong(), any(), any(), any(), any());
	}

	@Test
	@SuppressWarnings("unchecked")
	public void listsMyBoardsAndTheOnesSharedWithMe() throws Exception {
		Map<String, Object> shared = new LinkedHashMap<String, Object>();
		shared.put("id", 9L);
		shared.put("owner", "alice");
		when(store.boardsOf("bob")).thenReturn(List.of(Map.of("id", 3L, "title", "Mine")));
		when(store.boardsSharedWith("bob")).thenReturn(new java.util.ArrayList<Map<String, Object>>(List.of(shared)));

		Map<String, Object> lists = body(mvc.perform(as("bob", get("/boards/list"))).andReturn());

		assertEquals("Mine", ((List<Map<String, Object>>) lists.get("mine")).get(0).get("title"));
		assertEquals("Smith  Alice", ((List<Map<String, Object>>) lists.get("shared")).get(0).get("ownerName"));
	}

	// ----- what each role may do -----

	@Test
	public void viewersCannotChangeAnything() throws Exception {
		String[][] tries = { { "POST", "/boards/card", "{\"columnId\":70,\"title\":\"x\"}" },
				{ "PUT", "/boards/card", "{\"title\":\"x\"}" }, { "DELETE", "/boards/card", null },
				{ "POST", "/boards/column", "{\"name\":\"x\"}" }, { "PUT", "/boards/board", "{\"title\":\"x\"}" },
				{ "DELETE", "/boards/board", null }, { "POST", "/boards/grant", "{\"user\":\"dave\"}" } };
		for (String[] t : tries) {
			MockHttpServletRequestBuilder request = t[0].equals("POST") ? post(t[1]) : t[0].equals("PUT") ? put(t[1]) : delete(t[1]);
			request.param("board", "7").param("id", "7").param("card", "90");
			MvcResult result = t[2] == null ? mvc.perform(as("carol", request)).andReturn() : send("carol", request, t[2]);
			assertEquals(t[0] + " " + t[1], 403, status(result));
			assertEquals(BoardController.VIEW_ONLY, error(result));
		}
		verify(store, never()).addCard(anyLong(), anyLong(), any(), any());
		verify(store, never()).delete(anyLong());
	}

	@Test
	public void editorsChangeCardsButNotTheBoardItself() throws Exception {
		assertEquals(200, status(send("bob", post("/boards/card").param("board", "7"), "{\"columnId\":70,\"title\":\"New\"}")));
		assertEquals(200, status(send("bob", put("/boards/card").param("board", "7").param("card", "90"), "{\"columnId\":71}")));
		assertEquals(200, status(mvc.perform(as("bob", delete("/boards/card")).param("board", "7").param("card", "90")).andReturn()));
		verify(store).addCard(eq(BOARD), eq(TODO), eq("New"), any());
		verify(store).updateCard(eq(BOARD), eq(CARD), isNull(), eq(DONE), isNull(), isNull());
		verify(store).deleteCard(BOARD, CARD);

		MvcResult[] refused = { send("bob", put("/boards/board").param("id", "7"), "{\"title\":\"Mine now\"}"),
				mvc.perform(as("bob", delete("/boards/board")).param("id", "7")).andReturn(),
				send("bob", post("/boards/column").param("board", "7"), "{\"name\":\"x\"}"),
				send("bob", post("/boards/property").param("board", "7"), "{\"name\":\"x\",\"kind\":\"text\"}"),
				send("bob", post("/boards/grant").param("board", "7"), "{\"user\":\"dave\",\"canEdit\":true}"),
				mvc.perform(as("bob", get("/boards/grants")).param("board", "7")).andReturn() };
		for (MvcResult result : refused) {
			assertEquals(403, status(result));
			assertEquals(BoardController.OWNER_ONLY, error(result));
		}
		verify(store, never()).rename(anyLong(), anyString());
		verify(store, never()).grant(anyLong(), anyString(), anyBoolean());
	}

	@Test
	@SuppressWarnings("unchecked")
	public void theOwnerCreatesRenamesAndDeletesBoards() throws Exception {
		when(store.create("alice", "Launch")).thenReturn(BOARD);

		MvcResult created = send("alice", post("/boards/board"), "{\"title\":\" Launch \"}");
		send("alice", put("/boards/board").param("id", "7"), "{\"title\":\"Site\"}");
		MvcResult deleted = mvc.perform(as("alice", delete("/boards/board")).param("id", "7")).andReturn();

		assertEquals(201, status(created));
		assertEquals("owner", ((Map<String, Object>) body(created).get("board")).get("role"));
		verify(store).rename(BOARD, "Site");
		verify(store).delete(BOARD);
		assertEquals(7.0, body(deleted).get("deleted"));
		assertEquals("Please type in a name for the board", error(send("alice", post("/boards/board"), "{\"title\":\"  \"}")));
		assertEquals(400, status(send("alice", post("/boards/board"), "{\"title\":\"" + "x".repeat(256) + "\"}")));
	}

	// ----- columns and properties -----

	@Test
	public void columnsAreCheckedBeforeChanging() throws Exception {
		send("alice", put("/boards/column").param("board", "7").param("column", "71"), "{\"name\":\"Finished\",\"position\":0}");
		verify(store).renameColumn(BOARD, DONE, "Finished");
		verify(store).moveColumn(BOARD, DONE, 0);

		MvcResult other = send("alice", put("/boards/column").param("board", "7").param("column", "999"), "{\"name\":\"x\"}");
		MvcResult full = mvc.perform(as("alice", delete("/boards/column")).param("board", "7").param("column", "70")).andReturn();
		assertEquals("This column does not exist", error(other));
		assertEquals(409, status(full));
		assertEquals("Move or delete the cards in this column first", error(full));

		assertEquals(200, status(mvc.perform(as("alice", delete("/boards/column")).param("board", "7").param("column", "71")).andReturn()));
		verify(store).deleteColumn(BOARD, DONE);
		verify(store, never()).deleteColumn(BOARD, TODO);
	}

	@Test
	public void theLastColumnStays() throws Exception {
		board.getColumns().remove(1);
		board.getCards().clear();
		MvcResult last = mvc.perform(as("alice", delete("/boards/column")).param("board", "7").param("column", "70")).andReturn();
		assertEquals("A board needs at least one column", error(last));
	}

	@Test
	public void propertiesAreTextOrNumberWithDistinctNames() throws Exception {
		assertEquals(200, status(send("alice", post("/boards/property").param("board", "7"), "{\"name\":\"Cost\",\"kind\":\"number\"}")));
		verify(store).addProperty(BOARD, "Cost", Board.NUMBER);

		assertEquals("A property is text, a number, a user or a date",
				error(send("alice", post("/boards/property").param("board", "7"), "{\"name\":\"Colour\",\"kind\":\"color\"}")));
		send("alice", post("/boards/property").param("board", "7"), "{\"name\":\"Reviewer\",\"kind\":\"user\"}");
		send("alice", post("/boards/property").param("board", "7"), "{\"name\":\"Start\",\"kind\":\"date\"}");
		verify(store).addProperty(BOARD, "Reviewer", Board.USER);
		verify(store).addProperty(BOARD, "Start", Board.DATE);
		assertEquals("This board already has a property called hours",
				error(send("alice", post("/boards/property").param("board", "7"), "{\"name\":\"hours\",\"kind\":\"text\"}")));
		assertEquals("This board already has a property called Owner",
				error(send("alice", put("/boards/property").param("board", "7").param("property", "81"), "{\"name\":\"Owner\"}")));
		send("alice", put("/boards/property").param("board", "7").param("property", "81"), "{\"name\":\"HOURS\"}"); // own name, new case
		verify(store).renameProperty(BOARD, HOURS, "HOURS");
		mvc.perform(as("alice", delete("/boards/property")).param("board", "7").param("property", "80"));
		verify(store).deleteProperty(BOARD, OWNER_PROP);
	}

	// ----- cards and values -----

	@Test
	@SuppressWarnings("unchecked")
	public void cardValuesAreCheckedAgainstTheirProperties() throws Exception {
		send("bob", put("/boards/card").param("board", "7").param("card", "90"),
				"{\"title\":\" Design v2 \",\"values\":{\"80\":\"Ann\",\"81\":12.345678}}");

		org.mockito.ArgumentCaptor<Map<Long, Object>> values = org.mockito.ArgumentCaptor.forClass(Map.class);
		verify(store).updateCard(eq(BOARD), eq(CARD), eq("Design v2"), isNull(), isNull(), values.capture());
		assertEquals("Ann", values.getValue().get(OWNER_PROP));
		assertEquals(new BigDecimal("12.3457"), values.getValue().get(HOURS));

		assertEquals("Hours must be a number", error(send("bob", put("/boards/card").param("board", "7").param("card", "90"),
				"{\"values\":{\"81\":\"lots\"}}")));
		assertEquals("Hours is too large", error(send("bob", put("/boards/card").param("board", "7").param("card", "90"),
				"{\"values\":{\"81\":\"1e20\"}}")));
		assertEquals("This property does not exist", error(send("bob", put("/boards/card").param("board", "7").param("card", "90"),
				"{\"values\":{\"999\":\"x\"}}")));
		assertEquals("Owner can be at most 4000 characters", error(send("bob", post("/boards/card").param("board", "7"),
				"{\"columnId\":70,\"title\":\"x\",\"values\":{\"80\":\"" + "x".repeat(4001) + "\"}}")));
	}

	@Test
	public void emptyValuesClearThem() {
		Map<Long, Object> out = new LinkedHashMap<Long, Object>();
		Map<String, String> in = new LinkedHashMap<String, String>();
		in.put("80", "  ");
		in.put("81", "");

		assertNull(BoardController.readValues(board, null, in, out));
		assertEquals(2, out.size());
		assertNull(out.get(OWNER_PROP));
		assertNull(out.get(HOURS));
	}

	@Test
	public void cardsOnlyGoToThisBoardsColumns() throws Exception {
		assertEquals("This column does not exist",
				error(send("bob", post("/boards/card").param("board", "7"), "{\"columnId\":999,\"title\":\"x\"}")));
		assertEquals("This column does not exist",
				error(send("bob", put("/boards/card").param("board", "7").param("card", "90"), "{\"columnId\":999}")));
		assertEquals(404, status(send("bob", put("/boards/card").param("board", "7").param("card", "999"), "{\"title\":\"x\"}")));
		assertEquals("Please type in a name for the card",
				error(send("bob", post("/boards/card").param("board", "7"), "{\"columnId\":70,\"title\":\"\"}")));
		verify(store, never()).addCard(anyLong(), anyLong(), any(), any());
		verify(store, never()).updateCard(anyLong(), anyLong(), any(), any(), any(), any());
	}

	// ----- sharing -----

	@Test
	public void theOwnerSharesToViewOrEdit() throws Exception {
		assertEquals(200, status(send("alice", post("/boards/grant").param("board", "7"), "{\"user\":\" bob \",\"canEdit\":true}")));
		send("alice", post("/boards/grant").param("board", "7"), "{\"user\":\"carol\"}");
		send("alice", post("/boards/revoke").param("board", "7"), "{\"user\":\"bob\"}");

		verify(store).grant(BOARD, "bob", true);
		verify(store).grant(BOARD, "carol", false);
		verify(store).revoke(BOARD, "bob");
	}

	@Test
	public void sharingChecksTheUser() throws Exception {
		when(userExists.executeQuery()).thenReturn(emptyResultSet());

		assertEquals("There is no user called nobody", error(send("alice", post("/boards/grant").param("board", "7"), "{\"user\":\"nobody\"}")));
		assertEquals("This is your own board", error(send("alice", post("/boards/grant").param("board", "7"), "{\"user\":\"alice\"}")));
		assertEquals("Please type in a username", error(send("alice", post("/boards/grant").param("board", "7"), "{\"user\":\"\"}")));
		verify(store, never()).grant(anyLong(), anyString(), anyBoolean());
	}

	// ----- user and date properties -----

	@Test
	@SuppressWarnings("unchecked")
	public void aCardIsAssignedToAMemberOfTheBoardWithADate() throws Exception {
		send("bob", put("/boards/card").param("board", "7").param("card", "90"),
				"{\"values\":{\"82\":\" carol \",\"83\":\"2026-12-20\"}}");

		org.mockito.ArgumentCaptor<Map<Long, Object>> values = org.mockito.ArgumentCaptor.forClass(Map.class);
		verify(store).updateCard(eq(BOARD), eq(CARD), isNull(), isNull(), isNull(), values.capture());
		assertEquals("carol", values.getValue().get(ASSIGNEE)); // a viewer can be assigned too
		assertEquals("2026-12-20", values.getValue().get(DUE));
	}

	@Test
	public void onlyMembersCanBeAssigned() throws Exception {
		MvcResult stranger = send("bob", put("/boards/card").param("board", "7").param("card", "90"), "{\"values\":{\"82\":\"mallory\"}}");
		MvcResult newCard = send("bob", post("/boards/card").param("board", "7"),
				"{\"columnId\":70,\"title\":\"x\",\"values\":{\"82\":\"mallory\"}}");

		assertEquals(400, status(stranger));
		assertEquals("Assignee must be someone this board is shared with", error(stranger));
		assertEquals("Assignee must be someone this board is shared with", error(newCard));
		verify(store, never()).updateCard(anyLong(), anyLong(), any(), any(), any(), any());
		verify(store, never()).addCard(anyLong(), anyLong(), any(), any());
	}

	@Test
	public void someoneNoLongerSharedWithStaysAssignedUntilChanged() {
		board.getCards().get(0).putValue(ASSIGNEE, "dave", null); // dave had access once
		Map<String, String> in = new LinkedHashMap<String, String>();
		in.put("82", "dave");
		Map<Long, Object> out = new LinkedHashMap<Long, Object>();

		assertNull(BoardController.readValues(board, board.card(CARD), in, out)); // saving the card as it is
		assertEquals("dave", out.get(ASSIGNEE));
		assertEquals("Assignee must be someone this board is shared with", BoardController.readValues(board, null, in, out));
	}

	@Test
	public void datesMustBeRealDays() {
		Map<Long, Object> out = new LinkedHashMap<Long, Object>();
		for (String bad : new String[] { "2026-13-01", "2026-02-30", "20/12/2026", "soon" }) {
			assertEquals(bad, "Due must be a date (yyyy-mm-dd)", BoardController.readValues(board, null, Map.of("83", bad), out));
		}
		assertNull(BoardController.readValues(board, null, Map.of("83", " ", "82", ""), out));
		assertNull(out.get(DUE));
		assertNull(out.get(ASSIGNEE));
	}

	@Test
	@SuppressWarnings("unchecked")
	public void membersComeWithTheirNames() throws Exception {
		Map<String, Object> read = (Map<String, Object>) body(mvc.perform(as("carol", get("/boards/board")).param("id", "7")).andReturn())
				.get("board");

		List<Map<String, Object>> members = (List<Map<String, Object>>) read.get("members");
		assertEquals(List.of("alice", "bob", "carol"), members.stream().map(m -> m.get("user")).collect(java.util.stream.Collectors.toList()));
		assertEquals("Smith  Alice", members.get(0).get("name"));
	}

	// ----- live updates -----

	/** The stream's text once it contains what, waiting for the background sender. */
	private static String streamed(MvcResult stream, String what) throws Exception {
		for (int i = 0; i < 100 && !stream.getResponse().getContentAsString().contains(what); i++) {
			Thread.sleep(20);
		}
		return stream.getResponse().getContentAsString();
	}

	private LiveEvents live(BoardController controller) throws Exception {
		LiveEvents events = new LiveEvents();
		ReflectionTestUtils.setField(controller, "events", events);
		// like the real store: each load is a new board (an event is sent later, from another thread)
		when(store.load(BOARD)).thenAnswer(i -> new Gson().fromJson(new Gson().toJson(board), Board.class));
		return events;
	}

	@Test
	public void everyoneWhoCanViewTheBoardSeesEachChange() throws Exception {
		BoardController controller = new BoardController();
		ReflectionTestUtils.setField(controller, "store", store);
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		LiveEvents events = live(controller);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
		try {
			MvcResult viewer = mvc.perform(as("carol", get("/boards/events")).param("board", "7")).andReturn();
			MvcResult stranger = mvc.perform(as("mallory", get("/boards/events")).param("board", "7")).andReturn();
			assertEquals(true, viewer.getRequest().isAsyncStarted());
			assertEquals(404, status(stranger));
			assertEquals(1, events.openStreams(LiveEvents.board(BOARD)));

			mvc.perform(as("bob", put("/boards/card")).param("board", "7").param("card", "90").header("X-Client-Id", "bobs-page")
					.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Design v2\"}"));

			String seen = streamed(viewer, "\"type\":\"board\"");
			org.junit.Assert.assertTrue(seen, seen.contains("\"type\":\"board\""));
			org.junit.Assert.assertTrue(seen, seen.contains("\"title\":\"Website\"")); // the whole board
			org.junit.Assert.assertTrue(seen, seen.contains("\"client\":\"bobs-page\""));
			org.junit.Assert.assertFalse("no role in what everyone gets", seen.contains("\"role\":\""));

			// a refused change sends nothing
			send("carol", put("/boards/card").param("board", "7").param("card", "90"), "{\"title\":\"x\"}");
			Thread.sleep(200);
			assertEquals(1, viewer.getResponse().getContentAsString().split("event:post", -1).length - 1);
		} finally {
			events.stop();
		}
	}

	@Test
	public void losingAccessIsToldAndEndsTheStream() throws Exception {
		BoardController controller = new BoardController();
		ReflectionTestUtils.setField(controller, "store", store);
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		LiveEvents events = live(controller);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
		try {
			MvcResult viewer = mvc.perform(as("carol", get("/boards/events")).param("board", "7")).andReturn();
			MvcResult editor = mvc.perform(as("bob", get("/boards/events")).param("board", "7")).andReturn();
			MvcResult carolsList = mvc.perform(as("carol", get("/boards/events"))).andReturn();

			send("alice", post("/boards/revoke").param("board", "7"), "{\"user\":\"carol\"}");

			org.junit.Assert.assertTrue(streamed(viewer, "revoked").contains("\"type\":\"revoked\""));
			org.junit.Assert.assertTrue(streamed(editor, "access").contains("\"type\":\"access\"")); // look again: the members changed
			org.junit.Assert.assertFalse(editor.getResponse().getContentAsString().contains("revoked"));
			org.junit.Assert.assertTrue(streamed(carolsList, "boards").contains("\"type\":\"boards\""));
			assertEquals("only bob's page is left", 1, events.openStreams(LiveEvents.board(BOARD)));

			mvc.perform(as("alice", delete("/boards/board")).param("id", "7"));

			org.junit.Assert.assertTrue(streamed(editor, "deleted").contains("\"type\":\"deleted\""));
			assertEquals(0, events.openStreams(LiveEvents.board(BOARD)));
		} finally {
			events.stop();
		}
	}
}
