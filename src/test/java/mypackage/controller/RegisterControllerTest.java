package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InOrder;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.ExtendedModelMap;

import com.google.gson.Gson;

/**
 * Posts JSON through Spring MVC (with the same Gson converter the app uses),
 * exactly as js/register.js does, and checks status, JSON body and SQL.
 */
public class RegisterControllerTest {

	private RegisterController controller;
	private JdbcMocks db;
	private MockMvc mvc;
	private PreparedStatement findUser;
	private PreparedStatement findEmail;
	private PreparedStatement insertUser;
	private PreparedStatement insertRole;
	private Map<String, String> form;

	@Before
	public void setUp() throws SQLException {
		controller = new RegisterController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		ReflectionTestUtils.setField(controller, "passwordEncoder", passwordEncoder);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();

		findUser = statementFor(RegisterController.FIND_USER);
		findEmail = statementFor(RegisterController.FIND_EMAIL);
		insertUser = statementFor(RegisterController.INSERT_USER);
		insertRole = statementFor(RegisterController.INSERT_ROLE);
		when(findUser.executeQuery()).thenReturn(emptyResultSet());
		when(findEmail.executeQuery()).thenReturn(emptyResultSet());

		form = new LinkedHashMap<String, String>();
		form.put("firstname", "Alice");
		form.put("lastname", "Smith");
		form.put("email", "alice@example.com");
		form.put("username", "alice");
		form.put("password1", "secret");
		form.put("password2", "secret");
	}

	private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder =
			new mypackage.config.SecurityConfig().passwordEncoder();

	/** The password is stored as a BCrypt hash of what was typed, never as plain text. */
	private void assertStoredPassword(String typed) throws SQLException {
		org.mockito.ArgumentCaptor<String> stored = org.mockito.ArgumentCaptor.forClass(String.class);
		verify(insertUser).setString(org.mockito.ArgumentMatchers.eq(2), stored.capture());
		assertTrue(stored.getValue(), stored.getValue().startsWith("{bcrypt}$2"));
		assertTrue(passwordEncoder.matches(typed, stored.getValue()));
	}

	private PreparedStatement statementFor(String sql) throws SQLException {
		PreparedStatement ps = mock(PreparedStatement.class);
		when(db.connection.prepareStatement(sql)).thenReturn(ps);
		return ps;
	}

	private MvcResult postJson(String json) throws Exception {
		return mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(json)).andReturn();
	}

	private MvcResult postForm() throws Exception {
		return postJson(new Gson().toJson(form));
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> json(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	private static List<?> errors(MvcResult result) throws Exception {
		return (List<?>) json(result).get("errors");
	}

	@Test
	public void getShowsRegistrationPage() {
		assertEquals("register", controller.getRegistrationPage(new ExtendedModelMap()));
	}

	@Test
	public void validRegistrationInsertsUserAndRoleInOneTransaction() throws Exception {
		MvcResult result = postForm();

		assertEquals(200, result.getResponse().getStatus());
		assertTrue(result.getResponse().getContentType().startsWith("application/json"));
		assertEquals(Boolean.TRUE, json(result).get("success"));
		assertEquals(Arrays.asList(), errors(result));

		verify(findUser).setString(1, "alice");
		verify(findEmail).setString(1, "alice@example.com");
		verify(insertUser).setString(1, "alice");
		assertStoredPassword("secret");
		verify(insertUser).setString(3, "alice@example.com");
		verify(insertUser).setString(4, "Alice");
		verify(insertUser).setString(5, "Smith");
		verify(insertUser).setTimestamp(org.mockito.ArgumentMatchers.eq(6), any(Timestamp.class));
		verify(insertRole).setString(1, "alice");

		InOrder order = inOrder(db.connection, insertUser, insertRole);
		order.verify(db.connection).setAutoCommit(false);
		order.verify(insertUser).executeUpdate();
		order.verify(insertRole).executeUpdate();
		order.verify(db.connection).commit();
		verify(db.connection).close();
	}

	@Test
	public void valuesAreSentAsParametersNotPastedIntoSql() throws Exception {
		form.put("username", "x\" or \"1\"=\"1");

		postForm();

		verify(findUser).setString(1, "x\" or \"1\"=\"1");
		verify(db.connection, never()).createStatement();
	}

	@Test
	public void namesEmailAndUsernameAreTrimmedButPasswordsAreNot() throws Exception {
		form.put("firstname", "  Alice ");
		form.put("username", " alice ");
		form.put("email", " alice@example.com ");
		form.put("password1", " secret ");
		form.put("password2", " secret ");

		postForm();

		verify(insertUser).setString(1, "alice");
		assertStoredPassword(" secret ");
		verify(insertUser).setString(3, "alice@example.com");
		verify(insertUser).setString(4, "Alice");
	}

	@Test
	public void missingFieldsAreAllReportedWithoutTouchingTheDatabase() throws Exception {
		MvcResult result = postJson("{}");

		assertEquals(400, result.getResponse().getStatus());
		assertEquals(Boolean.FALSE, json(result).get("success"));
		assertEquals(Arrays.asList("Please Type In Your First Name!", "Please Type In Your Last Name!",
				"Please Type In Your Email!", "Please Choose a Username!", "Please Set Your Password!"), errors(result));
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void blankFieldsCountAsMissing() throws Exception {
		form.put("firstname", "   ");

		MvcResult result = postForm();

		assertEquals(400, result.getResponse().getStatus());
		assertEquals(Arrays.asList("Please Type In Your First Name!"), errors(result));
	}

	@Test
	public void invalidEmailIsRejected() throws Exception {
		form.put("email", "not-an-email");

		MvcResult result = postForm();

		assertEquals(400, result.getResponse().getStatus());
		assertEquals(Arrays.asList("Please Type In a Valid Email!"), errors(result));
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void mismatchedPasswordsAreRejected() throws Exception {
		form.put("password2", "different");

		MvcResult result = postForm();

		assertEquals(400, result.getResponse().getStatus());
		assertEquals(Arrays.asList("Your Passwords Dont Match!"), errors(result));
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void existingUsernameIsAConflict() throws Exception {
		when(findUser.executeQuery()).thenReturn(resultSet(row("1", 1)));

		MvcResult result = postForm();

		assertEquals(409, result.getResponse().getStatus());
		assertEquals(Arrays.asList("Username (alice) Already Registered!"), errors(result));
		verify(insertUser, never()).executeUpdate();
		verify(db.connection).close();
	}

	@Test
	public void existingEmailIsAConflict() throws Exception {
		when(findEmail.executeQuery()).thenReturn(resultSet(row("1", 1)));

		MvcResult result = postForm();

		assertEquals(409, result.getResponse().getStatus());
		assertEquals(Arrays.asList("Email (alice@example.com) Already Registered!"), errors(result));
		verify(insertUser, never()).executeUpdate();
	}

	@Test
	public void failedRoleInsertRollsBackTheUser() throws Exception {
		when(insertRole.executeUpdate()).thenThrow(new SQLException("down"));

		MvcResult result = postForm();

		assertEquals(500, result.getResponse().getStatus());
		assertEquals(Arrays.asList("Registration Failed, Please Try Later!"), errors(result));
		verify(db.connection).rollback();
		verify(db.connection, never()).commit();
		verify(db.connection).close();
	}

	@Test
	public void databaseUnavailableIsReported() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		MvcResult result = postForm();

		assertEquals(500, result.getResponse().getStatus());
		assertEquals(Arrays.asList("Registration Failed, Please Try Later!"), errors(result));
	}

	@Test
	public void doesNotUseTheSession() throws Exception {
		MvcResult result = postForm();

		assertNull("passwords are no longer kept in the session", result.getRequest().getSession(false));
	}

	@Test
	public void malformedJsonIsABadRequest() throws Exception {
		MvcResult result = postJson("{not json");

		assertEquals(400, result.getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void oldStyleFormPostIsNoLongerAccepted() throws Exception {
		MvcResult result = mvc.perform(post("/register").contentType(MediaType.APPLICATION_FORM_URLENCODED)
				.param("username", "alice")).andReturn();

		assertEquals(415, result.getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void jsonFieldNamesMatchWhatThePageSends() throws Exception {
		mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"firstname\":\"A\",\"lastname\":\"B\",\"email\":\"a@b.co\",\"username\":\"ab\","
						+ "\"password1\":\"p\",\"password2\":\"p\"}"))
				.andExpect(status().isOk());

		verify(insertUser).setString(1, "ab");
		verify(db.statement, never()).executeUpdate(anyString());
	}
}
