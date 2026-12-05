package mypackage.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.springframework.ui.ExtendedModelMap;

public class BlogControllerTest {

	private final BlogController controller = new BlogController();

	@Test
	public void getBlogPageReturnsTheblogView() {
		assertEquals("blog", controller.getBlogPage(new ExtendedModelMap()));
	}

	@Test
	public void getBlogPostPageReturnsTheblogpostView() {
		assertEquals("blogpost", controller.getBlogPostPage(new ExtendedModelMap()));
	}
}
