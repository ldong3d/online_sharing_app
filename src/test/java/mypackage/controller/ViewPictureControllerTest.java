package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;

public class ViewPictureControllerTest {

	private final ViewPictureController controller = new ViewPictureController();

	@Test
	public void pageIsThePictureView() {
		assertEquals("viewpicture", controller.getViewPicturePage(new MockHttpServletRequest()));
	}

	@Test
	public void pageRemembersLanguage() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("lang", "ch");

		controller.getViewPicturePage(request);

		assertEquals("ch", request.getSession().getAttribute("lang"));
	}
}
