package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class ShareTest {

	private JdbcMocks db;
	private MockHttpServletRequest request;
	private MockHttpServletResponse response;

	@Before
	public void setUp() {
		db = new JdbcMocks();
		// Share looks its DataSource up through JNDI in init(); inject it directly instead.
		ReflectionTestUtils.setField(Share.class, "ds", db.dataSource);
		request = new MockHttpServletRequest("GET", "/share.do");
		request.setRemoteUser("alice");
		request.addParameter("folderpath", "home/docs");
		request.addParameter("sharetype", "Public");
		response = new MockHttpServletResponse();
	}

	@After
	public void tearDown() {
		ReflectionTestUtils.setField(Share.class, "ds", null);
	}

	@Test
	public void sharingFilesUpdatesEachFile() throws Exception {
		request.addParameter("sharefile", "a.txt", "b.txt");

		new Share().doGet(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement, times(2)).executeUpdate(sql.capture());
		assertEquals("update user_file set file_share=\"Public\" where user_name=\"alice\" and folder_path=\"home/docs\""
				+ " and file_name=\"a.txt\"", sql.getAllValues().get(0));
		assertEquals("update user_file set file_share=\"Public\" where user_name=\"alice\" and folder_path=\"home/docs\""
				+ " and file_name=\"b.txt\"", sql.getAllValues().get(1));
		assertEquals("succeed", response.getContentAsString());
		verify(db.connection).close();
	}

	@Test
	public void sharingAFolderUpdatesTheFolderItsSubfoldersAndTheirFiles() throws Exception {
		request.addParameter("sharefolder", "photos");

		new Share().doGet(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement, times(3)).executeUpdate(sql.capture());
		List<String> updates = sql.getAllValues();
		assertEquals("update user_folder set folder_share=\"Public\" where user_name=\"alice\" and folder_path=\"home/docs\""
				+ " and folder_name=\"photos\"", updates.get(0));
		assertEquals("update user_folder set folder_share=\"Public\" where user_name=\"alice\" and"
				+ " (folder_path=\"home/docs/photos\" or folder_path like \"home/docs/photos/%\")", updates.get(1));
		assertEquals("update user_file set file_share=\"Public\" where user_name=\"alice\" and"
				+ " (folder_path=\"home/docs/photos\" or folder_path like \"home/docs/photos/%\")", updates.get(2));
	}

	@Test
	public void folderPathDefaultsToHome() throws Exception {
		request.removeParameter("folderpath");
		request.addParameter("sharefile", "a.txt");

		new Share().doGet(request, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.statement).executeUpdate(sql.capture());
		assertEquals(true, sql.getValue().contains("folder_path=\"home\""));
	}

	@Test
	public void databaseErrorWritesNothingAndClosesConnection() throws Exception {
		request.addParameter("sharefile", "a.txt");
		when(db.statement.executeUpdate(anyString())).thenThrow(new SQLException("down"));

		new Share().doGet(request, response);

		assertEquals("", response.getContentAsString());
		verify(db.statement).close();
		verify(db.connection).close();
	}

	@Test
	public void nothingSelectedStillSucceedsWithoutUpdates() throws Exception {
		new Share().doGet(request, response);

		verify(db.statement, never()).executeUpdate(anyString());
		assertEquals("succeed", response.getContentAsString());
	}
}
