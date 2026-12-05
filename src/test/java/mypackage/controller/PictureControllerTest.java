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
	private final java.util.Map<String, java.sql.PreparedStatement> statements = new java.util.HashMap<String, java.sql.PreparedStatement>();

	/** One mock statement per SQL text (created before the request runs). */
	private java.sql.PreparedStatement ps(String sql) throws SQLException {
		java.sql.PreparedStatement ps = statements.get(sql);
		if (ps == null) {
			ps = org.mockito.Mockito.mock(java.sql.PreparedStatement.class);
			statements.put(sql, ps);
			when(db.connection.prepareStatement(sql)).thenReturn(ps);
		}
		return ps;
	}

	private static String get(String size) {
		return String.format(PictureController.GET_PICTURE, size);
	}

	private static String save(String size) {
		return String.format(PictureController.SAVE_RESIZED, size);
	}
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;

	@Before
	public void setUp() throws SQLException {
		controller = new PictureController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		for (String size : new String[] { "small", "big" }) {
			when(ps(get(size)).executeQuery()).thenReturn(JdbcMocks.emptyResultSet());
			ps(save(size));
		}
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
	public void servesTheKeptResizedCopyAsIs() throws Exception {
		request.addParameter("size", "small");
		byte[] cached = jpeg(150, 100);
		when(ps(get("small")).executeQuery()).thenReturn(resultSet(row("file_small", cached, "file", jpeg(600, 400))));

		controller.doGet(request, response);

		assertArrayEquals(cached, response.getContentAsByteArray());
		assertEquals("image/jpeg", response.getContentType());
		verify(ps(get("small"))).setObject(1, "alice");
		verify(ps(get("small"))).setObject(2, "home/pics");
		verify(ps(get("small"))).setObject(3, "cat.jpg");
		verify(ps(save("small")), never()).executeUpdate();
	}

	@Test
	public void resizesOriginalToThumbnailWidthAndKeepsIt() throws Exception {
		request.addParameter("size", "small");
		when(ps(get("small")).executeQuery()).thenReturn(resultSet(row("file_small", null, "file", leftRedRightBlue(600, 400))));

		controller.doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(150, served.getWidth());
		assertEquals(100, served.getHeight());
		assertTrue("picture content was drawn, left side", isRed(served, 20, 50));
		assertTrue("picture content was drawn, right side", isBlue(served, 130, 50));
		assertEquals(response.getContentAsByteArray().length, response.getContentLength());
		verify(ps(save("small"))).setObject(1, response.getContentAsByteArray());
		verify(ps(save("small"))).setObject(4, "cat.jpg");
		verify(ps(save("small"))).executeUpdate();
	}

	@Test
	public void bigSizeResizesTo800Wide() throws Exception {
		request.addParameter("size", "big");
		when(ps(get("big")).executeQuery()).thenReturn(resultSet(row("file_big", null, "file", leftRedRightBlue(1600, 1200))));

		controller.doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(800, served.getWidth());
		assertEquals(600, served.getHeight());
		assertTrue(isRed(served, 100, 300));
		assertTrue(isBlue(served, 700, 300));
	}

	@Test
	public void rotateTurnsTheKeptPicture90DegreesClockwiseAndSavesIt() throws Exception {
		request.addParameter("size", "big");
		request.addParameter("rotate", "true");
		when(ps(get("big")).executeQuery()).thenReturn(resultSet(row("file_big", redTopLeftCorner(800, 600), "file", null)));

		controller.doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(600, served.getWidth());
		assertEquals(800, served.getHeight());
		// turned clockwise: the red top-left corner is now the top-right corner
		assertTrue("red corner moved to top-right", isRed(served, 450, 200));
		assertTrue(isBlue(served, 150, 200));
		assertTrue(isBlue(served, 450, 600));
		verify(ps(save("big"))).setObject(1, response.getContentAsByteArray());
		verify(ps(save("big"))).executeUpdate();
	}

	@Test
	public void rotatingWithNothingKeptResizesFirst() throws Exception {
		request.addParameter("size", "small");
		request.addParameter("rotate", "true");
		when(ps(get("small")).executeQuery()).thenReturn(resultSet(row("file_small", null, "file", jpeg(600, 400))));

		controller.doGet(request, response);

		BufferedImage served = decode(response.getContentAsByteArray());
		assertEquals(100, served.getWidth());
		assertEquals(150, served.getHeight());
	}

	@Test
	public void folderPathDefaultsToHomeAndOtherSizesMeanSmall() throws Exception {
		request.removeParameter("folderpath");
		request.addParameter("size", "file");
		when(ps(get("small")).executeQuery()).thenReturn(resultSet(row("file_small", jpeg(10, 10), "file", null)));

		controller.doGet(request, response);

		verify(ps(get("small"))).setObject(2, "home");
		assertEquals(200, response.getStatus());
	}

	@Test
	public void missingOrUnsafePictureNamesAreRejectedWithoutTheDatabase() throws Exception {
		request.removeParameter("pic");
		controller.doGet(request, response);
		assertEquals(400, response.getStatus());

		MockHttpServletResponse second = new MockHttpServletResponse();
		request.addParameter("pic", "../secret.jpg");
		controller.doGet(request, second);
		assertEquals(400, second.getStatus());

		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void unknownPictureIsNotFound() throws Exception {
		controller.doGet(request, response);

		assertEquals(404, response.getStatus());
	}

	@Test
	public void closesConnectionWhenDatabaseFails() throws Exception {
		when(ps(get("small")).executeQuery()).thenThrow(new SQLException("down"));

		controller.doGet(request, response);

		verify(db.connection).close();
		assertEquals(500, response.getStatus());
	}
}
