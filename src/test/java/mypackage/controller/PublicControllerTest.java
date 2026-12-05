package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static mypackage.controller.PictureControllerTest.decode;
import static mypackage.controller.PictureControllerTest.isBlue;
import static mypackage.controller.PictureControllerTest.isRed;
import static mypackage.controller.PictureControllerTest.jpeg;
import static mypackage.controller.PictureControllerTest.leftRedRightBlue;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.FileUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.google.gson.Gson;

public class PublicControllerTest {

	private PublicController controller;
	private JdbcMocks db;
	private JdbcMocks auth;
	private MockMvc mvc;
	private final UploadDirFixture uploads = new UploadDirFixture();
	private final Map<String, PreparedStatement> statements = new HashMap<String, PreparedStatement>();

	@Before
	public void setUp() throws SQLException {
		controller = new PublicController();
		db = new JdbcMocks();
		auth = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
		for (String sql : new String[] { PublicController.LIST_FOLDERS, PublicController.LIST_FILES, PublicController.GET_FILE,
				PublicController.LIST_SUBTREE_FILES, String.format(PublicController.GET_PICTURE, "small"),
				String.format(PublicController.GET_PICTURE, "big"), String.format(PublicController.SAVE_RESIZED, "small"),
				String.format(PublicController.SAVE_RESIZED, "big") }) {
			when(ps(sql).executeQuery()).thenReturn(emptyResultSet());
		}
		when(auth.preparedStatement.executeQuery()).thenReturn(resultSet(row("firstname", "Alice", "lastname", "Smith")));
	}

	@After
	public void removeTestFiles() throws Exception {
		uploads.cleanUp();
	}

	private PreparedStatement ps(String sql) throws SQLException {
		PreparedStatement ps = statements.get(sql);
		if (ps == null) {
			ps = mock(PreparedStatement.class);
			statements.put(sql, ps);
			when(db.connection.prepareStatement(sql)).thenReturn(ps);
		}
		return ps;
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> json(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	// ------------------------------------------------------------------ open to everyone

	@Test
	public void webXmlLeavesPublicOpenAndEverythingElseProtected() throws Exception {
		String webXml = new String(Files.readAllBytes(Paths.get("src/main/webapp/WEB-INF/web.xml")), StandardCharsets.UTF_8);
		int open = webXml.indexOf("<web-resource-name>allowed Area</web-resource-name>");
		int openEnd = webXml.indexOf("</security-constraint>", open);
		String openArea = webXml.substring(open, openEnd);
		assertTrue(openArea.contains("<url-pattern>/public/*</url-pattern>"));
		assertFalse("the open area has no login requirement", openArea.contains("auth-constraint"));
		String protectedArea = webXml.substring(webXml.indexOf("<web-resource-name>Protected Area</web-resource-name>"), open);
		assertTrue(protectedArea.contains("<url-pattern>/*</url-pattern>") && protectedArea.contains("<role-name>tomcat</role-name>"));
	}

	@Test
	public void everyQueryOnlyReturnsPublicItems() {
		for (String sql : new String[] { PublicController.LIST_FOLDERS, PublicController.LIST_FILES, PublicController.GET_PICTURE,
				PublicController.GET_FILE, PublicController.LIST_SUBTREE_FILES }) {
			assertTrue(sql, sql.contains("lower(folder_share)='public'") || sql.contains("lower(file_share)='public'"));
		}
	}

	@Test
	public void pagesReuseThePictureViews() {
		org.springframework.mock.web.MockHttpServletRequest request = new org.springframework.mock.web.MockHttpServletRequest();
		assertEquals("publicshare", controller.getSharePage(request));
		assertEquals("viewthumbnail", controller.getThumbnailPage(request));
		assertEquals("viewpicture", controller.getPicturePage(request));
	}

	// ------------------------------------------------------------------ files

	@Test
	@SuppressWarnings("unchecked")
	public void listsPublicFoldersAndFilesWithTheOwnersName() throws Exception {
		when(ps(PublicController.LIST_FOLDERS).executeQuery()).thenReturn(resultSet(
				row("folder_name", "trip", "modify_date", Timestamp.valueOf("2024-05-01 09:00:00"))));
		when(ps(PublicController.LIST_FILES).executeQuery()).thenReturn(resultSet(
				row("file_name", "a.jpg", "file_size", "2048", "modify_date", Timestamp.valueOf("2024-05-02 10:30:00")),
				row("file_name", "b.txt", "file_size", "5", "modify_date", null)));

		MvcResult result = mvc.perform(get("/public/files").param("user", "alice").param("folderpath", "home/shared")).andReturn();

		assertEquals(200, result.getResponse().getStatus());
		Map<String, Object> body = json(result);
		assertEquals("alice", body.get("user"));
		assertEquals("home/shared", body.get("folderPath"));
		assertEquals("Smith", ((Map<String, Object>) body.get("owner")).get("lastName"));
		assertEquals("trip", ((List<Map<String, Object>>) body.get("folders")).get(0).get("name"));
		assertEquals("2024-05-02T10:30:00", ((List<Map<String, Object>>) body.get("files")).get(0).get("modified"));
		verify(ps(PublicController.LIST_FILES)).setObject(1, "alice");
		verify(ps(PublicController.LIST_FILES)).setObject(2, "home/shared");
		verify(auth.preparedStatement).setObject(1, "alice");
	}

	@Test
	public void badOwnerOrFolderIsRejected() throws Exception {
		for (String[] params : new String[][] { { "../bob", "home" }, { "", "home" }, { "alice", "home/../x" }, { "alice", "etc" } }) {
			MvcResult result = mvc.perform(get("/public/files").param("user", params[0]).param("folderpath", params[1])).andReturn();
			assertEquals(params[0] + " " + params[1], 400, result.getResponse().getStatus());
		}
		assertEquals(400, mvc.perform(get("/public/files")).andReturn().getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void picturesListOnlyJpgFiles() throws Exception {
		when(ps(PublicController.LIST_FOLDERS).executeQuery()).thenReturn(resultSet(row("folder_name", "trip", "modify_date", null)));
		when(ps(PublicController.LIST_FILES).executeQuery()).thenReturn(resultSet(
				row("file_name", "a.JPG", "file_size", "1", "modify_date", null),
				row("file_name", "b.txt", "file_size", "1", "modify_date", null)));

		Map<String, Object> body = json(mvc.perform(get("/public/pictures").param("user", "alice").param("folderpath", "home")).andReturn());

		assertEquals("[trip]", body.get("folders").toString());
		assertEquals("[a.JPG]", body.get("pictures").toString());
		assertEquals("home", body.get("folderPath"));
	}

	@Test
	public void listFailureIsA500() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		MvcResult result = mvc.perform(get("/public/pictures").param("user", "alice")).andReturn();

		assertEquals(500, result.getResponse().getStatus());
		assertEquals("Could not load this folder", json(result).get("error"));
	}

	// ------------------------------------------------------------------ picture

	@Test
	public void servesTheCachedThumbnail() throws Exception {
		byte[] cached = jpeg(150, 100);
		when(ps(String.format(PublicController.GET_PICTURE, "small")).executeQuery())
				.thenReturn(resultSet(row("file_small", cached, "file", jpeg(600, 400))));

		MvcResult result = mvc.perform(get("/public/picture").param("user", "alice").param("folderpath", "home")
				.param("pic", "cat.jpg")).andReturn();

		assertArrayEquals(cached, result.getResponse().getContentAsByteArray());
		assertEquals("image/jpeg", result.getResponse().getContentType());
		verify(ps(String.format(PublicController.GET_PICTURE, "small"))).setObject(3, "cat.jpg");
		verify(ps(String.format(PublicController.SAVE_RESIZED, "small")), never()).executeUpdate();
	}

	@Test
	public void resizesAndKeepsTheBigVersion() throws Exception {
		when(ps(String.format(PublicController.GET_PICTURE, "big")).executeQuery())
				.thenReturn(resultSet(row("file_big", null, "file", leftRedRightBlue(1600, 1200))));

		MvcResult result = mvc.perform(get("/public/picture").param("user", "alice").param("folderpath", "home")
				.param("pic", "cat.jpg").param("size", "big")).andReturn();

		BufferedImage served = decode(result.getResponse().getContentAsByteArray());
		assertEquals(800, served.getWidth());
		assertEquals(600, served.getHeight());
		assertTrue(isRed(served, 100, 300));
		assertTrue(isBlue(served, 700, 300));
		PreparedStatement save = ps(String.format(PublicController.SAVE_RESIZED, "big"));
		verify(save).setObject(eq(1), any(byte[].class));
		verify(save).setObject(4, "cat.jpg");
		verify(save).executeUpdate();
	}

	@Test
	public void picturesThatAreNotSharedAreNotFound() throws Exception {
		MvcResult result = mvc.perform(get("/public/picture").param("user", "alice").param("folderpath", "home")
				.param("pic", "private.jpg")).andReturn();

		assertEquals(404, result.getResponse().getStatus());
	}

	@Test
	public void unknownSizesFallBackToSmallAndBadNamesAreRejected() throws Exception {
		mvc.perform(get("/public/picture").param("user", "alice").param("pic", "a.jpg").param("size", "file"));
		verify(ps(String.format(PublicController.GET_PICTURE, "small"))).executeQuery();

		assertEquals(400, mvc.perform(get("/public/picture").param("user", "alice").param("pic", "../a.jpg"))
				.andReturn().getResponse().getStatus());
	}

	@Test
	public void resizeKeepsTheShape() throws Exception {
		BufferedImage small = decode(PublicController.resize(jpeg(224, 448), 150));
		assertEquals(150, small.getWidth());
		assertEquals(300, small.getHeight());
		assertEquals(null, PublicController.resize("not a picture".getBytes(StandardCharsets.UTF_8), 150));
	}

	// ------------------------------------------------------------------ download

	@Test
	public void zipsSharedFilesAndFolders() throws Exception {
		when(ps(PublicController.GET_FILE).executeQuery())
				.thenReturn(resultSet(row("file_size", 5, "file", "hello".getBytes(StandardCharsets.UTF_8))));
		when(ps(PublicController.LIST_SUBTREE_FILES).executeQuery()).thenReturn(resultSet(
				row("folder_path", "home/share/trip", "file_name", "1.txt", "file_size", 3, "file", "one".getBytes(StandardCharsets.UTF_8)),
				row("folder_path", "home/share/trip/day2", "file_name", "2.txt", "file_size", 3, "file", "two".getBytes(StandardCharsets.UTF_8))));

		MvcResult result = mvc.perform(get("/public/download").param("user", "alice").param("folderpath", "home/share")
				.param("file", "a.txt").param("folder", "trip")).andReturn();

		Map<String, String> zip = ZipContents.read(result.getResponse().getContentAsByteArray());
		assertEquals("hello", zip.get("a.txt"));
		assertEquals("one", zip.get("trip/1.txt"));
		assertEquals("two", zip.get("trip/day2/2.txt"));
		assertEquals("attachment; filename=\"share.zip\"; filename*=UTF-8''share.zip", result.getResponse().getHeader("Content-Disposition"));
		verify(ps(PublicController.LIST_SUBTREE_FILES)).setObject(2, "home/share/trip");
		verify(ps(PublicController.LIST_SUBTREE_FILES)).setObject(3, "home/share/trip/%");
	}

	@Test
	public void bigSharedFilesComeFromDisk() throws Exception {
		File big = uploads.file("home", "big.bin");
		FileUtils.writeStringToFile(big, "on disk", StandardCharsets.UTF_8);
		when(ps(PublicController.GET_FILE).executeQuery()).thenReturn(resultSet(row("file_size", 20000000, "file", new byte[0])));

		MvcResult result = mvc.perform(get("/public/download").param("user", uploads.user).param("file", "big.bin")).andReturn();

		assertEquals("on disk", ZipContents.read(result.getResponse().getContentAsByteArray()).get("big.bin"));
	}

	@Test
	public void filesThatAreNotSharedAreLeftOut() throws Exception {
		MvcResult result = mvc.perform(get("/public/download").param("user", "alice").param("file", "secret.txt")).andReturn();

		assertEquals(0, ZipContents.read(result.getResponse().getContentAsByteArray()).size());
	}

	@Test
	public void downloadRejectsPathsInNames() throws Exception {
		assertEquals(400, mvc.perform(get("/public/download").param("user", "alice").param("folder", ".."))
				.andReturn().getResponse().getStatus());
		assertEquals(400, mvc.perform(get("/public/download").param("user", "../bob").param("file", "a"))
				.andReturn().getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}
}
