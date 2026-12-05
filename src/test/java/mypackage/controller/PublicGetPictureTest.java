package mypackage.controller;

import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static mypackage.controller.PictureControllerTest.decode;
import static mypackage.controller.PictureControllerTest.isBlue;
import static mypackage.controller.PictureControllerTest.isRed;
import static mypackage.controller.PictureControllerTest.jpeg;
import static mypackage.controller.PictureControllerTest.leftRedRightBlue;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class PublicGetPictureTest {

	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;

	@Before
	public void setUp() {
		db = new JdbcMocks();
		ReflectionTestUtils.setField(PublicGetPicture.class, "ds", db.dataSource);
		request = new MockHttpServletRequest("GET", "/publicgetpicture.do");
		request.getSession().setAttribute("user", "alice");
		request.addParameter("p1", "home/shared");
		request.addParameter("pic", "cat.jpg");
		response = new MockHttpServletResponse();
	}

	@After
	public void tearDown() {
		ReflectionTestUtils.setField(PublicGetPicture.class, "ds", null);
	}

	@Test
	public void servesCachedPictureForTheSessionUser() throws Exception {
		request.addParameter("size", "small");
		byte[] cached = jpeg(150, 100);
		when(db.statement.executeQuery(anyString())).thenReturn(resultSet(row("file_small", cached)));

		new PublicGetPicture().doGet(request, response);

		assertArrayEquals(cached, response.getContentAsByteArray());
		verify(db.statement).executeQuery("select file_small from user_file where user_name=\"alice\""
				+ " and folder_path=\"home/shared\"and file_name=\"cat.jpg\"");
	}

	@Ignore("Known bug: PublicGetPicture resizes with JAI, whose JPEG encoder needs com.sun.image.codec.jpeg,"
			+ " which was removed in Java 7. Remove @Ignore once it uses ImageIO like PictureController.")
	@Test
	public void resizesWideOriginalTo150WideThumbnailAndCachesIt() throws Exception {
		request.addParameter("size", "small");
		when(db.statement.executeQuery(anyString()))
				.thenReturn(resultSet(row("file_small", null)))
				.thenReturn(resultSet(row("file", leftRedRightBlue(600, 400))));

		new PublicGetPicture().doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(150, served.getWidth());
		assertEquals(100, served.getHeight());
		assertTrue(isRed(served, 20, 50));
		assertTrue(isBlue(served, 130, 50));
		verify(db.connection).prepareStatement("UPDATE user_file SET file_small = ? WHERE user_name=\"alice\""
				+ " and folder_path=\"home/shared\"and file_name=\"cat.jpg\"");
		verify(db.preparedStatement).execute();
	}

	@Ignore("Known bug: PublicGetPicture resizes with JAI, whose JPEG encoder needs com.sun.image.codec.jpeg,"
			+ " which was removed in Java 7. Remove @Ignore once it uses ImageIO like PictureController.")
	@Test
	public void resizesTallOriginalTo112HighThumbnail() throws Exception {
		request.addParameter("size", "small");
		when(db.statement.executeQuery(anyString()))
				.thenReturn(resultSet(row("file_small", null)))
				.thenReturn(resultSet(row("file", leftRedRightBlue(224, 448))));

		new PublicGetPicture().doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(112, served.getHeight());
		assertEquals(56, served.getWidth());
		assertTrue(isRed(served, 10, 56));
		assertTrue(isBlue(served, 46, 56));
	}

	@Test
	public void missingPictureNameDoesNothing() throws Exception {
		request.removeParameter("pic");

		new PublicGetPicture().doGet(request, response);

		verifyNoInteractions(db.dataSource);
	}
}
