package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.springframework.ui.ExtendedModelMap;

public class ViewPictureControllerTest {

	private final ViewPictureController controller = new ViewPictureController();

	@Test
	public void getViewPicturePageReturnsTheviewpictureView() {
		assertEquals("viewpicture", controller.getViewPicturePage(new ExtendedModelMap()));
	}
}
