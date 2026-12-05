package mypackage.controller;

import static mypackage.controller.JdbcMocks.emptyResultSet;
import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Map;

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

public class ViewThumbnailControllerTest {

	private ViewThumbnailController controller;
	private JdbcMocks db;
	private MockMvc mvc;
	private PreparedStatement folders;
	private PreparedStatement pictures;

	@Before
	public void setUp() throws SQLException {
		controller = new ViewThumbnailController();
		db = new JdbcMocks();
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
		folders = mock(PreparedStatement.class);
		pictures = mock(PreparedStatement.class);
		when(db.connection.prepareStatement(ViewThumbnailController.LIST_SUBFOLDERS)).thenReturn(folders);
		when(db.connection.prepareStatement(ViewThumbnailController.LIST_PICTURES)).thenReturn(pictures);
		when(folders.executeQuery()).thenReturn(resultSet(row("folder_name", "2024"), row("folder_name", "trip")));
		when(pictures.executeQuery()).thenReturn(resultSet(row("file_name", "a.jpg"), row("file_name", "B.JPG")));
	}

	private MockHttpServletRequestBuilder list() {
		return get("/pictures").with(r -> {
			r.setRemoteUser("alice");
			return r;
		});
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> json(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	@Test
	public void pageIsTheThumbnailView() {
		assertEquals("viewthumbnail", controller.getViewThumbnailPage(new MockHttpServletRequest()));
	}

	@Test
	public void pageRemembersLanguage() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("lang", "ch");

		controller.getViewThumbnailPage(request);

		assertEquals("ch", request.getSession().getAttribute("lang"));
	}

	@Test
	public void listsSubfoldersAndPicturesOfTheFolder() throws Exception {
		MvcResult result = mvc.perform(list().param("folderpath", "home/docs")).andReturn();

		assertEquals(200, result.getResponse().getStatus());
		assertTrue(result.getResponse().getContentType().startsWith("application/json"));
		Map<String, Object> json = json(result);
		assertEquals("en", json.get("lang"));
		assertEquals("home/docs", json.get("folderPath"));
		assertEquals(Arrays.asList("2024", "trip"), json.get("folders"));
		assertEquals(Arrays.asList("a.jpg", "B.JPG"), json.get("pictures"));
		verify(folders).setString(1, "alice");
		verify(folders).setString(2, "home/docs");
		verify(pictures).setString(1, "alice");
		verify(pictures).setString(2, "home/docs");
	}

	@Test
	public void onlyJpgFilesAreListedCaseInsensitively() {
		assertTrue(ViewThumbnailController.LIST_PICTURES.contains("lower(file_name) like '%.jpg'"));
	}

	@Test
	public void folderDefaultsToHome() throws Exception {
		MvcResult result = mvc.perform(list()).andReturn();

		assertEquals("home", json(result).get("folderPath"));
		verify(folders).setString(2, "home");
	}

	@Test
	public void emptyFolderGivesEmptyLists() throws Exception {
		when(folders.executeQuery()).thenReturn(emptyResultSet());
		when(pictures.executeQuery()).thenReturn(emptyResultSet());

		Map<String, Object> json = json(mvc.perform(list()).andReturn());

		assertEquals(Arrays.asList(), json.get("folders"));
		assertEquals(Arrays.asList(), json.get("pictures"));
	}

	@Test
	public void closesStatementsAndConnection() throws Exception {
		mvc.perform(list());

		verify(folders).close();
		verify(pictures).close();
		verify(db.connection).close();
	}

	@Test
	public void languageParameterIsSavedAndReturned() throws Exception {
		MockHttpSession session = new MockHttpSession();

		MvcResult result = mvc.perform(list().param("lang", "ch").session(session)).andReturn();

		assertEquals("ch", json(result).get("lang"));
		assertEquals("ch", session.getAttribute("lang"));
	}

	@Test
	public void foldersOutsideHomeAreRejected() throws Exception {
		MvcResult result = mvc.perform(list().param("folderpath", "home/../other")).andReturn();

		assertEquals(400, result.getResponse().getStatus());
		assertEquals("Invalid folder", json(result).get("error"));
		verifyNoInteractions(db.dataSource);
	}

	@Test
	public void databaseFailureIsA500() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		MvcResult result = mvc.perform(list()).andReturn();

		assertEquals(500, result.getResponse().getStatus());
		Map<String, Object> json = json(result);
		assertEquals("Could not load pictures", json.get("error"));
		assertFalse(json.containsKey("folderPath"));
	}
}
