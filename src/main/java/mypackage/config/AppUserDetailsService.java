package mypackage.config;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads users from the authority database's users and user_roles tables (the
 * tables Tomcat's login used). Spring Security calls updatePassword after a
 * successful login when the stored password is still plain text, so old
 * passwords are replaced by BCrypt hashes one login at a time.
 */
@Service
public class AppUserDetailsService implements UserDetailsService, UserDetailsPasswordService {

	static final String FIND_USER = "select user_name,user_pass from users where user_name=?";
	static final String FIND_ROLES = "select role_name from user_roles where user_name=?";
	static final String UPDATE_PASSWORD = "update users set user_pass=? where user_name=?";

	private final DataSource authDataSource;

	public AppUserDetailsService(@Qualifier("authDataSource") DataSource authDataSource) {
		this.authDataSource = authDataSource;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		try (Connection con = authDataSource.getConnection()) {
			String password;
			try (PreparedStatement ps = con.prepareStatement(FIND_USER)) {
				ps.setString(1, username);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						throw new UsernameNotFoundException("No such user");
					}
					password = rs.getString("user_pass");
				}
			}
			List<GrantedAuthority> roles = new ArrayList<GrantedAuthority>();
			try (PreparedStatement ps = con.prepareStatement(FIND_ROLES)) {
				ps.setString(1, username);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						roles.add(new SimpleGrantedAuthority(rs.getString("role_name")));
					}
				}
			}
			return User.withUsername(username).password(password).authorities(roles).build();
		} catch (SQLException e) {
			throw new DataAccessResourceFailureException("Could not read the users table", e);
		}
	}

	@Override
	public UserDetails updatePassword(UserDetails user, String newPassword) {
		try (Connection con = authDataSource.getConnection(); PreparedStatement ps = con.prepareStatement(UPDATE_PASSWORD)) {
			ps.setString(1, newPassword);
			ps.setString(2, user.getUsername());
			ps.executeUpdate();
		} catch (SQLException e) {
			// keep the old password; the upgrade is tried again at the next login
			return user;
		}
		return User.withUserDetails(user).password(newPassword).build();
	}
}
