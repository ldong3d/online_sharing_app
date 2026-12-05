package mypackage.controller;

import static mypackage.controller.JdbcMocks.resultSet;
import static mypackage.controller.JdbcMocks.row;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class SharedControllerTest {

	private SharedController controller;
	private JdbcMocks db;
	private JdbcMocks auth;
	private PublicController reader;
	private BoardStore boards;
	private MockHttpServletRequest request;

	@Before
	public void setUp() throws SQLException {
		controller = new SharedController();
		db = new JdbcMocks();
		auth = new JdbcMocks();
		reader = mock(PublicController.class);
		ReflectionTestUtils.setField(controller, "ds", db.dataSource);
		ReflectionTestUtils.setField(controller, "authDs", auth.dataSource);
		ReflectionTestUtils.setField(controller, "reader", reader);
		boards = mock(BoardStore.class);
		ReflectionTestUtils.setField(controller, "boards", boards);
		// alice shared home/docs with bob
		when(db.preparedStatement.executeQuery()).thenAnswer(i -> resultSet(row("folder_path", "home/docs")));
		request = new MockHttpServletRequest();
		request.setRemoteUser("bob");
	}

	@Test
	public void theSharedFolderAndEverythingInsideItCanBeRead() throws Exception {
		assertTrue(controller.canRead("alice", "bob", "home/docs"));
		assertTrue(controller.canRead("alice", "bob", "home/docs/2024"));
		assertTrue(controller.canRead("alice", "bob", "home/docs/2024/may"));
		verify(db.preparedStatement, org.mockito.Mockito.times(3)).setString(1, "alice");
		verify(db.preparedStatement, org.mockito.Mockito.times(3)).setString(2, "bob");
	}

	@Test
	public void nothingOutsideTheSharedFolderCanBeRead() throws Exception {
		assertFalse("the folder above", controller.canRead("alice", "bob", "home"));
		assertFalse("a folder whose name only starts the same", controller.canRead("alice", "bob", "home/docs2"));
		assertFalse("climbing out with ..", controller.canRead("alice", "bob", "home/docs/../private"));
		assertFalse("no folder given", controller.canRead("alice", "bob", null));
		assertFalse("your own files go through the file manager", controller.canRead("bob", "bob", "home/docs"));
		assertFalse("owner name with a path", controller.canRead("../alice", "bob", "home/docs"));
		assertFalse("not logged in", controller.canRead("alice", null, "home/docs"));
	}

	@Test
	public void databaseFailureMeansNoAccess() throws Exception {
		when(db.dataSource.getConnection()).thenThrow(new SQLException("down"));

		assertFalse(controller.canRead("alice", "bob", "home/docs"));
	}

	@Test
	public void sharedFolderIsListedWithEverythingNotJustPublicItems() throws Exception {
		controller.files("alice", "home/docs/2024", request);

		verify(reader).files("alice", "home/docs/2024", request, false);
	}

	@Test
	public void otherFoldersAreNotFoundAndNeverRead() throws Exception {
		ResponseEntity<Map<String, Object>> result = controller.files("alice", "home/private", request);
		MockHttpServletResponse picture = new MockHttpServletResponse();
		controller.picture("alice", "home", "a.jpg", "big", request, picture);
		MockHttpServletResponse zip = new MockHttpServletResponse();
		controller.download("alice", "home/docs2", null, null, request, zip);

		assertEquals(404, result.getStatusCode().value());
		assertEquals("This folder is not shared with you", result.getBody().get("error"));
		assertEquals(404, picture.getStatus());
		assertEquals(404, zip.getStatus());
		verify(reader, never()).files(anyString(), anyString(), any(), anyBoolean());
		verify(reader, never()).picture(anyString(), anyString(), anyString(), anyString(), any(), anyBoolean());
		verify(reader, never()).download(anyString(), anyString(), any(), any(), any(), anyBoolean());
	}

	@Test
	public void picturesAndDownloadsInsideTheSharedFolderAreServed() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		controller.picture("alice", "home/docs", "a.jpg", "small", request, response);
		controller.download("alice", "home/docs", null, java.util.Arrays.asList("2024"), request, response);
		controller.pictures("alice", "home/docs", request);

		verify(reader).picture("alice", "home/docs", "a.jpg", "small", response, false);
		verify(reader).download("alice", "home/docs", null, java.util.Arrays.asList("2024"), response, false);
		verify(reader).pictures("alice", "home/docs", request, false);
	}

	@Test
	@SuppressWarnings("unchecked")
	public void sharedWithMeListsOwnerNameFolderAndDate() throws Exception {
		when(db.preparedStatement.executeQuery()).thenAnswer(i -> resultSet(
				row("owner_name", "alice", "folder_path", "home/docs/trip", "share_date", Timestamp.valueOf("2026-12-01 10:00:00"))));
		when(auth.preparedStatement.executeQuery()).thenAnswer(i -> resultSet(row("firstname", "Alice", "lastname", "Smith")));
		Map<String, Object> plan = new java.util.LinkedHashMap<String, Object>();
		plan.put("id", 7L);
		plan.put("title", "Trip plan");
		plan.put("owner", "alice");
		when(boards.boardsSharedWith("bob")).thenReturn(new java.util.ArrayList<Map<String, Object>>(List.of(plan)));

		ResponseEntity<Map<String, Object>> result = controller.list(request);

		Map<String, Object> share = ((List<Map<String, Object>>) result.getBody().get("shares")).get(0);
		assertEquals("alice", share.get("owner"));
		assertEquals("Smith  Alice", share.get("ownerName"));
		assertEquals("home/docs/trip", share.get("folderPath"));
		assertEquals("trip", share.get("name"));
		assertEquals("2026-12-01T10:00:00", share.get("date"));
		// shared blogs come from the second query, with the owner's name too
		Map<String, Object> blog = ((List<Map<String, Object>>) result.getBody().get("blogs")).get(0);
		assertEquals("alice", blog.get("owner"));
		assertEquals("Smith  Alice", blog.get("ownerName"));
		verify(db.connection).prepareStatement(SharedController.SHARED_WITH_ME);
		verify(db.connection).prepareStatement(SharedController.BLOGS_SHARED_WITH_ME);
		verify(db.preparedStatement, org.mockito.Mockito.times(2)).setString(1, "bob");
		// and shared boards, also with the owner's name
		Map<String, Object> board = ((List<Map<String, Object>>) result.getBody().get("boards")).get(0);
		assertEquals("Trip plan", board.get("title"));
		assertEquals("Smith  Alice", board.get("ownerName"));
	}

	@Test
	public void pagesReuseTheShareViews() {
		assertEquals("shared", controller.getSharedWithMePage(request));
		assertEquals("publicshare", controller.getBrowsePage(request));
		assertEquals("viewthumbnail", controller.getThumbnailPage(request));
		assertEquals("viewpicture", controller.getPicturePage(request));
	}
}
