package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.springframework.ui.ExtendedModelMap;

public class ViewThumbnailControllerTest {

	private final ViewThumbnailController controller = new ViewThumbnailController();

	@Test
	public void getViewThumbnailPageReturnsTheviewthumbnailView() {
		assertEquals("viewthumbnail", controller.getViewThumbnailPage(new ExtendedModelMap()));
	}
}
