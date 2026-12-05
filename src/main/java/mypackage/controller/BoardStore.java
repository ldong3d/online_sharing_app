package mypackage.controller;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import mypackage.model.Board;
import mypackage.model.Board.Role;

/**
 * The project boards in the database (tables user_board, board_column, board_property,
 * board_card, board_value and board_grant). BoardController checks who may do what and
 * that the column, property and card ids belong to the board; every statement here still
 * names the board, so an id from another board changes nothing.
 */
@Component
public class BoardStore {

	/** The columns a new board starts with. */
	static final String[] FIRST_COLUMNS = { "To do", "Doing", "Done" };

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	public BoardStore() {
	}

	BoardStore(DataSource ds) {
		this.ds = ds;
	}

	/** Changes that write several rows happen all together or not at all. */
	private interface Work<T> {
		T run(Connection con) throws SQLException;
	}

	private <T> T inTransaction(Work<T> work) throws SQLException {
		try (Connection con = ds.getConnection()) {
			boolean auto = con.getAutoCommit();
			con.setAutoCommit(false);
			try {
				T result = work.run(con);
				con.commit();
				return result;
			} catch (SQLException | RuntimeException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(auto);
			}
		}
	}

	private static Timestamp now() {
		return new Timestamp(System.currentTimeMillis());
	}

	private static String iso(Timestamp time) {
		return time == null ? null : new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(time);
	}

	/** 12.5000 -> 12.5, 10.0000 -> 10 (not 1E+1) */
	static BigDecimal plain(BigDecimal number) {
		BigDecimal stripped = number.stripTrailingZeros();
		return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
	}

	private static long insert(Connection con, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			bind(ps, params);
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return keys.getLong(1);
			}
		}
	}

	private static int update(Connection con, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			bind(ps, params);
			return ps.executeUpdate();
		}
	}

	private static void bind(PreparedStatement ps, Object... params) throws SQLException {
		for (int i = 0; i < params.length; i++) {
			ps.setObject(i + 1, params[i]);
		}
	}

	private static List<Long> ids(Connection con, String sql, Object... params) throws SQLException {
		List<Long> ids = new ArrayList<Long>();
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					ids.add(rs.getLong(1));
				}
			}
		}
		return ids;
	}

	private static void touch(Connection con, long boardId) throws SQLException {
		update(con, "update user_board set modify_date=? where board_id=?", now(), boardId);
	}

	private static int nextPosition(Connection con, String table, long boardId) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement("select coalesce(max(position),-1)+1 from " + table + " where board_id=?")) {
			ps.setLong(1, boardId);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		}
	}

	// ------------------------------------------------------------------ boards

	/** What user may do with the board, or null when it does not exist or is not shared with them. */
	public Role role(long boardId, String user) throws SQLException {
		try (Connection con = ds.getConnection()) {
			try (PreparedStatement ps = con.prepareStatement("select owner_name from user_board where board_id=?")) {
				ps.setLong(1, boardId);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						return null;
					}
					if (rs.getString(1).equals(user)) {
						return Role.OWNER;
					}
				}
			}
			try (PreparedStatement ps = con.prepareStatement("select can_edit from board_grant where board_id=? and shared_with=?")) {
				ps.setLong(1, boardId);
				ps.setString(2, user);
				try (ResultSet rs = ps.executeQuery()) {
					return !rs.next() ? null : rs.getBoolean(1) ? Role.EDITOR : Role.VIEWER;
				}
			}
		}
	}

	/** The whole board, or null. */
	public Board load(long boardId) throws SQLException {
		try (Connection con = ds.getConnection()) {
			Board board = new Board();
			try (PreparedStatement ps = con.prepareStatement("select owner_name,title,modify_date from user_board where board_id=?")) {
				ps.setLong(1, boardId);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						return null;
					}
					board.setId(boardId);
					board.setOwner(rs.getString("owner_name"));
					board.setTitle(rs.getString("title"));
					board.setModifyDate(iso(rs.getTimestamp("modify_date")));
					board.getMembers().add(new Board.Member(board.getOwner()));
				}
			}
			try (PreparedStatement ps = con.prepareStatement("select shared_with from board_grant where board_id=? order by shared_with")) {
				ps.setLong(1, boardId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						board.getMembers().add(new Board.Member(rs.getString(1)));
					}
				}
			}
			try (PreparedStatement ps = con.prepareStatement(
					"select column_id,name from board_column where board_id=? order by position,column_id")) {
				ps.setLong(1, boardId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						board.getColumns().add(new Board.Column(rs.getLong("column_id"), rs.getString("name")));
					}
				}
			}
			try (PreparedStatement ps = con.prepareStatement(
					"select property_id,name,kind from board_property where board_id=? order by position,property_id")) {
				ps.setLong(1, boardId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						board.getProperties().add(new Board.Property(rs.getLong("property_id"), rs.getString("name"), rs.getString("kind")));
					}
				}
			}
			try (PreparedStatement ps = con.prepareStatement(
					"select card_id,column_id,title,modify_date from board_card where board_id=? order by position,card_id")) {
				ps.setLong(1, boardId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						board.getCards().add(new Board.Card(rs.getLong("card_id"), rs.getLong("column_id"), rs.getString("title"),
								iso(rs.getTimestamp("modify_date"))));
					}
				}
			}
			try (PreparedStatement ps = con.prepareStatement("select v.card_id,v.property_id,v.text_value,v.number_value"
					+ " from board_value v join board_card c on c.card_id=v.card_id where c.board_id=?")) {
				ps.setLong(1, boardId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						Board.Card card = board.card(rs.getLong("card_id"));
						BigDecimal number = rs.getBigDecimal("number_value");
						if (card != null) {
							card.putValue(rs.getLong("property_id"), rs.getString("text_value"), number == null ? null : plain(number));
						}
					}
				}
			}
			return board;
		}
	}

	/** [{id, title, modifyDate, cards}] of owner's boards. */
	public List<Map<String, Object>> boardsOf(String owner) throws SQLException {
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(
				"select b.board_id,b.title,b.modify_date,(select count(*) from board_card c where c.board_id=b.board_id) as cards"
						+ " from user_board b where b.owner_name=? order by b.title,b.board_id")) {
			ps.setString(1, owner);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> board = new LinkedHashMap<String, Object>();
					board.put("id", rs.getLong("board_id"));
					board.put("title", rs.getString("title"));
					board.put("modifyDate", iso(rs.getTimestamp("modify_date")));
					board.put("cards", rs.getInt("cards"));
					list.add(board);
				}
			}
		}
		return list;
	}

	/** [{id, title, owner, canEdit, date}] of the boards shared with user. */
	public List<Map<String, Object>> boardsSharedWith(String user) throws SQLException {
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(
				"select b.board_id,b.title,b.owner_name,g.can_edit,g.share_date from board_grant g"
						+ " join user_board b on b.board_id=g.board_id where g.shared_with=? order by b.owner_name,b.title")) {
			ps.setString(1, user);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> board = new LinkedHashMap<String, Object>();
					board.put("id", rs.getLong("board_id"));
					board.put("title", rs.getString("title"));
					board.put("owner", rs.getString("owner_name"));
					board.put("canEdit", rs.getBoolean("can_edit"));
					board.put("date", iso(rs.getTimestamp("share_date")));
					list.add(board);
				}
			}
		}
		return list;
	}

	/** A new board with the columns To do, Doing and Done; returns its id. */
	public long create(final String owner, final String title) throws SQLException {
		return inTransaction(con -> {
			Timestamp now = now();
			long id = insert(con, "insert into user_board(owner_name,title,create_date,modify_date) values(?,?,?,?)", owner, title, now, now);
			for (int i = 0; i < FIRST_COLUMNS.length; i++) {
				insert(con, "insert into board_column(board_id,name,position) values(?,?,?)", id, FIRST_COLUMNS[i], i);
			}
			return id;
		});
	}

	public void rename(long boardId, String title) throws SQLException {
		try (Connection con = ds.getConnection()) {
			update(con, "update user_board set title=?, modify_date=? where board_id=?", title, now(), boardId);
		}
	}

	/** The board and everything on it, and its sharing. */
	public void delete(final long boardId) throws SQLException {
		inTransaction(con -> {
			update(con, "delete from board_value where card_id in (select card_id from board_card where board_id=?)", boardId);
			update(con, "delete from board_card where board_id=?", boardId);
			update(con, "delete from board_property where board_id=?", boardId);
			update(con, "delete from board_column where board_id=?", boardId);
			update(con, "delete from board_grant where board_id=?", boardId);
			update(con, "delete from user_board where board_id=?", boardId);
			return null;
		});
	}

	// ------------------------------------------------------------------ columns

	public long addColumn(final long boardId, final String name) throws SQLException {
		return inTransaction(con -> {
			long id = insert(con, "insert into board_column(board_id,name,position) values(?,?,?)", boardId, name,
					nextPosition(con, "board_column", boardId));
			touch(con, boardId);
			return id;
		});
	}

	public void renameColumn(final long boardId, final long columnId, final String name) throws SQLException {
		inTransaction(con -> {
			update(con, "update board_column set name=? where column_id=? and board_id=?", name, columnId, boardId);
			touch(con, boardId);
			return null;
		});
	}

	/** Moves the column to position (0 = first). */
	public void moveColumn(final long boardId, final long columnId, final int position) throws SQLException {
		inTransaction(con -> {
			List<Long> order = ids(con, "select column_id from board_column where board_id=? and column_id<>? order by position,column_id",
					boardId, columnId);
			order.add(Math.max(0, Math.min(position, order.size())), columnId);
			for (int i = 0; i < order.size(); i++) {
				update(con, "update board_column set position=? where column_id=? and board_id=?", i, order.get(i), boardId);
			}
			touch(con, boardId);
			return null;
		});
	}

	/** Deletes an empty column (BoardController checks it is empty). */
	public void deleteColumn(final long boardId, final long columnId) throws SQLException {
		inTransaction(con -> {
			update(con, "delete from board_column where column_id=? and board_id=?"
					+ " and not exists (select 1 from board_card where column_id=? and board_id=?)", columnId, boardId, columnId, boardId);
			touch(con, boardId);
			return null;
		});
	}

	// ------------------------------------------------------------------ properties

	public long addProperty(final long boardId, final String name, final String kind) throws SQLException {
		return inTransaction(con -> {
			long id = insert(con, "insert into board_property(board_id,name,kind,position) values(?,?,?,?)", boardId, name, kind,
					nextPosition(con, "board_property", boardId));
			touch(con, boardId);
			return id;
		});
	}

	public void renameProperty(final long boardId, final long propertyId, final String name) throws SQLException {
		inTransaction(con -> {
			update(con, "update board_property set name=? where property_id=? and board_id=?", name, propertyId, boardId);
			touch(con, boardId);
			return null;
		});
	}

	/** The property and its value on every card. */
	public void deleteProperty(final long boardId, final long propertyId) throws SQLException {
		inTransaction(con -> {
			update(con, "delete from board_value where property_id in"
					+ " (select property_id from board_property where property_id=? and board_id=?)", propertyId, boardId);
			update(con, "delete from board_property where property_id=? and board_id=?", propertyId, boardId);
			touch(con, boardId);
			return null;
		});
	}

	// ------------------------------------------------------------------ cards

	/**
	 * values: property id -> a String (text, user, date), a BigDecimal (number) or null (clear),
	 * already checked against the board's properties.
	 */
	public long addCard(final long boardId, final long columnId, final String title, final Map<Long, Object> values)
			throws SQLException {
		return inTransaction(con -> {
			int position;
			try (PreparedStatement ps = con.prepareStatement(
					"select coalesce(max(position),-1)+1 from board_card where board_id=? and column_id=?")) {
				ps.setLong(1, boardId);
				ps.setLong(2, columnId);
				try (ResultSet rs = ps.executeQuery()) {
					rs.next();
					position = rs.getInt(1);
				}
			}
			long id = insert(con, "insert into board_card(board_id,column_id,title,position,modify_date) values(?,?,?,?,?)", boardId,
					columnId, title, position, now());
			setValues(con, id, values);
			touch(con, boardId);
			return id;
		});
	}

	/**
	 * Changes what is given (not null): the title, the column and/or the place in it
	 * (position 0 = top; a new column without a position puts it at the bottom), values.
	 */
	public void updateCard(final long boardId, final long cardId, final String title, final Long columnId, final Integer position,
			final Map<Long, Object> values) throws SQLException {
		inTransaction(con -> {
			if (title != null) {
				update(con, "update board_card set title=? where card_id=? and board_id=?", title, cardId, boardId);
			}
			if (columnId != null || position != null) {
				long column = columnId != null ? columnId : ids(con, "select column_id from board_card where card_id=? and board_id=?",
						cardId, boardId).get(0);
				List<Long> order = ids(con, "select card_id from board_card where board_id=? and column_id=? and card_id<>?"
						+ " order by position,card_id", boardId, column, cardId);
				int at = position == null ? order.size() : Math.max(0, Math.min(position, order.size()));
				order.add(at, cardId);
				for (int i = 0; i < order.size(); i++) {
					update(con, "update board_card set column_id=?, position=? where card_id=? and board_id=?", column, i, order.get(i),
							boardId);
				}
			}
			if (values != null) {
				setValues(con, cardId, values);
			}
			update(con, "update board_card set modify_date=? where card_id=? and board_id=?", now(), cardId, boardId);
			touch(con, boardId);
			return null;
		});
	}

	private static void setValues(Connection con, long cardId, Map<Long, Object> values) throws SQLException {
		if (values == null) {
			return;
		}
		for (Map.Entry<Long, Object> value : values.entrySet()) {
			update(con, "delete from board_value where card_id=? and property_id=?", cardId, value.getKey());
			Object v = value.getValue();
			if (v instanceof BigDecimal) {
				update(con, "insert into board_value(card_id,property_id,number_value) values(?,?,?)", cardId, value.getKey(), v);
			} else if (v != null) {
				update(con, "insert into board_value(card_id,property_id,text_value) values(?,?,?)", cardId, value.getKey(), v);
			}
		}
	}

	public void deleteCard(final long boardId, final long cardId) throws SQLException {
		inTransaction(con -> {
			update(con, "delete from board_value where card_id in (select card_id from board_card where card_id=? and board_id=?)",
					cardId, boardId);
			update(con, "delete from board_card where card_id=? and board_id=?", cardId, boardId);
			touch(con, boardId);
			return null;
		});
	}

	// ------------------------------------------------------------------ sharing

	/** [{user, canEdit, date}] */
	public List<Map<String, Object>> grants(long boardId) throws SQLException {
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(
				"select shared_with,can_edit,share_date from board_grant where board_id=? order by shared_with")) {
			ps.setLong(1, boardId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> grant = new LinkedHashMap<String, Object>();
					grant.put("user", rs.getString("shared_with"));
					grant.put("canEdit", rs.getBoolean("can_edit"));
					grant.put("date", iso(rs.getTimestamp("share_date")));
					list.add(grant);
				}
			}
		}
		return list;
	}

	/** Shares the board with user, or changes what they may do. */
	public void grant(final long boardId, final String user, final boolean canEdit) throws SQLException {
		inTransaction(con -> {
			if (update(con, "update board_grant set can_edit=? where board_id=? and shared_with=?", canEdit, boardId, user) == 0) {
				update(con, "insert into board_grant(board_id,shared_with,can_edit,share_date) values(?,?,?,?)", boardId, user, canEdit,
						now());
			}
			return null;
		});
	}

	public void revoke(long boardId, String user) throws SQLException {
		try (Connection con = ds.getConnection()) {
			update(con, "delete from board_grant where board_id=? and shared_with=?", boardId, user);
		}
	}
}
