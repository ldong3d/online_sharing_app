package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LoginControllerTest {

	@Test
	public void loginShowsTheLoginPage() {
		assertEquals("login", new loginController().login());
	}
}
