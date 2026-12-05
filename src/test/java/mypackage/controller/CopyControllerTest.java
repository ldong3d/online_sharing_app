package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class CopyControllerTest {

	/** Random, so the file-copy/move code can never find real files under c:/mywebdb/upload. */
	private static final String USER = "unittest-" + java.util.UUID.randomUUID();

	private CopyController controller;
	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;


	/** The "is it already in the destination folder?" queries; they must look in the destination. */
	private static String fileCheck(String file) {
		return "select file_size,file_name from user_file where user_name=\"" + USER + "\" and folder_path=\"home/backup\"and file_name=\"" + file + "\"";
	}

	private static String folderCheck(String folder) {
		return "select folder_name from user_folder where user_name=\"" + USER + "\" and folder_path=\"home/backup\"and folder_name=\"" + folder + "\"";
	}

	@Before
	public void setUp() throws SQLException {
		controller = new CopyController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		when(db.statement.executeQuery(anyString())).thenReturn(emptyResultSet());
		request = new MockHttpServletRequest("GET", "/copy.do");
		request.setRemoteUser(USER);
		request.addParameter("folderpath", "home");
		request.addParameter("destfolder", "home/backup");
		response = new MockHttpServletResponse();
	}

	@Test
	public void copiesFileRowIntoDestinationFolder() throws Exception {
		request.addParameter("copyfile", "a.txt");

		controller.doGet(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement).executeUpdate(sql.capture());
		assertTrue(sql.getValue().startsWith("insert into user_file (user_name,folder_path,file_name,file_size,modify_date,"
				+ "file,file_small,file_big) select user_name,\"home/backup\",file_name"));
		assertTrue(sql.getValue().endsWith("where user_name=\"" + USER + "\" and folder_path=\"home\" and file_name=\"a.txt\""));
		assertEquals("File: a.txt copyed! </br>", response.getContentAsString());
		verify(db.statement).executeQuery(fileCheck("a.txt"));
	}

	@Test
	public void reportsInChineseWhenSessionLanguageIsChinese() throws Exception {
		request.getSession().setAttribute("lang", "ch");
		request.addParameter("copyfile", "a.txt");

		controller.doGet(request, response);

		assertEquals("文件: a.txt 复制成功! </br>", response.getContentAsString());
	}

	@Test
	public void doesNotOverwriteFileAlreadyInDestination() throws Exception {
		request.addParameter("copyfile", "a.txt");
		when(db.statement.executeQuery(fileCheck("a.txt"))).thenReturn(resultSet(row("file_name", "a.txt")));

		controller.doGet(request, response);

		verify(db.statement, never()).executeUpdate(anyString());
		assertEquals("File: a.txt already exist in dest folder! </br>", response.getContentAsString());
	}

	@Test
	public void copiesFolderWithSubfoldersAndFiles() throws Exception {
		request.addParameter("copyfolder", "docs");
		when(db.statement.executeQuery(contains("select folder_name from user_folder"))).thenReturn(emptyResultSet());
		when(db.statement.executeQuery(contains("select folder_path,folder_name from user_folder")))
				.thenReturn(resultSet(row("folder_path", "home/docs", "folder_name", "2024")));
		when(db.statement.executeQuery(contains("select folder_path,file_name from user_file")))
				.thenReturn(resultSet(row("folder_path", "home/docs", "file_name", "a.txt"),
						row("folder_path", "home/docs/2024", "file_name", "b.txt")));

		controller.doGet(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement, times(4)).executeUpdate(sql.capture());
		List<String> updates = sql.getAllValues();
		assertEquals("insert into user_folder(user_name,folder_path,folder_name) values(\"" + USER + "\",\"home/backup\",\"docs\")",
				updates.get(0));
		assertEquals("insert into user_folder(user_name,folder_path,folder_name) values(\"" + USER + "\",\"home/backup/docs\",\"2024\")",
				updates.get(1));
		assertTrue(updates.get(2).contains("select user_name,\"home/backup/docs\",file_name"));
		assertTrue(updates.get(2).endsWith("folder_path=\"home/docs\" and file_name=\"a.txt\""));
		assertTrue(updates.get(3).contains("select user_name,\"home/backup/docs/2024\",file_name"));
		assertTrue(updates.get(3).endsWith("folder_path=\"home/docs/2024\" and file_name=\"b.txt\""));
		assertEquals("Folder: docs copyed! </br>", response.getContentAsString());
		verify(db.statement).executeQuery(folderCheck("docs"));
	}

	@Test
	public void refusesToCopyFolderIntoItself() throws Exception {
		request.setParameter("destfolder", "home/docs");
		request.addParameter("copyfolder", "docs");

		controller.doGet(request, response);

		verify(db.statement, never()).executeUpdate(anyString());
		assertEquals("Folder: docs can not be copyed to subfolder! </br>", response.getContentAsString());
	}

	@Test
	public void doesNotOverwriteFolderAlreadyInDestination() throws Exception {
		request.addParameter("copyfolder", "docs");
		when(db.statement.executeQuery(folderCheck("docs"))).thenReturn(resultSet(row("folder_name", "docs")));

		controller.doGet(request, response);

		verify(db.statement, never()).executeUpdate(anyString());
		assertEquals("Folder: docs already exist in dest folder! </br>", response.getContentAsString());
	}

	@Test
	public void closesConnectionWhenDatabaseFails() throws Exception {
		request.addParameter("copyfile", "a.txt");
		when(db.statement.executeQuery(anyString())).thenThrow(new SQLException("down"));

		controller.doGet(request, response);

		verify(db.connection).close();
	}
}
