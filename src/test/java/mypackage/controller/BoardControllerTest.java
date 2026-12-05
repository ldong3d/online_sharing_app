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

		assertEquals("A property is either text or a number",
				error(send("alice", post("/boards/property").param("board", "7"), "{\"name\":\"Due\",\"kind\":\"date\"}")));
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

		assertNull(BoardController.readValues(board, in, out));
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
}
