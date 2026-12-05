package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import mypackage.model.Board;
import mypackage.model.Board.Role;

/** BoardStore against an in-memory H2 database with the dev schema (db/dev-web.sql). */
public class BoardStoreTest {

	private DriverManagerDataSource ds;
	private BoardStore store;

	@Before
	public void setUp() {
		ds = new DriverManagerDataSource("jdbc:h2:mem:boards-" + UUID.randomUUID()
				+ ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=RUNSCRIPT FROM 'classpath:db/dev-web.sql'");
		store = new BoardStore(ds);
	}

	private int rows(String table) throws SQLException {
		try (Connection con = ds.getConnection(); Statement st = con.createStatement();
				ResultSet rs = st.executeQuery("select count(*) from " + table)) {
			rs.next();
			return rs.getInt(1);
		}
	}

	private static Map<Long, Object> values(Object... pairs) {
		Map<Long, Object> values = new LinkedHashMap<Long, Object>();
		for (int i = 0; i < pairs.length; i += 2) {
			values.put((Long) pairs[i], pairs[i + 1]);
		}
		return values;
	}

	private static List<String> titlesIn(Board board, Board.Column column) {
		return board.getCards().stream().filter(c -> c.getColumnId() == column.getId()).map(Board.Card::getTitle)
				.collect(Collectors.toList());
	}

	@Test
	public void aNewBoardHasThreeColumnsAndBelongsToItsOwner() throws Exception {
		long id = store.create("alice", "Website");

		Board board = store.load(id);
		assertEquals("Website", board.getTitle());
		assertEquals("alice", board.getOwner());
		assertEquals(List.of("To do", "Doing", "Done"), board.getColumns().stream().map(Board.Column::getName).collect(Collectors.toList()));
		assertEquals(Role.OWNER, store.role(id, "alice"));
		assertNull(store.role(id, "bob"));
		assertNull(store.role(id + 1000, "alice"));
		assertNull(store.load(id + 1000));
	}

	@Test
	public void cardsKeepTheirTextAndNumberValues() throws Exception {
		long id = store.create("alice", "Website");
		long owner = store.addProperty(id, "Owner", Board.TEXT);
		long hours = store.addProperty(id, "Hours", Board.NUMBER);
		Board board = store.load(id);
		long todo = board.getColumns().get(0).getId();

		long card = store.addCard(id, todo, "Design", values(owner, "Ann", hours, new BigDecimal("12.5000")));
		store.addCard(id, todo, "Copy", values(hours, new BigDecimal("10.0000")));

		board = store.load(id);
		assertEquals(List.of("Owner", "Hours"), board.getProperties().stream().map(Board.Property::getName).collect(Collectors.toList()));
		assertTrue(board.getProperties().get(1).isNumber());
		Board.Card design = board.card(card);
		assertEquals("Ann", design.value(owner));
		assertEquals(new BigDecimal("12.5"), design.value(hours));
		assertEquals("10", board.getCards().get(1).value(hours).toString()); // not 1E+1
		assertNull(board.getCards().get(1).value(owner));

		// change one value, clear another
		store.updateCard(id, card, null, null, null, values(owner, "Ben", hours, null));
		design = store.load(id).card(card);
		assertEquals("Ben", design.value(owner));
		assertNull(design.value(hours));
		assertEquals(1 + 0 + 1, rows("board_value")); // Ben, and Copy's hours
	}

	@Test
	public void userAndDateValuesAreKeptAsText() throws Exception {
		long id = store.create("alice", "Website");
		long assignee = store.addProperty(id, "Assignee", Board.USER);
		long due = store.addProperty(id, "Due", Board.DATE);
		long card = store.addCard(id, store.load(id).getColumns().get(0).getId(), "Design", values(assignee, "bob", due, "2026-12-20"));

		Board board = store.load(id);
		assertEquals(Board.USER, board.getProperties().get(0).getKind());
		assertEquals(Board.DATE, board.getProperties().get(1).getKind());
		assertEquals("bob", board.card(card).value(assignee));
		assertEquals("2026-12-20", board.card(card).value(due));
	}

	@Test
	public void cardsMoveBetweenColumnsAndWithinOne() throws Exception {
		long id = store.create("alice", "Website");
		Board board = store.load(id);
		Board.Column todo = board.getColumns().get(0);
		Board.Column doing = board.getColumns().get(1);
		long a = store.addCard(id, todo.getId(), "A", values());
		store.addCard(id, todo.getId(), "B", values());
		long c = store.addCard(id, todo.getId(), "C", values());
		assertEquals(List.of("A", "B", "C"), titlesIn(store.load(id), todo));

		store.updateCard(id, c, null, null, 0, null); // to the top
		assertEquals(List.of("C", "A", "B"), titlesIn(store.load(id), todo));

		store.updateCard(id, a, "A!", doing.getId(), null, null); // to another column (bottom), renamed
		board = store.load(id);
		assertEquals(List.of("C", "B"), titlesIn(board, todo));
		assertEquals(List.of("A!"), titlesIn(board, doing));

		store.updateCard(id, c, null, doing.getId(), 0, null); // to the top of another column
		assertEquals(List.of("C", "A!"), titlesIn(store.load(id), doing));
		store.updateCard(id, c, null, null, 99, null); // past the end = the bottom
		assertEquals(List.of("A!", "C"), titlesIn(store.load(id), doing));
	}

	@Test
	public void columnsAreAddedRenamedMovedAndDeletedWhenEmpty() throws Exception {
		long id = store.create("alice", "Website");
		long review = store.addColumn(id, "Review");
		Board board = store.load(id);
		long todo = board.getColumns().get(0).getId();

		store.renameColumn(id, review, "QA");
		store.moveColumn(id, review, 1);
		assertEquals(List.of("To do", "QA", "Doing", "Done"),
				store.load(id).getColumns().stream().map(Board.Column::getName).collect(Collectors.toList()));

		store.addCard(id, todo, "Card", values());
		store.deleteColumn(id, todo); // not empty: kept
		store.deleteColumn(id, review);
		assertEquals(List.of("To do", "Doing", "Done"),
				store.load(id).getColumns().stream().map(Board.Column::getName).collect(Collectors.toList()));
	}

	@Test
	public void deletingAPropertyRemovesItsValues() throws Exception {
		long id = store.create("alice", "Website");
		long hours = store.addProperty(id, "Hours", Board.NUMBER);
		store.renameProperty(id, hours, "Days");
		store.addCard(id, store.load(id).getColumns().get(0).getId(), "Card", values(hours, BigDecimal.ONE));
		assertEquals("Days", store.load(id).getProperties().get(0).getName());

		store.deleteProperty(id, hours);

		assertEquals(0, store.load(id).getProperties().size());
		assertEquals(0, rows("board_value"));
	}

	@Test
	public void idsFromAnotherBoardChangeNothing() throws Exception {
		long mine = store.create("alice", "Mine");
		long theirs = store.create("carol", "Theirs");
		Board other = store.load(theirs);
		long theirColumn = other.getColumns().get(0).getId();
		long theirProperty = store.addProperty(theirs, "Cost", Board.NUMBER);
		long theirCard = store.addCard(theirs, theirColumn, "Secret", values(theirProperty, BigDecimal.TEN));

		store.renameColumn(mine, theirColumn, "Hacked");
		store.deleteColumn(mine, store.addColumn(theirs, "Empty"));
		store.renameProperty(mine, theirProperty, "Hacked");
		store.deleteProperty(mine, theirProperty);
		store.updateCard(mine, theirCard, "Hacked", null, null, null);
		store.deleteCard(mine, theirCard);

		other = store.load(theirs);
		assertEquals("To do", other.getColumns().get(0).getName());
		assertEquals(4, other.getColumns().size());
		assertEquals("Cost", other.getProperties().get(0).getName());
		assertEquals("Secret", other.card(theirCard).getTitle());
		assertEquals(BigDecimal.TEN, other.card(theirCard).value(theirProperty));
	}

	@Test
	public void sharingSetsWhatEachUserMayDo() throws Exception {
		long id = store.create("alice", "Website");

		store.grant(id, "bob", true);
		store.grant(id, "carol", false);
		assertEquals(List.of("alice", "bob", "carol"),
				store.load(id).getMembers().stream().map(Board.Member::getUser).collect(Collectors.toList()));
		assertEquals(Role.EDITOR, store.role(id, "bob"));
		assertEquals(Role.VIEWER, store.role(id, "carol"));
		assertEquals(List.of("bob", "carol"), store.grants(id).stream().map(g -> g.get("user")).collect(Collectors.toList()));

		store.grant(id, "bob", false); // changed, not added twice
		assertEquals(Role.VIEWER, store.role(id, "bob"));
		assertEquals(2, store.grants(id).size());
		List<Map<String, Object>> shared = store.boardsSharedWith("bob");
		assertEquals("Website", shared.get(0).get("title"));
		assertEquals("alice", shared.get(0).get("owner"));
		assertEquals(false, shared.get(0).get("canEdit"));

		store.revoke(id, "bob");
		assertNull(store.role(id, "bob"));
		assertEquals(List.of("alice", "carol"),
				store.load(id).getMembers().stream().map(Board.Member::getUser).collect(Collectors.toList()));
		assertTrue(store.boardsSharedWith("bob").isEmpty());
	}

	@Test
	public void listsTheOwnersBoardsWithTheirCardCounts() throws Exception {
		long b = store.create("alice", "B board");
		store.create("alice", "A board");
		store.create("carol", "Not mine");
		store.addCard(b, store.load(b).getColumns().get(0).getId(), "Card", values());

		List<Map<String, Object>> mine = store.boardsOf("alice");

		assertEquals(List.of("A board", "B board"), mine.stream().map(m -> m.get("title")).collect(Collectors.toList()));
		assertEquals(1, mine.get(1).get("cards"));
	}

	@Test
	public void deletingABoardRemovesEverythingOnIt() throws Exception {
		long id = store.create("alice", "Website");
		long kept = store.create("alice", "Kept");
		long hours = store.addProperty(id, "Hours", Board.NUMBER);
		store.addCard(id, store.load(id).getColumns().get(0).getId(), "Card", values(hours, BigDecimal.ONE));
		store.addCard(kept, store.load(kept).getColumns().get(0).getId(), "Other", values());
		store.grant(id, "bob", true);

		store.delete(id);

		assertNull(store.load(id));
		assertEquals(1, rows("user_board"));
		assertEquals(3, rows("board_column"));
		assertEquals(0, rows("board_property"));
		assertEquals(1, rows("board_card"));
		assertEquals(0, rows("board_value"));
		assertEquals(0, rows("board_grant"));
	}
}
