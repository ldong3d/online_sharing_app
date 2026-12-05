package mypackage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import javax.sql.DataSource;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * The CSRF cookie exactly as browsers get it. Kept apart from AppIntegrationTest because
 * Spring Security's csrf() test helper, once used, replaces the cookie token store in the
 * shared test application; the extra property gives this class an application of its own.
 * None of these tests may use csrf().
 */
@SpringBootTest(properties = { "app.weather.url=http://127.0.0.1:9/no-weather-in-tests", "test.isolated=csrf-cookie" })
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class CsrfCookieIntegrationTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDb;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private final String me = "it-" + UUID.randomUUID().toString().substring(0, 8);

	private RequestPostProcessor loggedIn() {
		return user(me).authorities(() -> "tomcat");
	}

	private String storedPassword(String user) throws Exception {
		try (Connection con = authDb.getConnection();
				PreparedStatement ps = con.prepareStatement("select user_pass from users where user_name=?")) {
			ps.setString(1, user);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getString(1) : null;
			}
		}
	}

	@Test
	void everyResponseSetsTheCsrfCookieThePagesNeed() throws Exception {
		Cookie cookie = mvc.perform(get("/login")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		assertThat(cookie).isNotNull();
		assertThat(cookie.isHttpOnly()).as("AngularJS must be able to read it").isFalse();
	}

	@Test
	void theCookieTokenWorksAsTheAngularHeader() throws Exception {
		Cookie cookie = mvc.perform(get("/login")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		MvcResult result = mvc.perform(post("/files/folder").with(loggedIn()).cookie(cookie)
				.header("X-XSRF-TOKEN", cookie.getValue()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"folderPath\":\"home\",\"name\":\"viaHeader\"}")).andReturn();
		assertThat(result.getResponse().getStatus()).isEqualTo(201);
	}

	// ------------------------------------------------------------------ login and registration

	@Test
	void oldPlainTextPasswordStillLogsInAndIsThenHashed() throws Exception {
		try (Connection con = authDb.getConnection()) {
			con.createStatement().executeUpdate("insert into users(user_name,user_pass,email,firstname,lastname)"
					+ " values('" + me + "','old-secret','x@example.com','Old','User')");
			con.createStatement().executeUpdate("insert into user_roles(user_name,role_name) values('" + me + "','tomcat')");
		}
		Cookie cookie = mvc.perform(get("/login")).andReturn().getResponse().getCookie("XSRF-TOKEN");

		MvcResult result = mvc.perform(post("/j_security_check").cookie(cookie).param("j_username", me)
				.param("j_password", "old-secret").param("_csrf", cookie.getValue())).andReturn();

		assertThat(result.getResponse().getRedirectedUrl()).endsWith("/index");
		assertThat(storedPassword(me)).startsWith("{bcrypt}");
		assertThat(passwordEncoder.matches("old-secret", storedPassword(me))).isTrue();
	}
}
