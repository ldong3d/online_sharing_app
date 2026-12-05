package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.springframework.ui.ExtendedModelMap;

public class IndexControllerTest {

	private final IndexController controller = new IndexController();

	@Test
	public void getIndexPageReturnsTheindexView() {
		assertEquals("index", controller.getIndexPage(new ExtendedModelMap()));
	}
}
