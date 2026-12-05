package mypackage.controller;

import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.google.gson.Gson;

import mypackage.model.FolderNode;

public class UploadControllerTest {

	private UploadController controller;
	private JdbcMocks db;
	private MockMvc mvc;
	private final UploadDirFixture uploads = new UploadDirFixture();

	@Before
	public void setUp() throws SQLException {
		controller = new UploadController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
		when(db.preparedStatement.executeQuery()).thenReturn(resultSet(
				row("folder_path", "home", "folder_name", "pics"),
				row("folder_path", "home/docs", "folder_name", "2024"),
				row("folder_path", "home", "folder_name", "docs")));
	}

	@After
	public void removeTestFiles() throws Exception {
		uploads.cleanUp();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> json(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	@SuppressWarnings("unchecked")
	private static List<Map<String, Object>> children(Map<String, Object> folder) {
		return (List<Map<String, Object>>) folder.get("children");
	}

	// ----- the page -----

	@Test
	public void pageIsTheUploadView() {
		assertEquals("upload", controller.getUploadPage(new MockHttpServletRequest()));
	}

	@Test
	public void pageRemembersLanguageParameter() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("lang", "ch");

		controller.getUploadPage(request);

		assertEquals("ch", request.getSession().getAttribute("lang"));
	}

	// ----- GET /upload/folders -----

	private MockHttpServletRequestBuilder folders() {
		return get("/upload/folders").with(r -> {
			r.setRemoteUser("alice");
			return r;
		});
	}

	@Test
	@SuppressWarnings("unchecked")
	public void foldersAreReturnedAsASortedTree() throws Exception {
		MvcResult result = mvc.perform(folders()).andReturn();

		assertEquals(200, result.getResponse().getStatus());
		assertTrue(result.getResponse().getContentType().startsWith("application/json"));
		verify(db.connection).prepareStatement(UploadController.LIST_FOLDERS);
		verify(db.preparedStatement).setString(1, "alice");

		Map<String, Object> root = (Map<String, Object>) json(result).get("root");
		assertEquals("home", root.get("name"));
		assertEquals("home", root.get("path"));
		List<Map<String, Object>> top = children(root);
		assertEquals("docs", top.get(0).get("name"));
		assertEquals("home/docs", top.get(0).get("path"));
		assertEquals("pics", top.get(1).get("name"));
		assertEquals("home/docs/2024", children(top.get(0)).get(0).get("path"));
		assertTrue(children(top.get(1)).isEmpty());
	}

	@Test
	public void foldersRequestClosesItsConnection() throws Exception {
		mvc.perform(folders());

		verify(db.preparedStatement).close();
		verify(db.connection).close();
	}

	@Test
	public void languageDefaultsToEnglish() throws Exception {
		assertEquals("en", json(mvc.perform(folders()).andReturn()).get("lang"));
	}

	@Test
	public void languageParameterIsReturnedAndSavedInSession() throws Exception {
		MockHttpSession session = new MockHttpSession();

		MvcResult result = mvc.perform(folders().param("lang", "ch").session(session)).andReturn();

		assertEquals("ch", json(result).get("lang"));
		assertEquals("ch", session.getAttribute("lang"));
	}

	@Test
	public void savedLanguageIsUsedWhenNoneIsGiven() throws Exception {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute("lang", "ch");

		assertEquals("ch", json(mvc.perform(folders().session(session)).andReturn()).get("lang"));
	}

	@Test
	public void englishParameterOverridesChineseInSession() throws Exception {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute("lang", "ch");

		MvcResult result = mvc.perform(folders().param("lang", "en").session(session)).andReturn();

		assertEquals("en", json(result).get("lang"));
		assertEquals("en", session.getAttribute("lang"));
	}

	@Test
	public void databaseFailureIsA500WithAMessage() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		MvcResult result = mvc.perform(folders()).andReturn();

		assertEquals(500, result.getResponse().getStatus());
		assertEquals("Could not load folders", json(result).get("error"));
	}

	@Test
	public void buildTreeIgnoresFoldersWhoseParentIsMissing() {
		FolderNode root = UploadController.buildTree(Arrays.asList(
				new String[] { "home", "a" }, new String[] { "home/missing", "orphan" }));

		assertEquals(1, root.getChildren().size());
		assertEquals("a", root.getChildren().get(0).getName());
	}

	// ----- POST /upload -----

	private MockHttpServletRequestBuilder upload(String user, String folder, String encodedName, byte[] data) {
		MockHttpServletRequestBuilder builder = post("/upload").contentType("application/octet-stream").content(data)
				.with(r -> {
					r.setRemoteUser(user);
					return r;
				});
		if (folder != null) {
			builder.param("folderpath", folder);
		}
		if (encodedName != null) {
			builder.header("X-File-Name", encodedName);
		}
		return builder;
	}

	@Test
	public void smallUploadIsStoredInTheDatabase() throws Exception {
		byte[] data = "hello".getBytes(StandardCharsets.UTF_8);

		MvcResult result = mvc.perform(upload("alice", "home/docs", "note.txt", data)).andReturn();

		assertEquals(200, result.getResponse().getStatus());
		assertEquals(Boolean.TRUE, json(result).get("success"));
		verify(db.connection).prepareStatement(UploadController.INSERT_FILE);
		verify(db.preparedStatement).setString(1, "alice");
		verify(db.preparedStatement).setString(2, "home/docs");
		verify(db.preparedStatement).setString(3, "note.txt");
		verify(db.preparedStatement).setString(4, "5");
		verify(db.preparedStatement).setTimestamp(eq(5), any(Timestamp.class));
		verify(db.preparedStatement).setBytes(6, data);
		verify(db.preparedStatement).executeUpdate();
		verify(db.connection).close();
	}

	@Test
	public void fileNameIsUrlDecoded() throws Exception {
		mvc.perform(upload("alice", "home", "my%20photo%20%E7%85%A7%E7%89%87%2B1.jpg", new byte[] { 1 }));

		verify(db.preparedStatement).setString(3, "my photo 照片+1.jpg");
	}

	@Test
	public void uploadDefaultsToHomeFolder() throws Exception {
		mvc.perform(upload("alice", null, "note.txt", new byte[] { 1 }));

		verify(db.preparedStatement).setString(2, "home");
	}

	@Test
	public void namesWithPathsAreRejected() throws Exception {
		for (String name : Arrays.asList("..%2F..%2Fevil.txt", "..", "a%5Cb.txt", "", "%20")) {
			MvcResult result = mvc.perform(upload("alice", "home", name, new byte[] { 1 })).andReturn();

			assertEquals(name, 400, result.getResponse().getStatus());
			assertEquals(name, "Invalid file name", json(result).get("error"));
		}
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void missingFileNameIsRejected() throws Exception {
		MvcResult result = mvc.perform(upload("alice", "home", null, new byte[] { 1 })).andReturn();

		assertEquals(400, result.getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void foldersOutsideHomeAreRejected() throws Exception {
		for (String folder : Arrays.asList("home/../other", "other", "home//x", "home/.", "home\\x", "/home")) {
			MvcResult result = mvc.perform(upload("alice", folder, "a.txt", new byte[] { 1 })).andReturn();

			assertEquals(folder, 400, result.getResponse().getStatus());
			assertEquals(folder, "Invalid folder", json(result).get("error"));
		}
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void databaseFailureReturnsBadRequestWithMessage() throws Exception {
		when(db.connection.prepareStatement(anyString())).thenThrow(new SQLException("duplicate"));

		MvcResult result = mvc.perform(upload("alice", "home", "note.txt", new byte[] { 1 })).andReturn();

		assertEquals(400, result.getResponse().getStatus());
		assertEquals(Boolean.FALSE, json(result).get("success"));
		assertEquals("Upload failed", json(result).get("error"));
		verify(db.connection).close();
	}

	@Test
	public void responsesAreValidJson() throws Exception {
		MvcResult ok = mvc.perform(upload("alice", "home", "a.txt", new byte[] { 1 })).andReturn();

		assertEquals("{\"success\":true}", ok.getResponse().getContentAsString());
	}

	@Test
	public void uploadsOf20MbAndOverGoToDiskAndOnlyThePathIsStored() throws Exception {
		byte[] data = new byte[20000000];
		data[0] = 42;
		data[data.length - 1] = 7;

		MvcResult result = mvc.perform(upload(uploads.user, "home", "big.bin", data)).andReturn();

		File onDisk = uploads.file("home", "big.bin");
		assertTrue(onDisk.isFile());
		assertEquals(20000000L, onDisk.length());
		byte[] saved = java.nio.file.Files.readAllBytes(onDisk.toPath());
		assertEquals(42, saved[0]);
		assertEquals(7, saved[saved.length - 1]);
		verify(db.preparedStatement).setString(6, onDisk.getPath());
		verify(db.preparedStatement, never()).setBytes(anyInt(), any(byte[].class));
		assertEquals(200, result.getResponse().getStatus());
	}

	@Test
	public void bigUploadIntoSubfolderCreatesTheFolders() throws Exception {
		mvc.perform(upload(uploads.user, "home/docs/2024", "big.bin", new byte[20000000]));

		assertTrue(new File(new File(uploads.file("home", "docs"), "2024"), "big.bin").isFile());
	}

	@Test
	public void existingBigFileIsAConflictAndIsNotOverwritten() throws Exception {
		File onDisk = uploads.file("home", "big.bin");
		onDisk.getParentFile().mkdirs();
		java.nio.file.Files.write(onDisk.toPath(), "original".getBytes(StandardCharsets.UTF_8));

		MvcResult result = mvc.perform(upload(uploads.user, "home", "big.bin", new byte[20000000])).andReturn();

		assertEquals(409, result.getResponse().getStatus());
		assertEquals("File already exists", json(result).get("error"));
		assertArrayEquals("original".getBytes(StandardCharsets.UTF_8), java.nio.file.Files.readAllBytes(onDisk.toPath()));
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void bigUploadIsRemovedFromDiskWhenTheDatabaseFails() throws Exception {
		when(db.connection.prepareStatement(anyString())).thenThrow(new SQLException("duplicate"));

		MvcResult result = mvc.perform(upload(uploads.user, "home", "big.bin", new byte[20000000])).andReturn();

		assertFalse(uploads.file("home", "big.bin").exists());
		assertEquals(400, result.getResponse().getStatus());
		assertEquals("Upload failed", json(result).get("error"));
	}

	// ----- the safety checks on their own -----

	@Test
	public void safeNames() {
		assertTrue(UploadController.isSafeName("photo 1.jpg"));
		assertTrue(UploadController.isSafeName("照片.txt"));
		assertTrue(UploadController.isSafeName("..hidden"));
		assertFalse(UploadController.isSafeName(null));
		assertFalse(UploadController.isSafeName("a/b"));
		assertFalse(UploadController.isSafeName("a\\b"));
		assertFalse(UploadController.isSafeName(".."));
	}

	@Test
	public void safeFolders() {
		assertTrue(UploadController.isSafeFolder("home"));
		assertTrue(UploadController.isSafeFolder("home/docs/2024"));
		assertTrue(UploadController.isSafeFolder("home/my docs"));
		assertFalse(UploadController.isSafeFolder("home/"));
		assertFalse(UploadController.isSafeFolder("home/../x"));
		assertFalse(UploadController.isSafeFolder("homes"));
	}
}
