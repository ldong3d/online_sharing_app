package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class PublicDownloadTest {

	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;

	@Before
	public void setUp() throws SQLException {
		db = new JdbcMocks();
		ReflectionTestUtils.setField(PublicDownload.class, "ds", db.dataSource);
		when(db.statement.executeQuery(anyString())).thenReturn(emptyResultSet());
		request = new MockHttpServletRequest("GET", "/publicdownload.do");
		// public downloads take the owner from the session, not from the login
		request.getSession().setAttribute("user", "alice");
		request.addParameter("folderpath", "home/shared");
		response = new MockHttpServletResponse();
	}

	@After
	public void tearDown() {
		ReflectionTestUtils.setField(PublicDownload.class, "ds", null);
	}

	@Test
	public void onlyPublicFilesOfTheSessionUserAreQueried() throws Exception {
		request.addParameter("file", "a.txt");
		when(db.statement.executeQuery(contains("file_name=\"a.txt\"")))
				.thenReturn(resultSet(row("file_size", 5, "file", "hello".getBytes(StandardCharsets.UTF_8))));

		new PublicDownload().doGet(request, response);

		verify(db.statement).executeQuery("select file_size,file from user_file where user_name=\"alice\""
				+ " and file_share=\"Public\" and folder_path=\"home/shared\"and file_name=\"a.txt\"");
		Map<String, String> zip = ZipContents.read(response.getContentAsByteArray());
		assertEquals("hello", zip.get("a.txt"));
		verify(db.connection).close();
	}

	@Test
	public void zipsPublicFolders() throws Exception {
		request.addParameter("folder", "pics");
		when(db.statement.executeQuery(contains("folder_path like \"home/shared/pics/%\""))).thenReturn(resultSet(
				row("folder_path", "home/shared/pics", "file_name", "1.txt", "file_size", 3, "file",
						"one".getBytes(StandardCharsets.UTF_8))));

		new PublicDownload().doGet(request, response);

		assertEquals("one", ZipContents.read(response.getContentAsByteArray()).get("pics/1.txt"));
	}

	@Test
	public void zipIsNamedAfterTheFolder() throws Exception {
		request.addHeader("user-agent", "Mozilla/5.0");

		new PublicDownload().doGet(request, response);

		assertEquals("attachment; filename=\"shared.zip\"", response.getHeader("Content-Disposition"));
	}
}
