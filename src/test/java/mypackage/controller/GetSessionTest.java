package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

public class GetSessionTest {

	@Test
	public void writesTheCurrentSessionId() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setSession(new MockHttpSession(null, "abc123"));
		MockHttpServletResponse response = new MockHttpServletResponse();

		new GetSession().doGet(request, response);

		assertEquals("abc123", response.getContentAsString());
	}

	@Test
	public void writesNothingAndDoesNotCreateASessionWhenThereIsNone() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();

		new GetSession().doGet(request, response);

		assertEquals("", response.getContentAsString());
		assertNull(request.getSession(false));
	}
}
