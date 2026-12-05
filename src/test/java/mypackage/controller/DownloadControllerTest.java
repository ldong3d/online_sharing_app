package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;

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

	@Before
	public void setUp() throws SQLException {
		controller = new DownloadController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		when(db.statement.executeQuery(anyString())).thenReturn(emptyResultSet());
		request = new MockHttpServletRequest("GET", "/download.do");
		request.setRemoteUser("alice");
		request.addParameter("folderpath", "home/docs");
		response = new MockHttpServletResponse();
	}

	private static byte[] bytes(String s) {
		return s.getBytes(StandardCharsets.UTF_8);
	}

	@Test
	public void zipsSelectedFilesFromTheDatabase() throws Exception {
		request.addParameter("file", "a.txt", "b.txt");
		when(db.statement.executeQuery(contains("file_name=\"a.txt\"")))
				.thenReturn(resultSet(row("file_size", 5, "file", bytes("hello"))));
		when(db.statement.executeQuery(contains("file_name=\"b.txt\"")))
				.thenReturn(resultSet(row("file_size", 5, "file", bytes("world"))));

		controller.doGet(request, response);

		Map<String, String> zip = ZipContents.read(response.getContentAsByteArray());
		assertEquals(2, zip.size());
		assertEquals("hello", zip.get("a.txt"));
		assertEquals("world", zip.get("b.txt"));
		assertEquals("application/zip", response.getContentType());
		verify(db.statement).executeQuery(
				"select file_size,file from user_file where user_name=\"alice\" and folder_path=\"home/docs\"and file_name=\"a.txt\"");
	}

	@Test
	public void zipsSelectedFoldersKeepingRelativePaths() throws Exception {
		request.addParameter("folder", "photos");
		when(db.statement.executeQuery(contains("folder_path=\"home/docs/photos\""))).thenReturn(resultSet(
				row("folder_path", "home/docs/photos", "file_name", "1.txt", "file_size", 3, "file", bytes("one")),
				row("folder_path", "home/docs/photos/2024", "file_name", "2.txt", "file_size", 3, "file", bytes("two"))));

		controller.doGet(request, response);

		Map<String, String> zip = ZipContents.read(response.getContentAsByteArray());
		assertEquals("one", zip.get("photos/1.txt"));
		assertEquals("two", zip.get("photos/2024/2.txt"));
	}

	@Test
	public void zipIsNamedAfterTheCurrentFolder() throws Exception {
		request.addHeader("user-agent", "Mozilla/5.0 (X11)");

		controller.doGet(request, response);

		assertEquals("attachment; filename=\"docs.zip\"", response.getHeader("Content-Disposition"));
	}

	@Test
	public void zipIsNamedHomeAtTheRootFolder() throws Exception {
		request.setParameter("folderpath", "");

		controller.doGet(request, response);

		assertTrue(response.getHeader("Content-Disposition").contains("home.zip"));
	}

	@Test
	public void nothingSelectedReturnsEmptyZipWithoutDatabase() throws Exception {
		controller.doGet(request, response);

		assertEquals(0, ZipContents.read(response.getContentAsByteArray()).size());
		verifyNoInteractions(db.dataSource);
	}
}
