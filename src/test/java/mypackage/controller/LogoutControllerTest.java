package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

public class LogoutControllerTest {

	@Test
	public void logoutInvalidatesSessionAndRedirectsToIndex() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/logout");
		MockHttpSession session = new MockHttpSession();
		request.setSession(session);
		MockHttpServletResponse response = new MockHttpServletResponse();

		new LogoutController().doGet(request, response);

		assertTrue(session.isInvalid());
		assertEquals("index", response.getRedirectedUrl());
	}
}
