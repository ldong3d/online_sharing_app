package mypackage.controller;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;
import javax.sql.rowset.serial.SerialBlob;

/**
 * Small helpers for mocking the raw JDBC calls the controllers make.
 * A DataSource returns one Connection, which hands out one Statement
 * (for every createStatement overload) and one PreparedStatement.
 */
final class JdbcMocks {

	final DataSource dataSource = mock(DataSource.class);
	final Connection connection = mock(Connection.class);
	final Statement statement = mock(Statement.class);
	final PreparedStatement preparedStatement = mock(PreparedStatement.class);

	JdbcMocks() {
		try {
			when(dataSource.getConnection()).thenReturn(connection);
			when(connection.createStatement()).thenReturn(statement);
			when(connection.createStatement(anyInt(), anyInt())).thenReturn(statement);
			when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
		} catch (SQLException e) {
			throw new AssertionError(e);
		}
	}

	/** One row as column name to value. */
	static Map<String, Object> row(Object... namesAndValues) {
		Map<String, Object> row = new LinkedHashMap<String, Object>();
		for (int i = 0; i < namesAndValues.length; i += 2) {
			row.put((String) namesAndValues[i], namesAndValues[i + 1]);
		}
		return row;
	}

	/** A forward-only ResultSet over the given rows. byte[] values are served as Blobs. */
	@SafeVarargs
	static ResultSet resultSet(Map<String, Object>... rows) {
		return new FakeResultSet(Arrays.asList(rows)).proxy();
	}

	static ResultSet emptyResultSet() {
		return resultSet();
	}

	/** Implements the handful of ResultSet methods the code uses, via a dynamic proxy. */
	private static final class FakeResultSet implements java.lang.reflect.InvocationHandler {
		private final List<Map<String, Object>> rows;
		private int index = -1;

		FakeResultSet(List<Map<String, Object>> rows) {
			this.rows = rows;
		}

		ResultSet proxy() {
			return (ResultSet) java.lang.reflect.Proxy.newProxyInstance(ResultSet.class.getClassLoader(),
					new Class<?>[] { ResultSet.class }, this);
		}

		@Override
		public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) throws Throwable {
			String name = method.getName();
			if (name.equals("next")) {
				index++;
				return index < rows.size();
			}
			if (name.equals("absolute")) {
				index = (Integer) args[0] - 1;
				return index >= 0 && index < rows.size();
			}
			if (name.equals("close")) {
				return null;
			}
			if (name.equals("getString")) {
				Object v = current().get(args[0]);
				return v == null ? null : v.toString();
			}
			if (name.equals("getLong")) {
				Object v = current().get(args[0]);
				return v == null ? 0L : Long.parseLong(v.toString());
			}
			if (name.equals("getTimestamp")) {
				return (java.sql.Timestamp) current().get(args[0]);
			}
			if (name.equals("getBlob")) {
				Object v = current().get(args[0]);
				return v == null ? null : new SerialBlob((byte[]) v);
			}
			if (name.equals("hashCode")) {
				return System.identityHashCode(proxy);
			}
			if (name.equals("equals")) {
				return proxy == args[0];
			}
			if (name.equals("toString")) {
				return "FakeResultSet" + rows;
			}
			throw new UnsupportedOperationException("FakeResultSet." + name);
		}

		private Map<String, Object> current() throws SQLException {
			if (index < 0 || index >= rows.size()) {
				throw new SQLException("no current row");
			}
			return rows.get(index);
		}
	}
}
