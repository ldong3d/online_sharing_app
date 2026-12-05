package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.google.gson.Gson;

public class GalleryControllerTest {

	@Rule
	public final TemporaryFolder temp = new TemporaryFolder();

	private GalleryController controller;
	private MockMvc mvc;
	private File photo;

	@Before
	public void setUp() throws IOException {
		photo = temp.newFolder("photo");
		controller = new GalleryController();
		ReflectionTestUtils.setField(controller, "photoRoot", photo);
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
	}

	private void touch(String path) throws IOException {
		File file = new File(photo, path);
		file.getParentFile().mkdirs();
		file.createNewFile();
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> getJson(String url, int expectedStatus) throws Exception {
		MvcResult result = mvc.perform(get(url)).andReturn();
		assertEquals(expectedStatus, result.getResponse().getStatus());
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	@SuppressWarnings("unchecked")
	private static List<String> values(Object list, String key) {
		List<String> values = new ArrayList<String>();
		for (Map<String, Object> item : (List<Map<String, Object>>) list) {
			values.add((String) item.get(key));
		}
		return values;
	}

	@Test
	public void pagesReturnTheirViews() {
		assertEquals("displaythumbnail", controller.getAlbumPage());
		assertEquals("displaypicture", controller.getPicturePage());
	}

	@Test
	public void albumsListTheOldAlbumsFirstThenOthersByName() throws Exception {
		for (String album : new String[] { "zeta", "alice", "Beta", "old", "family" }) {
			new File(photo, album).mkdirs();
		}
		new File(photo, "bad name").mkdirs();
		touch("index.html");
		touch("alice/icon.jpg");

		Map<String, Object> json = getJson("/gallery/albums", 200);

		assertEquals("[old, family, alice, Beta, zeta]", values(json.get("albums"), "album").toString());
		assertEquals("[OLD MEMORY, FAMILY ALBUM, ALICE'S PIC, BETA, ZETA]", values(json.get("albums"), "title").toString());
		assertEquals("only alice has a cover", "[null, null, icon.jpg, null, null]", values(json.get("albums"), "cover").toString());
	}

	@Test
	@SuppressWarnings("unchecked")
	public void albumListsNumberedPicturesInOrderWithThumbnails() throws Exception {
		for (String file : new String[] { "alice/10.jpg", "alice/2.JPG", "alice/1.jpg", "alice/icon.jpg", "alice/notes.txt",
				"alice/cover2.jpg", "alice/icon/icon1.jpg", "alice/icon/icon10.jpg" }) {
			touch(file);
		}
		new File(photo, "alice/3.jpg").mkdirs(); // a folder, not a picture

		Map<String, Object> json = getJson("/gallery/album?album=alice", 200);

		assertEquals("alice", json.get("album"));
		assertEquals("ALICE'S PIC", json.get("title"));
		assertEquals("[1.jpg, 2.JPG, 10.jpg]", values(json.get("pictures"), "name").toString());
		List<Map<String, Object>> pictures = (List<Map<String, Object>>) json.get("pictures");
		assertEquals("icon/icon1.jpg", pictures.get(0).get("icon"));
		assertNull("no thumbnail for 2", pictures.get(1).get("icon"));
		assertEquals("icon/icon10.jpg", pictures.get(2).get("icon"));
	}

	@Test
	public void unknownOrUnsafeAlbumsAreNotFound() throws Exception {
		new File(temp.getRoot(), "secret").mkdirs();

		assertEquals("No such album", getJson("/gallery/album?album=missing", 404).get("error"));
		getJson("/gallery/album?album=..", 404);
		getJson("/gallery/album?album=../secret", 404);
		getJson("/gallery/album?album=", 404);
	}

	@Test
	public void emptyPhotoFolderGivesNoAlbums() throws Exception {
		assertEquals("[]", values(getJson("/gallery/albums", 200).get("albums"), "album").toString());
	}

	@Test
	public void defaultsToTheWebAppPhotoFolder() throws Exception {
		GalleryController real = new GalleryController();
		ReflectionTestUtils.setField(real, "servletContext", new MockServletContext("file:src/main/webapp"));
		MockMvc realMvc = MockMvcBuilders.standaloneSetup(real).build();

		MvcResult albums = realMvc.perform(get("/gallery/albums")).andReturn();
		MvcResult alice = realMvc.perform(get("/gallery/album?album=alice")).andReturn();

		assertEquals(200, albums.getResponse().getStatus());
		assertEquals("[old, family, alice, bob, carol]",
				values(new Gson().fromJson(albums.getResponse().getContentAsString(), Map.class).get("albums"), "album").toString());
		assertEquals(11, ((List<?>) new Gson().fromJson(alice.getResponse().getContentAsString(), Map.class).get("pictures")).size());
	}
}
