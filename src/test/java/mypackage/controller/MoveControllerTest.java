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

public class MoveControllerTest {

	/** Random, so the file-copy/move code can never find real files under c:/mywebdb/upload. */
	private static final String USER = "unittest-" + java.util.UUID.randomUUID();

	private MoveController controller;
	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;


	/** The "is it already in the destination folder?" queries; they must look in the destination. */
	private static String fileCheck(String file) {
		return "select file_size,file_name from user_file where user_name=\"" + USER + "\" and folder_path=\"home/archive\"and file_name=\"" + file + "\"";
	}

	private static String folderCheck(String folder) {
		return "select folder_name from user_folder where user_name=\"" + USER + "\" and folder_path=\"home/archive\"and folder_name=\"" + folder + "\"";
	}

	@Before
	public void setUp() throws SQLException {
		controller = new MoveController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		when(db.statement.executeQuery(anyString())).thenReturn(emptyResultSet());
		request = new MockHttpServletRequest("GET", "/move.do");
		request.setRemoteUser(USER);
		request.addParameter("folderpath", "home");
		request.addParameter("destfolder", "home/archive");
		response = new MockHttpServletResponse();
	}

	@Test
	public void movesFileToDestinationFolder() throws Exception {
		request.addParameter("movefile", "a.txt");

		controller.doGet(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement).executeUpdate(sql.capture());
		assertTrue(sql.getValue().startsWith("update user_file set folder_path=\"home/archive\", modify_date="));
		assertTrue(sql.getValue().endsWith("where user_name=\"" + USER + "\" and folder_path=\"home\" and file_name=\"a.txt\""));
		assertEquals("File: a.txt moved! </br>", response.getContentAsString());
		verify(db.statement).executeQuery(fileCheck("a.txt"));
	}

	@Test
	public void doesNotOverwriteFileAlreadyInDestination() throws Exception {
		request.addParameter("movefile", "a.txt");
		when(db.statement.executeQuery(fileCheck("a.txt"))).thenReturn(resultSet(row("file_name", "a.txt")));

		controller.doGet(request, response);

		verify(db.statement, never()).executeUpdate(anyString());
		assertEquals("File: a.txt already exist in dest folder! </br>", response.getContentAsString());
	}

	@Test
	public void movesFolderWithItsSubfoldersAndFiles() throws Exception {
		request.addParameter("movefolder", "docs");

		controller.doGet(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement, times(3)).executeUpdate(sql.capture());
		List<String> updates = sql.getAllValues();
		assertEquals("update user_folder set folder_path=\"home/archive\" where user_name=\"" + USER + "\" and folder_path=\"home\""
				+ " and folder_name=\"docs\"", updates.get(0));
		assertTrue(updates.get(1).startsWith("update user_folder set folder_path=insert(folder_path,1,character_length(\"home\"),\"home/archive\")"));
		assertTrue(updates.get(1).endsWith("(folder_path=\"home/docs\" or folder_path like \"home/docs/%\")"));
		assertTrue(updates.get(2).startsWith("update user_file set folder_path=insert(folder_path,1,character_length(\"home\"),\"home/archive\")"));
		assertEquals("Folder: docs moved! </br>", response.getContentAsString());
		verify(db.statement).executeQuery(folderCheck("docs"));
	}

	@Test
	public void refusesToMoveFolderIntoItself() throws Exception {
		request.setParameter("destfolder", "home/docs/sub");
		request.addParameter("movefolder", "docs");

		controller.doGet(request, response);

		verify(db.statement, never()).executeUpdate(anyString());
		assertEquals("Folder: docs can not be moved to subfolder! </br>", response.getContentAsString());
	}

	@Test
	public void doesNotOverwriteFolderAlreadyInDestination() throws Exception {
		request.addParameter("movefolder", "docs");
		when(db.statement.executeQuery(folderCheck("docs"))).thenReturn(resultSet(row("folder_name", "docs")));

		controller.doGet(request, response);

		verify(db.statement, never()).executeUpdate(anyString());
		assertEquals("Folder: docs already exist in dest folder! </br>", response.getContentAsString());
	}

	@Test
	public void closesConnectionWhenDatabaseFails() throws Exception {
		request.addParameter("movefile", "a.txt");
		when(db.statement.executeQuery(anyString())).thenThrow(new SQLException("down"));

		controller.doGet(request, response);

		verify(db.connection).close();
		assertEquals("", response.getContentAsString());
	}
}
