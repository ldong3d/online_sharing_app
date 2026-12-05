package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;

public class LanguageTest {

	@Test
	public void defaultsToEnglishWithoutTouchingTheSession() {
		MockHttpServletRequest request = new MockHttpServletRequest();

		assertEquals("en", Language.remember(request));
		assertNull(request.getSession().getAttribute("lang"));
	}

	@Test
	public void parameterIsUsedAndSaved() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("lang", "ch");

		assertEquals("ch", Language.remember(request));
		assertEquals("ch", request.getSession().getAttribute("lang"));
	}

	@Test
	public void savedLanguageIsUsedWhenThereIsNoParameter() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.getSession().setAttribute("lang", "ch");

		assertEquals("ch", Language.remember(request));
	}

	@Test
	public void parameterOverridesSavedLanguage() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.getSession().setAttribute("lang", "ch");
		request.addParameter("lang", "en");

		assertEquals("en", Language.remember(request));
		assertEquals("en", request.getSession().getAttribute("lang"));
	}

	@Test
	public void unknownValuesAreIgnored() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.getSession().setAttribute("lang", "fr");
		request.addParameter("lang", "<script>");

		assertEquals("en", Language.remember(request));
		assertEquals("fr", request.getSession().getAttribute("lang"));
	}
}
