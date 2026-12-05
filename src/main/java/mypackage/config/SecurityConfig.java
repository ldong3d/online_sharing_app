package mypackage.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Login and access rules (replaces the security constraints and FORM login in
 * web.xml). Everything needs a logged-in user with the "tomcat" role except the
 * login and registration pages, the static styles/scripts/images, the weather,
 * and the public share pages under /public/.
 */
@Configuration
public class SecurityConfig {

	/** The role every registered user gets (the name comes from the old Tomcat setup). */
	public static final String USER_ROLE = "tomcat";

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.authorizeHttpRequests(auth -> auth
				// the page controllers forward to static/views/*.html, and live blog streams finish
				// with an async dispatch; in both cases the request was already checked
				.dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR, DispatcherType.ASYNC).permitAll()
				.requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
				.requestMatchers("/login", "/register", "/weather/**", "/public/**").permitAll()
				.anyRequest().hasAuthority(USER_ROLE))
			// the same form fields Tomcat's login used, so login.html keeps working
			.formLogin(form -> form
				.loginPage("/login")
				.loginProcessingUrl("/j_security_check")
				.usernameParameter("j_username")
				.passwordParameter("j_password")
				.defaultSuccessUrl("/index")
				.failureUrl("/login?error")
				.permitAll())
			.logout(logout -> logout.logoutSuccessUrl("/login?logout"))
			// CSRF token in the XSRF-TOKEN cookie: AngularJS's $http sends it back in the X-XSRF-TOKEN
			// header, and login.js copies it into the login form's _csrf field. The token is not
			// masked per request (BREACH protection) because no page ever embeds it in HTML.
			.csrf(csrf -> csrf
				.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
				.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
			.addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class);
		return http.build();
	}

	/** Makes sure every response carries the XSRF-TOKEN cookie (the pages are static and never read the token). */
	static final class CsrfCookieFilter extends OncePerRequestFilter {
		@Override
		protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
				throws ServletException, IOException {
			CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
			if (token != null) {
				token.getToken(); // loading the token saves the cookie
			}
			chain.doFilter(request, response);
		}
	}

	/**
	 * New passwords are stored as "{bcrypt}...". Passwords stored before Spring
	 * Security (plain text, no "{id}" prefix) still match, and are re-hashed the next
	 * time that user logs in (see AppUserDetailsService.updatePassword).
	 */
	@Bean
	public PasswordEncoder passwordEncoder() {
		DelegatingPasswordEncoder encoder = (DelegatingPasswordEncoder) PasswordEncoderFactories.createDelegatingPasswordEncoder();
		encoder.setDefaultPasswordEncoderForMatches(new LegacyPlainTextPasswordEncoder());
		return encoder;
	}

	/** Matches the plain-text passwords stored by the old registration page. Never used to store new ones. */
	static final class LegacyPlainTextPasswordEncoder implements PasswordEncoder {

		@Override
		public String encode(CharSequence rawPassword) {
			throw new UnsupportedOperationException("New passwords are always hashed");
		}

		@Override
		public boolean matches(CharSequence rawPassword, String storedPassword) {
			if (rawPassword == null || storedPassword == null) {
				return false;
			}
			return MessageDigest.isEqual(rawPassword.toString().getBytes(StandardCharsets.UTF_8),
					storedPassword.getBytes(StandardCharsets.UTF_8));
		}
	}
}
