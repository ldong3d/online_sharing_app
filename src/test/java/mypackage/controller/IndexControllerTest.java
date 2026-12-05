package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;

public class IndexControllerTest {

	@Test
	public void pageIsTheIndexViewAndRemembersLanguage() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("lang", "ch");

		assertEquals("index", new IndexController().getIndexPage(request));
		assertEquals("ch", request.getSession().getAttribute("lang"));
	}
}
