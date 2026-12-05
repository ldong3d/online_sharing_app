package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;

public class RegisterControllerTest {

	private RegisterController controller;
	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;

	@Before
	public void setUp() throws SQLException {
		controller = new RegisterController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		when(db.statement.executeQuery(anyString())).thenReturn(emptyResultSet());

		request = new MockHttpServletRequest("POST", "/register");
		request.addParameter("firstname", "Alice");
		request.addParameter("lastname", "Smith");
		request.addParameter("email", "alice@example.com");
		request.addParameter("username", "alice");
		request.addParameter("password1", "secret");
		request.addParameter("password2", "secret");
		response = new MockHttpServletResponse();
	}

	@Test
	public void getShowsRegistrationPage() {
		assertEquals("register", controller.getRegistrationPage(new ExtendedModelMap()));
	}

	@Test
	public void validRegistrationInsertsUserAndRole() throws Exception {
		controller.doPost(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement, org.mockito.Mockito.times(2)).executeUpdate(sql.capture());
		List<String> updates = sql.getAllValues();
		assertTrue(updates.get(0).startsWith("insert into users(user_name,user_pass,email,firstname,lastname,login_time)"));
		assertTrue(updates.get(0).contains("values(\"alice\",\"secret\",\"alice@example.com\",\"Alice\",\"Smith\""));
		assertEquals("insert into user_roles(user_name,role_name) values(\"alice\",\"tomcat\");", updates.get(1));
		verify(db.connection).close();

		assertEquals("none", request.getSession().getAttribute("errormessage"));
		assertEquals("register", response.getRedirectedUrl());
	}

	@Test
	public void formValuesAreKeptInSessionForRedisplay() throws Exception {
		controller.doPost(request, response);

		assertEquals("Alice", request.getSession().getAttribute("firstname"));
		assertEquals("Smith", request.getSession().getAttribute("lastname"));
		assertEquals("alice@example.com", request.getSession().getAttribute("email"));
		assertEquals("alice", request.getSession().getAttribute("username"));
	}

	@Test
	public void missingFieldsAreReportedWithoutTouchingTheDatabase() throws Exception {
		MockHttpServletRequest empty = new MockHttpServletRequest("POST", "/register");
		empty.addParameter("password1", "");
		empty.addParameter("password2", "");

		controller.doPost(empty, response);

		assertEquals("Please Type In Your First Name!Please Type In Your Last Name!Please Type In Your Email!"
				+ "Please Choose a Username!Please Set Your Password!", empty.getSession().getAttribute("errormessage"));
		assertEquals("register", response.getRedirectedUrl());
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void mismatchedPasswordsAreRejected() throws Exception {
		request.setParameter("password2", "different");

		controller.doPost(request, response);

		assertEquals("Your Passwords Dont Match!", request.getSession().getAttribute("errormessage"));
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void existingUsernameIsRejected() throws Exception {
		when(db.statement.executeQuery(contains("where user_name=\"alice\"")))
				.thenReturn(resultSet(row("user_name", "alice")));

		controller.doPost(request, response);

		assertEquals("Username (alice) Already Registered!", request.getSession().getAttribute("errormessage"));
		verify(db.statement, never()).executeUpdate(anyString());
	}

	@Test
	public void existingEmailIsRejected() throws Exception {
		when(db.statement.executeQuery(contains("where email=\"alice@example.com\"")))
				.thenReturn(resultSet(row("email", "alice@example.com")));

		controller.doPost(request, response);

		assertEquals("Email (alice@example.com) Already Registered!", request.getSession().getAttribute("errormessage"));
		verify(db.statement, never()).executeUpdate(anyString());
	}

	@Test
	public void databaseFailureShowsGenericMessage() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		controller.doPost(request, response);

		assertEquals("Registration Failed, Please Try Later!", request.getSession().getAttribute("errormessage"));
		assertEquals("register", response.getRedirectedUrl());
	}
}
