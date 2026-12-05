package mypackage.controller;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import mypackage.config.SecurityConfig;
import mypackage.model.RegistrationForm;
import mypackage.model.RegistrationResult;

/**
 * Registration page (AngularJS, see js/register.js) and its JSON endpoint.
 * The page validates in the browser; everything is checked again here.
 */
@Controller
public class RegisterController {

	static final String FIND_USER = "select 1 from users where user_name=?";
	static final String FIND_EMAIL = "select 1 from users where email=?";
	static final String INSERT_USER = "insert into users(user_name,user_pass,email,firstname,lastname,login_time)"
			+ " values(?,?,?,?,?,?)";
	static final String INSERT_ROLE = "insert into user_roles(user_name,role_name) values(?,'" + SecurityConfig.USER_ROLE + "')";

	/** Same rule as AngularJS's type="email" check, so browser and server agree. */
	private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

	@Autowired
	@Qualifier("authDataSource") // the users table lives in the authority database, where login reads it
	private DataSource ds;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@RequestMapping(value = "/register", method = RequestMethod.GET)
	public String getRegistrationPage(Model model) {
		return "register";
	}

	@RequestMapping(value = "/register", method = RequestMethod.POST,
			consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<RegistrationResult> register(@RequestBody RegistrationForm form) {
		String firstName = trim(form.getFirstname());
		String lastName = trim(form.getLastname());
		String email = trim(form.getEmail());
		String user = trim(form.getUsername());
		String pass1 = form.getPassword1();
		String pass2 = form.getPassword2();

		List<String> errors = new ArrayList<String>();
		if (firstName.isEmpty()) {
			errors.add("Please Type In Your First Name!");
		}
		if (lastName.isEmpty()) {
			errors.add("Please Type In Your Last Name!");
		}
		if (email.isEmpty()) {
			errors.add("Please Type In Your Email!");
		} else if (!EMAIL.matcher(email).matches()) {
			errors.add("Please Type In a Valid Email!");
		}
		if (user.isEmpty()) {
			errors.add("Please Choose a Username!");
		}
		if (pass1 == null || pass1.isEmpty()) {
			errors.add("Please Set Your Password!");
		} else if (!pass1.equals(pass2)) {
			errors.add("Your Passwords Dont Match!");
		}
		if (!errors.isEmpty()) {
			return respond(HttpStatus.BAD_REQUEST, RegistrationResult.failed(errors));
		}

		try (Connection con = ds.getConnection()) {
			if (exists(con, FIND_USER, user)) {
				return respond(HttpStatus.CONFLICT, RegistrationResult.failed("Username (" + user + ") Already Registered!"));
			}
			if (exists(con, FIND_EMAIL, email)) {
				return respond(HttpStatus.CONFLICT, RegistrationResult.failed("Email (" + email + ") Already Registered!"));
			}
			insertUser(con, user, passwordEncoder.encode(pass1), email, firstName, lastName);
			return respond(HttpStatus.OK, RegistrationResult.succeeded());
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR,
					RegistrationResult.failed("Registration Failed, Please Try Later!"));
		}
	}

	private static String trim(String value) {
		return value == null ? "" : value.trim();
	}

	private static ResponseEntity<RegistrationResult> respond(HttpStatus status, RegistrationResult result) {
		return new ResponseEntity<RegistrationResult>(result, status);
	}

	private static boolean exists(Connection con, String sql, String value) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, value);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	/** Inserts the user and its role together, so a failure never leaves a user without a role. */
	private static void insertUser(Connection con, String user, String password, String email, String firstName,
			String lastName) throws SQLException {
		con.setAutoCommit(false);
		try {
			try (PreparedStatement ps = con.prepareStatement(INSERT_USER)) {
				ps.setString(1, user);
				ps.setString(2, password);
				ps.setString(3, email);
				ps.setString(4, firstName);
				ps.setString(5, lastName);
				ps.setTimestamp(6, new Timestamp(System.currentTimeMillis()));
				ps.executeUpdate();
			}
			try (PreparedStatement ps = con.prepareStatement(INSERT_ROLE)) {
				ps.setString(1, user);
				ps.executeUpdate();
			}
			con.commit();
		} catch (SQLException e) {
			con.rollback();
			throw e;
		} finally {
			con.setAutoCommit(true);
		}
	}
}
