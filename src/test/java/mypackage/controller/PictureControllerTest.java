package mypackage.controller;

import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;

import javax.imageio.ImageIO;

import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class PictureControllerTest {

	private PictureController controller;
	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;

	@Before
	public void setUp() {
		controller = new PictureController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		request = new MockHttpServletRequest("GET", "/getpicture.do");
		request.setRemoteUser("alice");
		request.addParameter("folderpath", "home/pics");
		request.addParameter("pic", "cat.jpg");
		response = new MockHttpServletResponse();
	}

	static byte[] jpeg(int width, int height) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "jpg", out);
		return out.toByteArray();
	}

	static BufferedImage decode(byte[] bytes) throws IOException {
		return ImageIO.read(new ByteArrayInputStream(bytes));
	}

	/** Left half red, right half blue: survives a resize only if it is really drawn. */
	static byte[] leftRedRightBlue(int width, int height) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.setColor(Color.BLUE);
		g.fillRect(0, 0, width, height);
		g.setColor(Color.RED);
		g.fillRect(0, 0, width / 2, height);
		g.dispose();
		return encode(image);
	}

	/** Top-left quarter red, the rest blue: shows which way a picture was turned. */
	static byte[] redTopLeftCorner(int width, int height) throws IOException {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.setColor(Color.BLUE);
		g.fillRect(0, 0, width, height);
		g.setColor(Color.RED);
		g.fillRect(0, 0, width / 2, height / 2);
		g.dispose();
		return encode(image);
	}

	private static byte[] encode(BufferedImage image) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "jpg", out);
		return out.toByteArray();
	}

	/** JPEG is lossy, so compare by the dominant channel rather than exact values. */
	static boolean isRed(BufferedImage image, int x, int y) {
		Color c = new Color(image.getRGB(x, y));
		return c.getRed() > 200 && c.getBlue() < 60;
	}

	static boolean isBlue(BufferedImage image, int x, int y) {
		Color c = new Color(image.getRGB(x, y));
		return c.getBlue() > 200 && c.getRed() < 60;
	}

	@Test
	public void servesCachedResizedPictureAsIs() throws Exception {
		request.addParameter("size", "small");
		byte[] cached = jpeg(150, 100);
		when(db.statement.executeQuery(anyString())).thenReturn(resultSet(row("file_small", cached)));

		controller.doGet(request, response);

		assertArrayEquals(cached, response.getContentAsByteArray());
		assertEquals("image/jpeg", response.getContentType().split(";")[0]);
		verify(db.statement).executeQuery("select file_small from user_file where user_name=\"alice\""
				+ " and folder_path=\"home/pics\"and file_name=\"cat.jpg\"");
		verify(db.connection, never()).prepareStatement(anyString());
	}

	@Test
	public void resizesOriginalToThumbnailWidthAndCachesIt() throws Exception {
		request.addParameter("size", "small");
		when(db.statement.executeQuery(anyString()))
				.thenReturn(resultSet(row("file_small", null)))
				.thenReturn(resultSet(row("file", leftRedRightBlue(600, 400))));

		controller.doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(150, served.getWidth());
		assertEquals(100, served.getHeight());
		assertTrue("picture content was drawn, left side", isRed(served, 20, 50));
		assertTrue("picture content was drawn, right side", isBlue(served, 130, 50));
		assertEquals(String.valueOf(response.getContentAsByteArray().length), response.getHeader("Content-length"));
		verify(db.connection).prepareStatement("UPDATE user_file SET file_small = ? WHERE user_name=\"alice\""
				+ " and folder_path=\"home/pics\"and file_name=\"cat.jpg\"");
		verify(db.preparedStatement).setBinaryStream(eq(1), any(InputStream.class), eq(response.getContentAsByteArray().length));
		verify(db.preparedStatement).execute();
	}

	@Test
	public void bigSizeResizesTo800Wide() throws Exception {
		request.addParameter("size", "big");
		when(db.statement.executeQuery(anyString()))
				.thenReturn(resultSet(row("file_big", null)))
				.thenReturn(resultSet(row("file", leftRedRightBlue(1600, 1200))));

		controller.doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(800, served.getWidth());
		assertEquals(600, served.getHeight());
		assertTrue(isRed(served, 100, 300));
		assertTrue(isBlue(served, 700, 300));
	}

	@Test
	public void rotateTurnsTheCachedPicture90DegreesAndSavesIt() throws Exception {
		request.addParameter("size", "big");
		request.addParameter("rotate", "true");
		when(db.statement.executeQuery(anyString())).thenReturn(resultSet(row("file_big", redTopLeftCorner(800, 600))));

		controller.doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(600, served.getWidth());
		assertEquals(800, served.getHeight());
		// turned clockwise: the red top-left corner is now the top-right corner
		assertTrue("red corner moved to top-right", isRed(served, 450, 200));
		assertTrue(isBlue(served, 150, 200));
		assertTrue(isBlue(served, 450, 600));
		verify(db.connection).prepareStatement(
				"UPDATE user_file SET file_big = ? WHERE user_name=\"alice\" and folder_path=\"home/pics\"and file_name=\"cat.jpg\"");
		verify(db.preparedStatement).setBinaryStream(eq(1), any(InputStream.class), anyInt());
		verify(db.preparedStatement).execute();
	}

	@Test
	public void folderPathDefaultsToHome() throws Exception {
		request.removeParameter("folderpath");
		request.addParameter("size", "small");
		when(db.statement.executeQuery(anyString())).thenReturn(resultSet(row("file_small", jpeg(10, 10))));

		controller.doGet(request, response);

		verify(db.statement).executeQuery(
				"select file_small from user_file where user_name=\"alice\" and folder_path=\"home\"and file_name=\"cat.jpg\"");
	}

	@Test
	public void missingPictureNameDoesNothing() throws Exception {
		request.removeParameter("pic");
		request.addParameter("size", "small");

		controller.doGet(request, response);

		verifyNoInteractions(db.dataSource);
		assertEquals(0, response.getContentAsByteArray().length);
	}

	@Test
	public void closesConnectionWhenDatabaseFails() throws Exception {
		request.addParameter("size", "small");
		when(db.statement.executeQuery(anyString())).thenThrow(new SQLException("down"));

		controller.doGet(request, response);

		verify(db.connection).close();
		assertTrue(response.getContentAsByteArray().length == 0);
	}
}
