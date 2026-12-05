package mypackage.controller;

import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;

public class UploadControllerTest {

	private UploadController controller;
	private JdbcMocks db;
	private MockHttpServletRequest request;

	@Before
	public void setUp() throws SQLException {
		controller = new UploadController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		when(db.statement.executeQuery(anyString())).thenReturn(resultSet(
				row("folder_path", "home", "folder_name", "docs"),
				row("folder_path", "home/docs", "folder_name", "2024"),
				row("folder_path", "home", "folder_name", "pics")));
		request = new MockHttpServletRequest("GET", "/upload");
		request.setRemoteUser("alice");
	}

	private static ArrayList<Map<String, String>> folders(String... pathAndName) {
		ArrayList<Map<String, String>> rows = new ArrayList<Map<String, String>>();
		for (int i = 0; i < pathAndName.length; i += 2) {
			Map<String, String> folder = new java.util.HashMap<String, String>();
			folder.put("folder_path", pathAndName[i]);
			folder.put("folder_name", pathAndName[i + 1]);
			rows.add(folder);
		}
		return rows;
	}

	// ----- GET /upload -----

	@Test
	public void uploadPageListsTheUsersFolderTree() throws Exception {
		ExtendedModelMap model = new ExtendedModelMap();

		assertEquals("upload", controller.getUploadPage(request, model));

		verify(db.statement).executeQuery("select folder_path,folder_name from user_folder where user_name=\"alice\"");
		String tree = (String) model.get("folderList");
		assertTrue(tree.startsWith("<ul class=\"filetree\" id=\"home\"><li><span class=\"folder\"><a class=\"selected\""
				+ " href=\"upload.do?folderpath=home\">Root Folder</a></span>"));
		assertTrue(tree.contains("href=\"upload.do?folderpath=home/docs\">docs</a>"));
		assertTrue(tree.contains("href=\"upload.do?folderpath=home/docs/2024\">2024</a>"));
		assertTrue(tree.contains("href=\"upload.do?folderpath=home/pics\">pics</a>"));
		assertTrue("docs comes before its child 2024", tree.indexOf(">docs<") < tree.indexOf(">2024<"));
		assertEquals("en", model.get("lang"));
	}

	@Test
	public void selectedFolderIsHighlightedAndItsParentsAreOpen() throws Exception {
		request.addParameter("folderpath", "home/docs/2024");
		ExtendedModelMap model = new ExtendedModelMap();

		controller.getUploadPage(request, model);

		String tree = (String) model.get("folderList");
		assertTrue(tree.contains("<a class=\"selected\" href=\"upload.do?folderpath=home/docs/2024\">"));
		assertTrue("root is not selected", tree.contains("<a  href=\"upload.do?folderpath=home\">"));
		assertTrue("ancestor stays open", tree.contains("<ul><li ><span class=\"folder\"><a href=\"upload.do?folderpath=home/docs\">"));
		assertTrue("unrelated folder is closed", tree.contains("<li class=\"closed\"><span class=\"folder\"><a href=\"upload.do?folderpath=home/pics\">"));
	}

	@Test
	public void chineseLanguageIsRememberedInSession() throws Exception {
		request.addParameter("lang", "ch");
		ExtendedModelMap model = new ExtendedModelMap();

		controller.getUploadPage(request, model);

		assertEquals("ch", model.get("lang"));
		assertEquals("ch", request.getSession().getAttribute("lang"));
		assertTrue(((String) model.get("folderList")).contains(">根目录</a>"));
	}

	@Test
	public void languageFallsBackToSessionValue() throws Exception {
		request.getSession().setAttribute("lang", "ch");
		ExtendedModelMap model = new ExtendedModelMap();

		controller.getUploadPage(request, model);

		assertEquals("ch", model.get("lang"));
	}

	@Test
	public void getChildFoldersReturnsDirectChildrenOnly() {
		ArrayList<Map<String, String>> all = folders("home", "docs", "home/docs", "2024", "home", "pics");

		assertEquals(Arrays.asList("docs", "pics"), names(controller.getChildFolders("", "home", all)));
		assertEquals(Arrays.asList("2024"), names(controller.getChildFolders("home", "docs", all)));
		assertEquals(0, controller.getChildFolders("home/docs", "2024", all).size());
	}

	@Test
	public void createFolderListClosesLeafFolders() {
		String html = controller.createFolderList("", "home", folders(), "home", "");

		assertEquals("</li></ul>", html);
	}

	private static java.util.List<String> names(ArrayList<Map<String, String>> folders) {
		java.util.List<String> names = new ArrayList<String>();
		for (Map<String, String> f : folders) {
			names.add(f.get("folder_name"));
		}
		return names;
	}

	// ----- POST /upload -----

	@Test
	public void smallUploadIsStoredInTheDatabase() throws Exception {
		MockHttpServletRequest post = new MockHttpServletRequest("POST", "/upload");
		post.setRemoteUser("alice");
		post.addParameter("folderpath", "home/docs");
		post.addHeader("X-File-Name", "note.txt");
		MockHttpServletResponse response = new MockHttpServletResponse();
		byte[] data = "hello".getBytes(StandardCharsets.UTF_8);

		controller.doUploadPost(data, post, response);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.connection).prepareStatement(sql.capture());
		assertTrue(sql.getValue().startsWith("insert into user_file set user_name=\"alice\", folder_path=\"home/docs\","
				+ " file_name=\"note.txt\",file_size=\"5\",modify_date=\""));
		verify(db.preparedStatement).setBytes(1, data);
		verify(db.preparedStatement).execute();
		verify(db.connection).setAutoCommit(false);
		verify(db.connection).commit();
		assertEquals(200, response.getStatus());
		assertEquals("{success:true}", response.getContentAsString().trim());
		assertEquals("application/json;charset=UTF-8", response.getContentType().replace(" ", ""));
	}

	@Test
	public void uploadDefaultsToHomeFolder() throws Exception {
		MockHttpServletRequest post = new MockHttpServletRequest("POST", "/upload");
		post.setRemoteUser("alice");
		post.addHeader("X-File-Name", "note.txt");

		controller.doUploadPost(new byte[] { 1 }, post, new MockHttpServletResponse());

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(db.connection).prepareStatement(sql.capture());
		assertTrue(sql.getValue().contains("folder_path=\"home\""));
	}

	@Test
	public void databaseFailureReturnsBadRequest() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("duplicate"));
		MockHttpServletRequest post = new MockHttpServletRequest("POST", "/upload");
		post.setRemoteUser("alice");
		post.addHeader("X-File-Name", "note.txt");
		MockHttpServletResponse response = new MockHttpServletResponse();

		controller.doUploadPost(new byte[] { 1 }, post, response);

		assertEquals(400, response.getStatus());
		assertEquals("{upload:failed}", response.getContentAsString().trim());
	}
}
