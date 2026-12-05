package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.springframework.ui.ExtendedModelMap;

public class RenameControllerTest {

	private final RenameController controller = new RenameController();

	@Test
	public void getRenamePageReturnsTherenameView() {
		assertEquals("rename", controller.getRenamePage(new ExtendedModelMap()));
	}
}
