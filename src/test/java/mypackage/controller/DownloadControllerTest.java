package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;

import org.apache.commons.io.FileUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class DownloadControllerTest {

	private DownloadController controller;
	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;
	private PreparedStatement getFile;
	private PreparedStatement listFolder;
	private final UploadDirFixture uploads = new UploadDirFixture();

	@Before
	public void setUp() throws SQLException {
		controller = new DownloadController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		getFile = mock(PreparedStatement.class);
		listFolder = mock(PreparedStatement.class);
		when(db.connection.prepareStatement(DownloadController.GET_FILE)).thenReturn(getFile);
		when(db.connection.prepareStatement(DownloadController.LIST_SUBTREE_FILES)).thenReturn(listFolder);
		when(getFile.executeQuery()).thenReturn(emptyResultSet());
		when(listFolder.executeQuery()).thenReturn(emptyResultSet());
		request = new MockHttpServletRequest("GET", "/download.do");
		request.setRemoteUser("alice");
		request.addParameter("folderpath", "home/docs");
		response = new MockHttpServletResponse();
	}

	@After
	public void removeTestFiles() throws Exception {
		uploads.cleanUp();
	}

	private static byte[] bytes(String s) {
		return s.getBytes(StandardCharsets.UTF_8);
	}

	@Test
	public void zipsSelectedFilesFromTheDatabase() throws Exception {
		request.addParameter("file", "a.txt", "b.txt");
		when(getFile.executeQuery()).thenReturn(resultSet(row("file_size", 5, "file", bytes("hello"))),
				resultSet(row("file_size", 5, "file", bytes("world"))));

		controller.doGet(request, response);

		Map<String, String> zip = ZipContents.read(response.getContentAsByteArray());
		assertEquals(2, zip.size());
		assertEquals("hello", zip.get("a.txt"));
		assertEquals("world", zip.get("b.txt"));
		assertEquals("application/zip", response.getContentType());
		verify(getFile, org.mockito.Mockito.times(2)).setObject(1, "alice");
		verify(getFile, org.mockito.Mockito.times(2)).setObject(2, "home/docs");
		verify(getFile).setObject(3, "a.txt");
		verify(getFile).setObject(3, "b.txt");
	}

	@Test
	public void zipsSelectedFoldersKeepingRelativePaths() throws Exception {
		request.addParameter("folder", "photos");
		when(listFolder.executeQuery()).thenReturn(resultSet(
				row("folder_path", "home/docs/photos", "file_name", "1.txt", "file_size", 3, "file", bytes("one")),
				row("folder_path", "home/docs/photos/2024", "file_name", "2.txt", "file_size", 3, "file", bytes("two"))));

		controller.doGet(request, response);

		Map<String, String> zip = ZipContents.read(response.getContentAsByteArray());
		assertEquals("one", zip.get("photos/1.txt"));
		assertEquals("two", zip.get("photos/2024/2.txt"));
		verify(listFolder).setObject(2, "home/docs/photos");
		verify(listFolder).setObject(3, "home/docs/photos/%");
	}

	@Test
	public void zipIsNamedAfterTheCurrentFolder() throws Exception {
		controller.doGet(request, response);

		assertEquals("attachment; filename=\"docs.zip\"; filename*=UTF-8''docs.zip", response.getHeader("Content-Disposition"));
	}

	@Test
	public void zipIsNamedHomeAtTheRootFolder() throws Exception {
		request.setParameter("folderpath", "");

		controller.doGet(request, response);

		assertTrue(response.getHeader("Content-Disposition").contains("home.zip"));
	}

	@Test
	public void nonAsciiFolderNamesAreEncodedInTheZipName() throws Exception {
		request.setParameter("folderpath", "home/照片");

		controller.doGet(request, response);

		assertEquals("attachment; filename=\"%E7%85%A7%E7%89%87.zip\"; filename*=UTF-8''%E7%85%A7%E7%89%87.zip",
				response.getHeader("Content-Disposition"));
	}

	@Test
	public void nothingSelectedReturnsEmptyZipWithoutDatabase() throws Exception {
		controller.doGet(request, response);

		assertEquals(0, ZipContents.read(response.getContentAsByteArray()).size());
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void chineseFileNamesSurviveInTheZip() throws Exception {
		request.addParameter("file", "照片.txt");
		when(getFile.executeQuery()).thenReturn(resultSet(row("file_size", 2, "file", bytes("hi"))));

		controller.doGet(request, response);

		assertEquals("hi", ZipContents.read(response.getContentAsByteArray()).get("照片.txt"));
	}

	@Test
	public void filesOf20MbAndOverAreReadFromDisk() throws Exception {
		request.setRemoteUser(uploads.user);
		request.setParameter("folderpath", "home");
		request.addParameter("file", "big.bin");
		File onDisk = uploads.file("home", "big.bin");
		FileUtils.writeStringToFile(onDisk, "stored on disk", StandardCharsets.UTF_8);
		// the database row only holds the size; the content lives on disk
		when(getFile.executeQuery()).thenReturn(resultSet(row("file_size", 20000000, "file", bytes("c:/path/in/db"))));

		controller.doGet(request, response);

		assertEquals("stored on disk", ZipContents.read(response.getContentAsByteArray()).get("big.bin"));
	}

	@Test
	public void namesWithPathsAreRejected() throws Exception {
		request.addParameter("folder", "..");

		controller.doGet(request, response);

		assertEquals(400, response.getStatus());
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void closesConnectionWhenDatabaseFails() throws Exception {
		request.addParameter("file", "a.txt");
		when(getFile.executeQuery()).thenThrow(new SQLException("down"));

		controller.doGet(request, response);

		verify(db.connection).close();
		assertEquals("the zip is still complete", 0, ZipContents.read(response.getContentAsByteArray()).size());
	}
}
