package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.io.File;
import java.nio.charset.StandardCharsets;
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
import org.mockito.InOrder;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.google.gson.Gson;

public class FileControllerTest {

	private FileController controller;
	private JdbcMocks db;
	private JdbcMocks auth;
	private MockMvc mvc;
	private final UploadDirFixture uploads = new UploadDirFixture();
	private String user;
	private final Map<String, PreparedStatement> statements = new HashMap<String, PreparedStatement>();

	@Before
	public void setUp() throws SQLException {
		controller = new FileController();
		db = new JdbcMocks();
		auth = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
		// a random user, so the disk operations can only touch this test's own folder
		user = uploads.user;
		// one mock per SQL constant, created before any request runs
		for (java.lang.reflect.Field field : FileController.class.getDeclaredFields()) {
			if (field.getType() == String.class && java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
				field.setAccessible(true);
				try {
					ps((String) field.get(null));
				} catch (IllegalAccessException e) {
					throw new AssertionError(e);
				}
			}
		}
		for (String sql : new String[] { FileController.LIST_FOLDERS, FileController.LIST_FILES,
				FileController.FOLDER_EXISTS, FileController.FILE_EXISTS, FileController.LIST_SUBTREE_FOLDERS,
				FileController.LIST_SUBTREE_FILES, FileController.COUNT_GRANTS, FileController.LIST_GRANTS,
				FileController.GRANT_EXISTS, FileController.LIST_GROUP_GRANTS, FileController.GROUP_GRANT_EXISTS }) {
			when(ps(sql).executeQuery()).thenReturn(emptyResultSet());
		}
		when(auth.preparedStatement.executeQuery()).thenReturn(resultSet(
				row("login_time", Timestamp.valueOf("2024-05-01 08:30:00"), "firstname", "Alice", "lastname", "Smith")));
	}

	@After
	public void removeTestFiles() throws Exception {
		uploads.cleanUp();
	}

	/** One mock statement per SQL text. */
	private PreparedStatement ps(String sql) throws SQLException {
		PreparedStatement ps = statements.get(sql);
		if (ps == null) {
			ps = mock(PreparedStatement.class);
			statements.put(sql, ps);
			when(db.connection.prepareStatement(sql)).thenReturn(ps);
		}
		return ps;
	}

	private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder builder) {
		return builder.with(r -> {
			r.setRemoteUser(user);
			return r;
		});
	}

	private MvcResult postJson(String action, String json) throws Exception {
		return mvc.perform(as(post("/files/" + action)).contentType(MediaType.APPLICATION_JSON).content(json)).andReturn();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> body(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	// ------------------------------------------------------------------ list

	@Test
	@SuppressWarnings("unchecked")
	public void listsFoldersAndFiles() throws Exception {
		when(ps(FileController.LIST_FOLDERS).executeQuery()).thenReturn(resultSet(
				row("folder_name", "docs", "folder_share", "no", "modify_date", Timestamp.valueOf("2024-05-01 09:00:00"))));
		when(ps(FileController.LIST_FILES).executeQuery()).thenReturn(resultSet(
				row("file_name", "a.jpg", "file_size", "2048", "file_share", "Public",
						"modify_date", Timestamp.valueOf("2024-05-02 10:30:00"))));

		MvcResult result = mvc.perform(as(get("/files/list")).param("folderpath", "home/x")).andReturn();

		assertEquals(200, result.getResponse().getStatus());
		Map<String, Object> json = body(result);
		assertEquals("en", json.get("lang"));
		assertEquals(user, json.get("user"));
		assertEquals("home/x", json.get("folderPath"));
		Map<String, Object> folder = ((List<Map<String, Object>>) json.get("folders")).get(0);
		assertEquals("docs", folder.get("name"));
		assertEquals("lower-case \"no\" from the column default becomes No", "No", folder.get("share"));
		assertEquals("2024-05-01T09:00:00", folder.get("modified"));
		Map<String, Object> file = ((List<Map<String, Object>>) json.get("files")).get(0);
		assertEquals("a.jpg", file.get("name"));
		assertEquals(2048.0, file.get("size"));
		assertEquals("Public", file.get("share"));
		verify(ps(FileController.LIST_FOLDERS)).setString(1, user);
		verify(ps(FileController.LIST_FOLDERS)).setString(2, "home/x");
		verify(db.connection).close();
	}

	@Test
	@SuppressWarnings("unchecked")
	public void welcomeIsReadOncePerSessionAndLoginTimeUpdated() throws Exception {
		MockHttpSession session = new MockHttpSession();

		Map<String, Object> first = body(mvc.perform(as(get("/files/list")).session(session)).andReturn());
		mvc.perform(as(get("/files/list")).session(session));

		Map<String, Object> welcome = (Map<String, Object>) first.get("welcome");
		assertEquals("Alice", welcome.get("firstName"));
		assertEquals("Smith", welcome.get("lastName"));
		assertEquals("previous login, before this one", "2024-05-01T08:30:00", welcome.get("lastLogin"));
		verify(auth.connection).prepareStatement(FileController.LOGIN_INFO);
		verify(auth.connection, times(1)).prepareStatement(FileController.UPDATE_LOGIN);
		verify(auth.preparedStatement).setTimestamp(eq(1), any(Timestamp.class));
		verify(auth.preparedStatement).executeUpdate();
	}

	@Test
	public void listDefaultsToHomeAndRejectsBadFolders() throws Exception {
		assertEquals("home", body(mvc.perform(as(get("/files/list"))).andReturn()).get("folderPath"));

		MvcResult bad = mvc.perform(as(get("/files/list")).param("folderpath", "home/../x")).andReturn();
		assertEquals(400, bad.getResponse().getStatus());
	}

	@Test
	public void listFailureIsA500() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		MvcResult result = mvc.perform(as(get("/files/list"))).andReturn();

		assertEquals(500, result.getResponse().getStatus());
		assertEquals("Could not load this folder", body(result).get("error"));
	}

	// ------------------------------------------------------------------ new folder

	@Test
	public void createsAFolder() throws Exception {
		MvcResult result = postJson("folder", "{\"folderPath\":\"home/docs\",\"name\":\" 2024 \"}");

		assertEquals(201, result.getResponse().getStatus());
		PreparedStatement insert = ps(FileController.INSERT_FOLDER);
		verify(insert).setObject(1, user);
		verify(insert).setObject(2, "home/docs");
		verify(insert).setObject(3, "2024");
		verify(insert).setObject(eq(4), any(Timestamp.class));
		verify(insert).executeUpdate();
	}

	@Test
	public void newFolderNameMustBeNewAndSafe() throws Exception {
		when(ps(FileController.FOLDER_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)));

		assertEquals(409, postJson("folder", "{\"folderPath\":\"home\",\"name\":\"docs\"}").getResponse().getStatus());
		assertEquals(400, postJson("folder", "{\"folderPath\":\"home\",\"name\":\"a/b\"}").getResponse().getStatus());
		assertEquals(400, postJson("folder", "{\"folderPath\":\"home\",\"name\":\"..\"}").getResponse().getStatus());
		assertEquals(400, postJson("folder", "{\"folderPath\":\"other\",\"name\":\"x\"}").getResponse().getStatus());
		verify(ps(FileController.INSERT_FOLDER), never()).executeUpdate();
	}

	// ------------------------------------------------------------------ rename

	@Test
	public void renamingAFolderAlsoRepathsEverythingInside() throws Exception {
		when(ps(FileController.FOLDER_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)), emptyResultSet());

		MvcResult result = postJson("rename",
				"{\"folderPath\":\"home\",\"type\":\"folder\",\"oldName\":\"a_b\",\"newName\":\"c\"}");

		assertEquals(200, result.getResponse().getStatus());
		verify(ps(FileController.RENAME_FOLDER)).setObject(1, "c");
		verify(ps(FileController.RENAME_FOLDER)).setObject(5, "a_b");
		PreparedStatement folders = ps(FileController.REPATH_SUBFOLDERS);
		verify(folders).setObject(1, "home/c");
		verify(folders).setObject(2, "home/a_b".length() + 1);
		verify(folders).setObject(3, user);
		verify(folders).setObject(4, "home/a_b");
		verify(folders).setObject(5, "home/a\\_b/%");
		verify(ps(FileController.REPATH_FILES)).setObject(5, "home/a\\_b/%");
		InOrder order = inOrder(db.connection);
		order.verify(db.connection).setAutoCommit(false);
		order.verify(db.connection).commit();
		order.verify(db.connection).setAutoCommit(true);
	}

	@Test
	public void renamingAFileRenamesItOnDiskToo() throws Exception {
		when(ps(FileController.FILE_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)), emptyResultSet());
		File big = uploads.file("home", "big.bin");
		FileUtils.writeStringToFile(big, "data", StandardCharsets.UTF_8);

		postJson("rename", "{\"folderPath\":\"home\",\"type\":\"file\",\"oldName\":\"big.bin\",\"newName\":\"new.bin\"}");

		verify(ps(FileController.RENAME_FILE)).setObject(1, "new.bin");
		verify(ps(FileController.RENAME_FILE)).setObject(5, "big.bin");
		assertFalse(big.exists());
		assertTrue(uploads.file("home", "new.bin").isFile());
	}

	@Test
	public void renameChecks() throws Exception {
		// missing
		assertEquals(404, postJson("rename",
				"{\"folderPath\":\"home\",\"type\":\"file\",\"oldName\":\"a\",\"newName\":\"b\"}").getResponse().getStatus());
		// target name taken
		when(ps(FileController.FILE_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)), resultSet(row("1", 1)));
		assertEquals(409, postJson("rename",
				"{\"folderPath\":\"home\",\"type\":\"file\",\"oldName\":\"a\",\"newName\":\"b\"}").getResponse().getStatus());
		// bad input
		assertEquals(400, postJson("rename",
				"{\"folderPath\":\"home\",\"type\":\"file\",\"oldName\":\"a\",\"newName\":\"../b\"}").getResponse().getStatus());
		assertEquals(400, postJson("rename",
				"{\"folderPath\":\"home\",\"type\":\"other\",\"oldName\":\"a\",\"newName\":\"b\"}").getResponse().getStatus());
		verify(ps(FileController.RENAME_FILE), never()).executeUpdate();
	}

	@Test
	public void renameFailureRollsBack() throws Exception {
		when(ps(FileController.FOLDER_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)), emptyResultSet());
		when(ps(FileController.REPATH_FILES).executeUpdate()).thenThrow(new SQLException("down"));

		MvcResult result = postJson("rename", "{\"folderPath\":\"home\",\"type\":\"folder\",\"oldName\":\"a\",\"newName\":\"b\"}");

		assertEquals(500, result.getResponse().getStatus());
		verify(db.connection).rollback();
		verify(db.connection, never()).commit();
	}

	// ------------------------------------------------------------------ remove

	@Test
	public void removesFoldersWithEverythingInsideAndFiles() throws Exception {
		File bigDir = uploads.file("home", "olddir");
		FileUtils.writeStringToFile(new File(bigDir, "big.bin"), "data", StandardCharsets.UTF_8);
		File bigFile = uploads.file("home", "big.bin");
		FileUtils.writeStringToFile(bigFile, "data", StandardCharsets.UTF_8);

		MvcResult result = postJson("remove", "{\"folderPath\":\"home\",\"folders\":[\"olddir\"],\"files\":[\"big.bin\"]}");

		assertEquals(200, result.getResponse().getStatus());
		verify(ps(FileController.DELETE_FOLDER)).setObject(3, "olddir");
		verify(ps(FileController.DELETE_SUBFOLDERS)).setObject(2, "home/olddir");
		verify(ps(FileController.DELETE_SUBFOLDERS)).setObject(3, "home/olddir/%");
		verify(ps(FileController.DELETE_FOLDER_FILES)).setObject(3, "home/olddir/%");
		verify(ps(FileController.DELETE_FILE)).setObject(3, "big.bin");
		verify(db.connection).commit();
		assertFalse(bigDir.exists());
		assertFalse(bigFile.exists());
	}

	@Test
	public void removeRefusesPathsOutsideTheFolder() throws Exception {
		MvcResult result = postJson("remove", "{\"folderPath\":\"home\",\"folders\":[\"..\"],\"files\":[]}");

		assertEquals(400, result.getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}

	// ------------------------------------------------------------------ share

	@Test
	public void sharingAFolderCoversEverythingInside() throws Exception {
		MvcResult result = postJson("share",
				"{\"folderPath\":\"home\",\"shareType\":\"Public\",\"folders\":[\"pics\"],\"files\":[\"a.txt\"]}");

		assertEquals(200, result.getResponse().getStatus());
		verify(ps(FileController.SHARE_FILE)).setObject(1, "Public");
		verify(ps(FileController.SHARE_FILE)).setObject(4, "a.txt");
		verify(ps(FileController.SHARE_FOLDER)).setObject(4, "pics");
		verify(ps(FileController.SHARE_SUBFOLDERS)).setObject(3, "home/pics");
		verify(ps(FileController.SHARE_SUBFOLDERS)).setObject(4, "home/pics/%");
		verify(ps(FileController.SHARE_FOLDER_FILES)).setObject(4, "home/pics/%");
	}

	@Test
	public void onlyKnownShareTypes() throws Exception {
		assertEquals(400, postJson("share", "{\"folderPath\":\"home\",\"shareType\":\"Everyone\",\"files\":[\"a\"]}")
				.getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}

	// ------------------------------------------------------------------ move / copy

	@SuppressWarnings("unchecked")
	private static List<Map<String, Object>> results(MvcResult result) throws Exception {
		return (List<Map<String, Object>>) body(result).get("results");
	}

	@Test
	public void movesFilesAndReportsEachOne() throws Exception {
		when(ps(FileController.FILE_EXISTS).executeQuery()).thenReturn(emptyResultSet(), resultSet(row("1", 1)));
		File big = uploads.file("home", "big.bin");
		FileUtils.writeStringToFile(big, "data", StandardCharsets.UTF_8);

		MvcResult result = postJson("move",
				"{\"folderPath\":\"home\",\"destFolder\":\"home/archive\",\"files\":[\"big.bin\",\"dup.txt\"]}");

		List<Map<String, Object>> results = results(result);
		assertEquals("moved", results.get(0).get("result"));
		assertEquals("exists", results.get(1).get("result"));
		assertEquals("file", results.get(1).get("type"));
		verify(ps(FileController.MOVE_FILE)).setObject(1, "home/archive");
		verify(ps(FileController.MOVE_FILE)).setObject(5, "big.bin");
		verify(ps(FileController.MOVE_FILE), times(1)).executeUpdate();
		assertFalse(big.exists());
		assertTrue(uploads.file("home/archive", "big.bin").isFile());
	}

	@Test
	public void movingAFolderRepathsItsContents() throws Exception {
		MvcResult result = postJson("move", "{\"folderPath\":\"home\",\"destFolder\":\"home/archive\",\"folders\":[\"docs\"]}");

		assertEquals("moved", results(result).get(0).get("result"));
		verify(ps(FileController.MOVE_FOLDER)).setObject(1, "home/archive");
		verify(ps(FileController.MOVE_FOLDER)).setObject(5, "docs");
		verify(ps(FileController.REPATH_SUBFOLDERS)).setObject(1, "home/archive/docs");
		verify(ps(FileController.REPATH_SUBFOLDERS)).setObject(4, "home/docs");
		verify(ps(FileController.REPATH_FILES)).setObject(5, "home/docs/%");
		verify(db.connection).commit();
	}

	@Test
	public void aFolderCannotGoIntoItself() throws Exception {
		MvcResult result = postJson("move", "{\"folderPath\":\"home\",\"destFolder\":\"home/docs/sub\",\"folders\":[\"docs\"]}");

		assertEquals("intoItself", results(result).get(0).get("result"));
		verify(ps(FileController.MOVE_FOLDER), never()).executeUpdate();
	}

	@Test
	public void similarlyNamedFolderIsNotItself() throws Exception {
		MvcResult result = postJson("move", "{\"folderPath\":\"home\",\"destFolder\":\"home/docs2\",\"folders\":[\"docs\"]}");

		assertEquals("moved", results(result).get(0).get("result"));
	}

	@Test
	public void copyingAFolderCopiesItsSubfoldersAndFiles() throws Exception {
		when(ps(FileController.LIST_SUBTREE_FOLDERS).executeQuery()).thenReturn(resultSet(
				row("folder_path", "home/docs", "folder_name", "2024")));
		when(ps(FileController.LIST_SUBTREE_FILES).executeQuery()).thenReturn(resultSet(
				row("folder_path", "home/docs", "file_name", "a.txt"),
				row("folder_path", "home/docs/2024", "file_name", "b.txt")));

		MvcResult result = postJson("copy", "{\"folderPath\":\"home\",\"destFolder\":\"home/backup\",\"folders\":[\"docs\"]}");

		assertEquals("copied", results(result).get(0).get("result"));
		PreparedStatement insertFolder = ps(FileController.INSERT_FOLDER);
		verify(insertFolder).setObject(2, "home/backup");
		verify(insertFolder).setObject(3, "docs");
		verify(insertFolder).setObject(2, "home/backup/docs");
		verify(insertFolder).setObject(3, "2024");
		PreparedStatement copyFile = ps(FileController.COPY_FILE);
		verify(copyFile).setObject(1, "home/backup/docs");
		verify(copyFile).setObject(1, "home/backup/docs/2024");
		verify(copyFile).setObject(4, "home/docs");
		verify(copyFile).setObject(4, "home/docs/2024");
		verify(copyFile, times(2)).executeUpdate();
	}

	@Test
	public void copyingAFileKeepsTheOriginal() throws Exception {
		File big = uploads.file("home", "big.bin");
		FileUtils.writeStringToFile(big, "data", StandardCharsets.UTF_8);

		MvcResult result = postJson("copy", "{\"folderPath\":\"home\",\"destFolder\":\"home/backup\",\"files\":[\"big.bin\"]}");

		assertEquals("copied", results(result).get(0).get("result"));
		verify(ps(FileController.COPY_FILE)).setObject(1, "home/backup");
		verify(ps(FileController.COPY_FILE)).setObject(5, "big.bin");
		assertTrue(big.isFile());
		assertTrue(uploads.file("home/backup", "big.bin").isFile());
	}

	@Test
	public void moveNeedsAValidDestination() throws Exception {
		assertEquals(400, postJson("move", "{\"folderPath\":\"home\",\"destFolder\":\"../x\",\"files\":[\"a\"]}")
				.getResponse().getStatus());
		assertEquals(400, postJson("copy", "{\"folderPath\":\"home\",\"files\":[\"a/b\"],\"destFolder\":\"home/x\"}")
				.getResponse().getStatus());
		verifyNoInteractions(db.dataSource);
	}

	// ------------------------------------------------------------------ share with user

	private PreparedStatement userExists;

	private void otherUserExists(boolean exists) throws SQLException {
		userExists = mock(PreparedStatement.class);
		when(auth.connection.prepareStatement(FileController.USER_EXISTS)).thenReturn(userExists);
		when(userExists.executeQuery()).thenReturn(exists ? resultSet(row("1", 1)) : emptyResultSet());
	}

	@Test
	public void sharingAFolderWithAnotherUserRecordsAGrant() throws Exception {
		otherUserExists(true);
		when(ps(FileController.FOLDER_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)));

		MvcResult result = postJson("grant", "{\"folderPath\":\"home\",\"name\":\"docs\",\"user\":\" bob \"}");

		assertEquals(200, result.getResponse().getStatus());
		verify(userExists).setObject(1, "bob");
		PreparedStatement insert = ps(FileController.INSERT_GRANT);
		verify(insert).setObject(1, user);
		verify(insert).setObject(2, "home/docs");
		verify(insert).setObject(3, "bob");
		verify(insert).setObject(eq(4), any(Timestamp.class));
		verify(insert).executeUpdate();
	}

	@Test
	public void sharingTwiceIsHarmless() throws Exception {
		otherUserExists(true);
		when(ps(FileController.FOLDER_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)));
		when(ps(FileController.GRANT_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)));

		assertEquals(200, postJson("grant", "{\"folderPath\":\"home\",\"name\":\"docs\",\"user\":\"bob\"}").getResponse().getStatus());
		verify(ps(FileController.INSERT_GRANT), never()).executeUpdate();
	}

	@Test
	public void sharingChecksTheUserAndTheFolder() throws Exception {
		otherUserExists(false);
		MvcResult noUser = postJson("grant", "{\"folderPath\":\"home\",\"name\":\"docs\",\"user\":\"nobody\"}");
		assertEquals(404, noUser.getResponse().getStatus());
		assertEquals("There is no user called nobody", body(noUser).get("error"));

		MvcResult self = postJson("grant", "{\"folderPath\":\"home\",\"name\":\"docs\",\"user\":\"" + user + "\"}");
		assertEquals(400, self.getResponse().getStatus());
		assertEquals("This is your own folder", body(self).get("error"));

		assertEquals(400, postJson("grant", "{\"folderPath\":\"home\",\"name\":\"docs\",\"user\":\"  \"}").getResponse().getStatus());
		assertEquals(400, postJson("grant", "{\"folderPath\":\"home\",\"name\":\"..\",\"user\":\"bob\"}").getResponse().getStatus());

		otherUserExists(true);
		MvcResult noFolder = postJson("grant", "{\"folderPath\":\"home\",\"name\":\"gone\",\"user\":\"bob\"}");
		assertEquals(404, noFolder.getResponse().getStatus());
		verify(ps(FileController.INSERT_GRANT), never()).executeUpdate();
	}

	@Test
	@SuppressWarnings("unchecked")
	public void listsWhoAFolderIsSharedWith() throws Exception {
		when(ps(FileController.LIST_GRANTS).executeQuery()).thenReturn(resultSet(
				row("shared_with", "bob", "share_date", Timestamp.valueOf("2026-12-01 10:00:00"))));

		MvcResult result = mvc.perform(as(get("/files/grants")).param("folderpath", "home").param("name", "docs")).andReturn();

		List<Map<String, Object>> grants = (List<Map<String, Object>>) body(result).get("grants");
		assertEquals("bob", grants.get(0).get("user"));
		assertEquals("2026-12-01T10:00:00", grants.get(0).get("date"));
		verify(ps(FileController.LIST_GRANTS)).setObject(2, "home/docs");
	}

	@Test
	public void stoppingASharingDeletesTheGrant() throws Exception {
		assertEquals(200, postJson("revoke", "{\"folderPath\":\"home\",\"name\":\"docs\",\"user\":\"bob\"}").getResponse().getStatus());

		verify(ps(FileController.DELETE_GRANT)).setObject(1, user);
		verify(ps(FileController.DELETE_GRANT)).setObject(2, "home/docs");
		verify(ps(FileController.DELETE_GRANT)).setObject(3, "bob");
	}

	@Test
	@SuppressWarnings("unchecked")
	public void theListShowsHowManyPeopleEachFolderIsSharedWith() throws Exception {
		when(ps(FileController.LIST_FOLDERS).executeQuery()).thenReturn(resultSet(
				row("folder_name", "docs", "folder_share", "No", "modify_date", null),
				row("folder_name", "pics", "folder_share", "No", "modify_date", null)));
		when(ps(FileController.COUNT_GRANTS).executeQuery()).thenReturn(resultSet(
				row("folder_path", "home/docs", "shares", 2), row("folder_path", "home/docs/inner", "shares", 5)));

		Map<String, Object> json = body(mvc.perform(as(get("/files/list"))).andReturn());

		List<Map<String, Object>> folders = (List<Map<String, Object>>) json.get("folders");
		assertEquals(2.0, folders.get(0).get("sharedWith"));
		assertEquals("a grant deeper inside does not count", 0.0, folders.get(1).get("sharedWith"));
		verify(ps(FileController.COUNT_GRANTS)).setString(2, "home/%");
	}

	@Test
	public void grantsFollowRenamedAndMovedFoldersAndGoWithDeletedOnes() throws Exception {
		when(ps(FileController.FOLDER_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)), emptyResultSet());
		postJson("rename", "{\"folderPath\":\"home\",\"type\":\"folder\",\"oldName\":\"docs\",\"newName\":\"papers\"}");
		verify(ps(FileController.REPATH_GRANTS)).setObject(1, "home/papers");
		verify(ps(FileController.REPATH_GRANTS)).setObject(3, user);
		verify(ps(FileController.REPATH_GRANTS)).setObject(4, "home/docs");
		verify(ps(FileController.REPATH_GRANTS)).setObject(5, "home/docs/%");

		postJson("move", "{\"folderPath\":\"home\",\"destFolder\":\"home/archive\",\"folders\":[\"papers\"]}");
		verify(ps(FileController.REPATH_GRANTS)).setObject(1, "home/archive/papers");

		postJson("remove", "{\"folderPath\":\"home\",\"folders\":[\"old\"],\"files\":[]}");
		verify(ps(FileController.DELETE_GRANTS_INSIDE)).setObject(1, user);
		verify(ps(FileController.DELETE_GRANTS_INSIDE)).setObject(2, "home/old");
		verify(ps(FileController.DELETE_GRANTS_INSIDE)).setObject(3, "home/old/%");
	}

	// ------------------------------------------------------------------ helpers

	@Test
	public void likePatternsEscapeWildcards() {
		assertEquals("home/a\\%b\\_c\\\\d/%", FileController.likeInside("home/a%b_c\\d"));
	}

	@Test
	public void valuesNeverGoIntoTheSqlText() throws Exception {
		postJson("folder", "{\"folderPath\":\"home\",\"name\":\"x\\\" or \\\"1\\\"=\\\"1\"}");

		verify(db.connection, never()).createStatement();
		verify(db.connection, never()).prepareStatement(org.mockito.ArgumentMatchers.contains("1\"=\""));
		verify(db.connection, never()).prepareStatement(anyString(), org.mockito.ArgumentMatchers.anyInt());
	}

	// ----- sharing a folder with a group of friends -----

	@Test
	public void aFolderIsSharedWithAGroupOfYoursOnly() throws Exception {
		FriendGroups groups = mock(FriendGroups.class);
		org.springframework.test.util.ReflectionTestUtils.setField(controller, "groups", groups);
		when(groups.nameOf(user, 5)).thenReturn("Family");
		when(ps(FileController.FOLDER_EXISTS).executeQuery()).thenReturn(resultSet(row("1", 1)));

		MvcResult shared = postJson("grant", "{\"folderPath\":\"home\",\"name\":\"docs\",\"group\":5}");
		MvcResult notMine = postJson("grant", "{\"folderPath\":\"home\",\"name\":\"docs\",\"group\":6}");
		postJson("revoke", "{\"folderPath\":\"home\",\"name\":\"docs\",\"group\":5}");

		assertEquals(200, shared.getResponse().getStatus());
		verify(ps(FileController.INSERT_GROUP_GRANT)).setObject(2, "home/docs");
		verify(ps(FileController.INSERT_GROUP_GRANT)).setObject(3, 5L);
		assertEquals(404, notMine.getResponse().getStatus());
		verify(ps(FileController.DELETE_GROUP_GRANT)).setObject(3, 5L);
		verify(ps(FileController.DELETE_GRANT), never()).executeUpdate();
	}
}
