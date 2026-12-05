package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class RegisterTest {

	private Register register;
	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;

	@Before
	public void setUp() throws SQLException {
		register = new Register();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(register, "ds", db.dataSource);
		when(db.statement.executeQuery(anyString())).thenReturn(emptyResultSet());

		request = new MockHttpServletRequest("POST", "/register.do");
		request.addParameter("firstname", "Alice");
		request.addParameter("lastname", "Smith");
		request.addParameter("email", "alice@example.com");
		request.addParameter("username", "alice");
		request.addParameter("password1", "secret");
		request.addParameter("password2", "secret");
		request.addParameter("phone", "555-0100");
		request.addParameter("phonetype", "mobile");
		request.addParameter("address", "1 Main St");
		request.addParameter("city", "Raleigh");
		request.addParameter("state", "Select or type in a state...");
		request.addParameter("country", "Select or type in a country...");
		request.addParameter("zip", "27601");
		response = new MockHttpServletResponse();
	}

	@Test
	public void validRegistrationInsertsUserWithContactDetailsAndWritesSucceed() throws Exception {
		register.doPost(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement, times(2)).executeUpdate(sql.capture());
		String insertUser = sql.getAllValues().get(0);
		assertTrue(insertUser.contains("\"555-0100\",\"mobile\",\"1 Main St\",\"Raleigh\""));
		assertTrue("placeholder state/country are stored as blank",
				insertUser.endsWith("\"Raleigh\",\"\",\"\",\"27601\");"));
		assertEquals("insert into user_roles(user_name,role_name) values(\"alice\",\"tomcat\");",
				sql.getAllValues().get(1));
		assertEquals("succeed", response.getContentAsString());
		assertEquals("text/html;charset=UTF-8", response.getContentType().replace(" ", ""));
	}

	@Test
	public void existingUsernameIsReported() throws Exception {
		when(db.statement.executeQuery(contains("user_name=\"alice\""))).thenReturn(resultSet(row("user_name", "alice")));

		register.doPost(request, response);

		assertEquals("Username (alice) Already Registered!", response.getContentAsString());
		verify(db.statement, never()).executeUpdate(anyString());
	}

	@Test
	public void existingEmailIsReported() throws Exception {
		when(db.statement.executeQuery(contains("email=\"alice@example.com\"")))
				.thenReturn(resultSet(row("email", "alice@example.com")));

		register.doPost(request, response);

		assertEquals("Email (alice@example.com) Already Registered!", response.getContentAsString());
	}

	@Test
	public void databaseFailureIsReported() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		register.doPost(request, response);

		assertEquals("Registration Failed, Please Try Later!", response.getContentAsString());
	}
}
