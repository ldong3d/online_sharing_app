package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.springframework.ui.ExtendedModelMap;

public class RemoveControllerTest {

	private final RemoveController controller = new RemoveController();

	@Test
	public void getRemovePageReturnsTheremoveView() {
		assertEquals("remove", controller.getRemovePage(new ExtendedModelMap()));
	}
}
