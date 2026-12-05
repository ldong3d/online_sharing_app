package mypackage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.sql.DataSource;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.google.gson.Gson;

/**
 * Starts the whole app (Spring Security, Gson, the controllers) on the "dev" profile's
 * in-memory H2 databases and drives it through MockMvc: access rules, CSRF, login with
 * old and new passwords, and the file manager, sharing and blog on real SQL.
 */
@SpringBootTest(properties = "app.weather.url=http://127.0.0.1:9/no-weather-in-tests")
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class AppIntegrationTest {

	@Autowired
	private MockMvc mvc;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDb;

	@Autowired
	private PasswordEncoder passwordEncoder;

	/** A fresh user name per test, so tests do not see each other's files. */
	private final String me = "it-" + UUID.randomUUID().toString().substring(0, 8);

	private RequestPostProcessor loggedIn() {
		return user(me).authorities(() -> "tomcat");
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> json(MvcResult result) throws Exception {
		return new Gson().fromJson(result.getResponse().getContentAsString(StandardCharsets.UTF_8), Map.class);
	}

	private MvcResult send(MockHttpServletRequestBuilder request, String jsonBody) throws Exception {
		return mvc.perform(request.with(loggedIn()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(jsonBody))
				.andReturn();
	}

	private String storedPassword(String user) throws Exception {
		try (Connection con = authDb.getConnection();
				PreparedStatement ps = con.prepareStatement("select user_pass from users where user_name=?")) {
			ps.setString(1, user);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getString(1) : null;
			}
		}
	}

	// ------------------------------------------------------------------ access rules

	@Test
	void pagesNeedLoginAndRedirectThere() throws Exception {
		for (String url : new String[] { "/index", "/upload", "/blog.do", "/thumbnail.do", "/files/list", "/photo/alice/1.jpg" }) {
			MvcResult result = mvc.perform(get(url)).andReturn();
			assertThat(result.getResponse().getStatus()).as(url).isEqualTo(302);
			assertThat(result.getResponse().getRedirectedUrl()).as(url).endsWith("/login");
		}
	}

	@Test
	void loginRegisterStaticFilesWeatherAndPublicSharesAreOpen() throws Exception {
		assertThat(mvc.perform(get("/login")).andReturn().getResponse().getForwardedUrl()).isEqualTo("/views/login.html");
		assertThat(mvc.perform(get("/register")).andReturn().getResponse().getForwardedUrl()).isEqualTo("/views/register.html");
		for (String url : new String[] { "/css/login.css", "/js/login.js", "/js/angular.1.8.2.min.js", "/images/icon/icons.png",
				"/weather/current", "/public/files?user=demo" }) {
			assertThat(mvc.perform(get(url)).andReturn().getResponse().getStatus()).as(url).isEqualTo(200);
		}
	}

	@Test
	void loggedInUsersGetThePagesButOnlyWithTheRole() throws Exception {
		assertThat(mvc.perform(get("/index").with(loggedIn())).andReturn().getResponse().getForwardedUrl())
				.isEqualTo("/views/index.html");
		assertThat(mvc.perform(get("/photo/alice/1.jpg").with(loggedIn())).andReturn().getResponse().getStatus()).isEqualTo(200);
		assertThat(mvc.perform(get("/index").with(user("x").authorities(() -> "other"))).andReturn().getResponse().getStatus())
				.isEqualTo(403);
	}

	@Test
	void jsonIsWrittenByGson() throws Exception {
		// the weather service is unreachable in tests, so every field is null; Gson leaves nulls out
		assertThat(mvc.perform(get("/weather/current")).andReturn().getResponse().getContentAsString()).isEqualTo("{}");
	}

	@Test
	void changesWithoutTheCsrfTokenAreRefused() throws Exception {
		MvcResult result = mvc.perform(post("/files/folder").with(loggedIn()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"folderPath\":\"home\",\"name\":\"x\"}")).andReturn();
		assertThat(result.getResponse().getStatus()).isEqualTo(403);
	}

	@Test
	void wrongPasswordGoesBackToTheLoginPage() throws Exception {
		MvcResult result = mvc.perform(post("/j_security_check").with(csrf()).param("j_username", "demo")
				.param("j_password", "wrong")).andReturn();
		assertThat(result.getResponse().getRedirectedUrl()).endsWith("/login?error");
	}

	@Test
	void registeringStoresAHashedPasswordWhereLoginReadsIt() throws Exception {
		String body = "{\"firstname\":\"New\",\"lastname\":\"Person\",\"email\":\"" + me + "@example.com\",\"username\":\"" + me
				+ "\",\"password1\":\"pa55word\",\"password2\":\"pa55word\"}";
		MvcResult registered = mvc.perform(post("/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
				.andReturn();
		assertThat(registered.getResponse().getStatus()).isEqualTo(200);
		assertThat(storedPassword(me)).startsWith("{bcrypt}");

		MvcResult login = mvc.perform(post("/j_security_check").with(csrf()).param("j_username", me)
				.param("j_password", "pa55word")).andReturn();
		assertThat(login.getResponse().getRedirectedUrl()).endsWith("/index");
	}

	@Test
	void logoutIsAPost() throws Exception {
		MvcResult result = mvc.perform(post("/logout").with(loggedIn()).with(csrf())).andReturn();
		assertThat(result.getResponse().getRedirectedUrl()).endsWith("/login?logout");
	}

	// ------------------------------------------------------------------ file manager on real SQL

	@Test
	@SuppressWarnings("unchecked")
	void fileManagerSharingAndPublicDownloadWorkOnTheDatabase() throws Exception {
		assertThat(send(post("/files/folder"), "{\"folderPath\":\"home\",\"name\":\"docs_1\"}").getResponse().getStatus()).isEqualTo(201);
		assertThat(send(post("/files/folder"), "{\"folderPath\":\"home/docs_1\",\"name\":\"2024\"}").getResponse().getStatus()).isEqualTo(201);
		assertThat(send(post("/files/folder"), "{\"folderPath\":\"home\",\"name\":\"docsX1\"}").getResponse().getStatus()).isEqualTo(201);
		assertThat(send(post("/files/folder"), "{\"folderPath\":\"home/docsX1\",\"name\":\"keep\"}").getResponse().getStatus()).isEqualTo(201);
		MvcResult upload = mvc.perform(post("/upload").with(loggedIn()).with(csrf()).param("folderpath", "home/docs_1/2024")
				.header("X-File-Name", "a%20b.txt").contentType("application/octet-stream")
				.content("hello".getBytes(StandardCharsets.UTF_8))).andReturn();
		assertThat(upload.getResponse().getStatus()).isEqualTo(200);

		// rename the folder: everything inside follows, and "_" is not a wildcard (docsX1 is untouched)
		assertThat(send(post("/files/rename"), "{\"folderPath\":\"home\",\"type\":\"folder\",\"oldName\":\"docs_1\",\"newName\":\"papers\"}")
				.getResponse().getStatus()).isEqualTo(200);
		Map<String, Object> inside = json(mvc.perform(get("/files/list").param("folderpath", "home/papers/2024").with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) inside.get("files")).extracting(f -> f.get("name")).containsExactly("a b.txt");
		Map<String, Object> other = json(mvc.perform(get("/files/list").param("folderpath", "home/docsX1").with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) other.get("folders")).extracting(f -> f.get("name")).containsExactly("keep");

		// copy, then move
		send(post("/files/folder"), "{\"folderPath\":\"home\",\"name\":\"backup\"}");
		Map<String, Object> copied = json(send(post("/files/copy"), "{\"folderPath\":\"home\",\"destFolder\":\"home/backup\",\"folders\":[\"papers\"]}"));
		assertThat(copied.get("results").toString()).contains("copied");
		Map<String, Object> copy = json(mvc.perform(get("/files/list").param("folderpath", "home/backup/papers/2024").with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) copy.get("files")).extracting(f -> f.get("name")).containsExactly("a b.txt");
		Map<String, Object> moved = json(send(post("/files/move"), "{\"folderPath\":\"home/papers/2024\",\"destFolder\":\"home\",\"files\":[\"a b.txt\"]}"));
		assertThat(moved.get("results").toString()).contains("moved");

		// share the copy publicly: a visitor sees it and can download it
		send(post("/files/share"), "{\"folderPath\":\"home/backup\",\"shareType\":\"Public\",\"folders\":[\"papers\"]}");
		Map<String, Object> shared = json(mvc.perform(get("/public/files").param("user", me).param("folderpath", "home/backup")).andReturn());
		assertThat((List<Map<String, Object>>) shared.get("folders")).extracting(f -> f.get("name")).containsExactly("papers");
		Map<String, Object> notShared = json(mvc.perform(get("/public/files").param("user", me).param("folderpath", "home")).andReturn());
		assertThat((List<Map<String, Object>>) notShared.get("files")).as("the moved original is not shared").isEmpty();
		MvcResult zip = mvc.perform(get("/public/download").param("user", me).param("folderpath", "home/backup").param("folder", "papers"))
				.andReturn();
		try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip.getResponse().getContentAsByteArray()))) {
			ZipEntry entry = in.getNextEntry();
			assertThat(entry.getName()).isEqualTo("papers/2024/a b.txt");
			assertThat(new String(in.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("hello");
		}

		// remove
		send(post("/files/remove"), "{\"folderPath\":\"home\",\"folders\":[\"backup\",\"papers\"],\"files\":[\"a b.txt\"]}");
		Map<String, Object> home = json(mvc.perform(get("/files/list").with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) home.get("folders")).extracting(f -> f.get("name")).containsExactly("docsX1");
		assertThat((List<Map<String, Object>>) home.get("files")).isEmpty();
	}

	@Test
	void privatePicturesAndDownloadsWorkOnTheDatabase() throws Exception {
		java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(600, 400, java.awt.image.BufferedImage.TYPE_INT_RGB);
		java.io.ByteArrayOutputStream jpeg = new java.io.ByteArrayOutputStream();
		javax.imageio.ImageIO.write(image, "jpg", jpeg);
		mvc.perform(post("/upload").with(loggedIn()).with(csrf()).param("folderpath", "home").header("X-File-Name", "cat.jpg")
				.contentType("application/octet-stream").content(jpeg.toByteArray())).andReturn();

		MvcResult picture = mvc.perform(get("/getpicture.do").param("folderpath", "home").param("pic", "cat.jpg")
				.param("size", "small").with(loggedIn())).andReturn();
		assertThat(picture.getResponse().getContentType()).isEqualTo("image/jpeg");
		assertThat(javax.imageio.ImageIO.read(new ByteArrayInputStream(picture.getResponse().getContentAsByteArray())).getWidth())
				.isEqualTo(150);

		MvcResult zip = mvc.perform(get("/download.do").param("folderpath", "home").param("file", "cat.jpg").with(loggedIn()))
				.andReturn();
		try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip.getResponse().getContentAsByteArray()))) {
			assertThat(in.getNextEntry().getName()).isEqualTo("cat.jpg");
			assertThat(in.readAllBytes()).isEqualTo(jpeg.toByteArray());
		}
	}

	// ------------------------------------------------------------------ sharing a folder with another user

	private void createUser(String name) throws Exception {
		try (Connection con = authDb.getConnection()) {
			con.createStatement().executeUpdate("insert into users(user_name,user_pass,email,firstname,lastname)"
					+ " values('" + name + "','{noop}x','" + name + "@example.com','First','Last')");
			con.createStatement().executeUpdate("insert into user_roles(user_name,role_name) values('" + name + "','tomcat')");
		}
	}

	private RequestPostProcessor as(String name) {
		return user(name).authorities(() -> "tomcat");
	}

	private int status(MockHttpServletRequestBuilder request) throws Exception {
		return mvc.perform(request).andReturn().getResponse().getStatus();
	}

	@Test
	@SuppressWarnings("unchecked")
	void aFolderSharedWithAnotherUserCanBeBrowsedAndDownloadedByThemOnly() throws Exception {
		String friend = me + "-friend";
		String stranger = me + "-stranger";
		createUser(me);
		createUser(friend);
		createUser(stranger);
		send(post("/files/folder"), "{\"folderPath\":\"home\",\"name\":\"trip\"}");
		send(post("/files/folder"), "{\"folderPath\":\"home/trip\",\"name\":\"day1\"}");
		send(post("/files/folder"), "{\"folderPath\":\"home\",\"name\":\"secret\"}");
		for (String[] f : new String[][] { { "home/trip", "plan.txt" }, { "home/trip/day1", "a.txt" }, { "home/secret", "s.txt" } }) {
			mvc.perform(post("/upload").with(loggedIn()).with(csrf()).param("folderpath", f[0]).header("X-File-Name", f[1])
					.contentType("application/octet-stream").content(f[1].getBytes(StandardCharsets.UTF_8))).andReturn();
		}

		// share home/trip with the friend (not with a made-up user)
		assertThat(send(post("/files/grant"), "{\"folderPath\":\"home\",\"name\":\"trip\",\"user\":\"" + friend + "\"}")
				.getResponse().getStatus()).isEqualTo(200);
		assertThat(send(post("/files/grant"), "{\"folderPath\":\"home\",\"name\":\"trip\",\"user\":\"nobody-" + me + "\"}")
				.getResponse().getStatus()).isEqualTo(404);
		Map<String, Object> home = json(mvc.perform(get("/files/list").with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) home.get("folders")).filteredOn(f -> "trip".equals(f.get("name")))
				.extracting(f -> f.get("sharedWith")).containsExactly(1.0);

		// the friend sees it in Shared With Me and can browse everything inside, not just Public items
		Map<String, Object> mine = json(mvc.perform(get("/shared/list").with(as(friend))).andReturn());
		assertThat((List<Map<String, Object>>) mine.get("shares")).extracting(s -> s.get("owner") + ":" + s.get("folderPath"))
				.containsExactly(me + ":home/trip");
		Map<String, Object> trip = json(mvc.perform(get("/shared/files").param("user", me).param("folderpath", "home/trip")
				.with(as(friend))).andReturn());
		assertThat((List<Map<String, Object>>) trip.get("files")).extracting(f -> f.get("name")).containsExactly("plan.txt");
		assertThat((List<Map<String, Object>>) trip.get("folders")).extracting(f -> f.get("name")).containsExactly("day1");
		assertThat(status(get("/shared/files").param("user", me).param("folderpath", "home/trip/day1").with(as(friend)))).isEqualTo(200);
		MvcResult zip = mvc.perform(get("/shared/download").param("user", me).param("folderpath", "home/trip").param("folder", "day1")
				.with(as(friend))).andReturn();
		try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip.getResponse().getContentAsByteArray()))) {
			assertThat(in.getNextEntry().getName()).isEqualTo("day1/a.txt");
		}

		// but nothing outside it, and nobody else
		assertThat(status(get("/shared/files").param("user", me).param("folderpath", "home/secret").with(as(friend)))).isEqualTo(404);
		assertThat(status(get("/shared/files").param("user", me).param("folderpath", "home").with(as(friend)))).isEqualTo(404);
		assertThat(status(get("/shared/download").param("user", me).param("folderpath", "home/secret").param("file", "s.txt")
				.with(as(friend)))).isEqualTo(404);
		assertThat(status(get("/shared/files").param("user", me).param("folderpath", "home/trip").with(as(stranger)))).isEqualTo(404);
		assertThat(status(get("/shared/files").param("user", me).param("folderpath", "home/trip"))).as("not logged in").isEqualTo(302);

		// renaming the folder keeps it shared; stopping the share ends access
		send(post("/files/rename"), "{\"folderPath\":\"home\",\"type\":\"folder\",\"oldName\":\"trip\",\"newName\":\"journey\"}");
		assertThat(status(get("/shared/files").param("user", me).param("folderpath", "home/journey/day1").with(as(friend)))).isEqualTo(200);
		assertThat(status(get("/shared/files").param("user", me).param("folderpath", "home/trip").with(as(friend)))).isEqualTo(404);
		send(post("/files/revoke"), "{\"folderPath\":\"home\",\"name\":\"journey\",\"user\":\"" + friend + "\"}");
		assertThat(status(get("/shared/files").param("user", me).param("folderpath", "home/journey").with(as(friend)))).isEqualTo(404);

		// deleting a shared folder removes its sharing too
		send(post("/files/grant"), "{\"folderPath\":\"home\",\"name\":\"journey\",\"user\":\"" + friend + "\"}");
		send(post("/files/remove"), "{\"folderPath\":\"home\",\"folders\":[\"journey\"],\"files\":[]}");
		Map<String, Object> after = json(mvc.perform(get("/shared/list").with(as(friend))).andReturn());
		assertThat((List<Map<String, Object>>) after.get("shares")).isEmpty();
	}

	@Test
	@SuppressWarnings("unchecked")
	void aSharedBlogCanBeReadButNotChangedByTheOtherUser() throws Exception {
		String friend = me + "-reader";
		String stranger = me + "-nosy";
		createUser(me);
		createUser(friend);
		createUser(stranger);
		send(post("/blog/post"), "{\"topic\":\"My trip\",\"text\":\"day one\"}");
		String today = LocalDate.now().toString();

		assertThat(status(get("/blog/posts").param("owner", me).param("from", today).with(as(friend)))).as("before sharing").isEqualTo(404);
		assertThat(send(post("/blog/grant"), "{\"user\":\"" + friend + "\"}").getResponse().getStatus()).isEqualTo(200);
		assertThat(send(post("/blog/grant"), "{\"user\":\"nobody-" + me + "\"}").getResponse().getStatus()).isEqualTo(404);
		Map<String, Object> grants = json(mvc.perform(get("/blog/grants").with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) grants.get("grants")).extracting(g -> g.get("user")).containsExactly(friend);

		// the friend finds it in Shared With Me and reads it
		Map<String, Object> shared = json(mvc.perform(get("/shared/list").with(as(friend))).andReturn());
		assertThat((List<Map<String, Object>>) shared.get("blogs")).extracting(b -> b.get("owner")).containsExactly(me);
		Map<String, Object> list = json(mvc.perform(get("/blog/posts").param("owner", me).param("from", today).param("to", today)
				.with(as(friend))).andReturn());
		assertThat((List<Map<String, Object>>) list.get("posts")).extracting(p -> p.get("topic")).containsExactly("My trip");
		assertThat(list.get("ownerName")).isEqualTo("Last  First");
		Map<String, Object> found = json(mvc.perform(get("/blog/posts").param("owner", me).param("search", "trip").with(as(friend))).andReturn());
		assertThat((List<Map<String, Object>>) found.get("posts")).hasSize(1);
		Map<String, Object> post = json(mvc.perform(get("/blog/post").param("owner", me).param("topic", "My trip").with(as(friend))).andReturn());
		assertThat(post.get("text")).isEqualTo("day one");

		// writing never reaches the owner's blog
		mvc.perform(delete("/blog/post").param("topic", "My trip").param("owner", me).with(as(friend)).with(csrf())).andReturn();
		mvc.perform(put("/blog/post").param("topic", "My trip").param("owner", me).with(as(friend)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"topic\":\"Hacked\",\"text\":\"x\"}")).andReturn();
		Map<String, Object> still = json(mvc.perform(get("/blog/post").param("topic", "My trip").with(loggedIn())).andReturn());
		assertThat(still.get("text")).isEqualTo("day one");

		// nobody else, and not after the owner stops sharing
		assertThat(status(get("/blog/post").param("owner", me).param("topic", "My trip").with(as(stranger)))).isEqualTo(404);
		send(post("/blog/revoke"), "{\"user\":\"" + friend + "\"}");
		assertThat(status(get("/blog/posts").param("owner", me).param("from", today).with(as(friend)))).isEqualTo(404);
		Map<String, Object> after = json(mvc.perform(get("/shared/list").with(as(friend))).andReturn());
		assertThat((List<Map<String, Object>>) after.get("blogs")).isEmpty();
	}

	@Test
	void readersOfASharedBlogSeeEachSaveLive() throws Exception {
		String friend = me + "-live";
		String stranger = me + "-nolive";
		createUser(me);
		createUser(friend);
		createUser(stranger);
		send(post("/blog/grant"), "{\"user\":\"" + friend + "\"}");

		assertThat(status(get("/blog/events").param("owner", me).with(as(stranger)))).isEqualTo(404);
		MvcResult stream = mvc.perform(get("/blog/events").param("owner", me).with(as(friend))).andReturn();
		assertThat(stream.getRequest().isAsyncStarted()).isTrue();
		assertThat(stream.getResponse().getContentType()).startsWith("text/event-stream");

		// the editor's auto-saves: create, then keep changing the text
		send(post("/blog/post"), "{\"topic\":\"Live trip\",\"text\":\"Day\"}");
		MvcResult update = mvc.perform(put("/blog/post").param("topic", "Live trip").with(loggedIn()).with(csrf())
				.header("X-Client-Id", "editor-1").contentType(MediaType.APPLICATION_JSON)
				.content("{\"topic\":\"Live trip\",\"text\":\"Day one at the beach\"}")).andReturn();
		assertThat(json(update).get("post")).asString().contains("Day one at the beach");

		String seen = streamed(stream, "Day one at the beach");
		assertThat(seen).contains("event:post").contains("\"type\":\"created\"").contains("\"type\":\"updated\"")
				.contains("\"text\":\"Day one at the beach\"").contains("\"client\":\"editor-1\"");

		// stopping the share ends the friend's stream
		send(post("/blog/revoke"), "{\"user\":\"" + friend + "\"}");
		for (int i = 0; i < 100 && !stream.getRequest().getAsyncContext().getResponse().isCommitted(); i++) {
			Thread.sleep(20);
		}
		send(post("/blog/post"), "{\"topic\":\"After\",\"text\":\"secret\"}");
		Thread.sleep(200);
		assertThat(stream.getResponse().getContentAsString()).doesNotContain("secret");
	}

	/** The stream's text once it contains what (it is sent from a background thread). */
	private static String streamed(MvcResult stream, String what) throws Exception {
		for (int i = 0; i < 100 && !stream.getResponse().getContentAsString().contains(what); i++) {
			Thread.sleep(20);
		}
		return stream.getResponse().getContentAsString();
	}

	@Test
	@SuppressWarnings("unchecked")
	void aProjectBoardIsBuiltSharedToViewOrEditAndDeleted() throws Exception {
		String editor = me + "-editor";
		String viewer = me + "-viewer";
		String stranger = me + "-stranger";
		createUser(me);
		createUser(editor);
		createUser(viewer);
		createUser(stranger);

		// the owner makes a board with a text and a number property and two cards
		Map<String, Object> board = (Map<String, Object>) json(send(post("/boards/board"), "{\"title\":\"Launch\"}")).get("board");
		long id = ((Number) board.get("id")).longValue();
		List<Map<String, Object>> columns = (List<Map<String, Object>>) board.get("columns");
		assertThat(columns).extracting(c -> c.get("name")).containsExactly("To do", "Doing", "Done");
		long todo = ((Number) columns.get(0).get("id")).longValue();
		long done = ((Number) columns.get(2).get("id")).longValue();
		send(post("/boards/property").param("board", "" + id), "{\"name\":\"Owner\",\"kind\":\"text\"}");
		board = (Map<String, Object>) json(send(post("/boards/property").param("board", "" + id), "{\"name\":\"Hours\",\"kind\":\"number\"}")).get("board");
		List<Map<String, Object>> properties = (List<Map<String, Object>>) board.get("properties");
		String owner = "" + ((Number) properties.get(0).get("id")).longValue();
		String hours = "" + ((Number) properties.get(1).get("id")).longValue();
		send(post("/boards/card").param("board", "" + id), "{\"columnId\":" + todo + ",\"title\":\"Design\",\"values\":{\"" + owner
				+ "\":\"Ann\",\"" + hours + "\":\"12.5\"}}");
		board = (Map<String, Object>) json(send(post("/boards/card").param("board", "" + id), "{\"columnId\":" + todo
				+ ",\"title\":\"Copy\",\"values\":{\"" + hours + "\":4}}")).get("board");
		List<Map<String, Object>> cards = (List<Map<String, Object>>) board.get("cards");
		assertThat(cards).extracting(c -> c.get("title")).containsExactly("Design", "Copy");
		assertThat(((Map<String, Object>) cards.get(0).get("values")).get(hours)).isEqualTo(12.5);
		assertThat(send(post("/boards/card").param("board", "" + id), "{\"columnId\":" + todo + ",\"title\":\"Bad\",\"values\":{\""
				+ hours + "\":\"lots\"}}").getResponse().getStatus()).isEqualTo(400);

		// shared: one can edit, one can view
		send(post("/boards/grant").param("board", "" + id), "{\"user\":\"" + editor + "\",\"canEdit\":true}");
		send(post("/boards/grant").param("board", "" + id), "{\"user\":\"" + viewer + "\",\"canEdit\":false}");
		Map<String, Object> shared = json(mvc.perform(get("/shared/list").with(as(editor))).andReturn());
		assertThat((List<Map<String, Object>>) shared.get("boards")).extracting(b -> b.get("title")).containsExactly("Launch");
		Map<String, Object> lists = json(mvc.perform(get("/boards/list").with(as(viewer))).andReturn());
		assertThat((List<Map<String, Object>>) lists.get("shared")).extracting(b -> b.get("canEdit")).containsExactly(false);

		// the editor moves a card to Done and changes its hours
		long copy = ((Number) cards.get(1).get("id")).longValue();
		MvcResult moved = mvc.perform(put("/boards/card").param("board", "" + id).param("card", "" + copy).with(as(editor)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"columnId\":" + done + ",\"values\":{\"" + hours + "\":\"6\"}}")).andReturn();
		assertThat(moved.getResponse().getStatus()).isEqualTo(200);
		Map<String, Object> seen = (Map<String, Object>) json(mvc.perform(get("/boards/board").param("id", "" + id).with(as(viewer))).andReturn())
				.get("board");
		assertThat(seen.get("role")).isEqualTo("viewer");
		Map<String, Object> copyCard = ((List<Map<String, Object>>) seen.get("cards")).stream()
				.filter(c -> ((Number) c.get("id")).longValue() == copy).findFirst().get();
		assertThat(((Number) copyCard.get("columnId")).longValue()).isEqualTo(done);
		assertThat(((Map<String, Object>) copyCard.get("values")).get(hours)).isEqualTo(6.0);

		// the editor cannot change the board itself, the viewer nothing, a stranger cannot see it
		assertThat(mvc.perform(delete("/boards/board").param("id", "" + id).with(as(editor)).with(csrf())).andReturn().getResponse()
				.getStatus()).isEqualTo(403);
		assertThat(mvc.perform(delete("/boards/card").param("board", "" + id).param("card", "" + copy).with(as(viewer)).with(csrf()))
				.andReturn().getResponse().getStatus()).isEqualTo(403);
		assertThat(status(get("/boards/board").param("id", "" + id).with(as(stranger)))).isEqualTo(404);

		// stop sharing, then delete the board
		send(post("/boards/revoke").param("board", "" + id), "{\"user\":\"" + viewer + "\"}");
		assertThat(status(get("/boards/board").param("id", "" + id).with(as(viewer)))).isEqualTo(404);
		assertThat(mvc.perform(delete("/boards/board").param("id", "" + id).with(loggedIn()).with(csrf())).andReturn().getResponse()
				.getStatus()).isEqualTo(200);
		assertThat(status(get("/boards/board").param("id", "" + id).with(as(editor)))).isEqualTo(404);
		assertThat((List<Object>) json(mvc.perform(get("/boards/list").with(loggedIn())).andReturn()).get("mine")).isEmpty();
	}

	@Test
	@SuppressWarnings("unchecked")
	void boardCardsAreAssignedToMembersWithADueDate() throws Exception {
		String editor = me + "-assigner";
		String viewer = me + "-assignee";
		String stranger = me + "-outsider";
		createUser(me);
		createUser(editor);
		createUser(viewer);
		createUser(stranger);
		Map<String, Object> board = (Map<String, Object>) json(send(post("/boards/board"), "{\"title\":\"Team\"}")).get("board");
		String id = "" + ((Number) board.get("id")).longValue();
		long todo = ((Number) ((List<Map<String, Object>>) board.get("columns")).get(0).get("id")).longValue();
		send(post("/boards/property").param("board", id), "{\"name\":\"Assignee\",\"kind\":\"user\"}");
		board = (Map<String, Object>) json(send(post("/boards/property").param("board", id), "{\"name\":\"Due\",\"kind\":\"date\"}")).get("board");
		List<Map<String, Object>> properties = (List<Map<String, Object>>) board.get("properties");
		assertThat(properties).extracting(p -> p.get("kind")).containsExactly("user", "date");
		String assignee = "" + ((Number) properties.get(0).get("id")).longValue();
		String due = "" + ((Number) properties.get(1).get("id")).longValue();
		send(post("/boards/grant").param("board", id), "{\"user\":\"" + editor + "\",\"canEdit\":true}");
		send(post("/boards/grant").param("board", id), "{\"user\":\"" + viewer + "\"}");

		// the editor adds a card for the viewer (a member, even though they can only view)
		MvcResult added = mvc.perform(post("/boards/card").param("board", id).with(as(editor)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"columnId\":" + todo + ",\"title\":\"Review\",\"values\":{\"" + assignee + "\":\"" + viewer + "\",\"" + due
						+ "\":\"2026-12-20\"}}")).andReturn();
		assertThat(added.getResponse().getStatus()).isEqualTo(200);
		board = (Map<String, Object>) json(added).get("board");
		assertThat((List<Map<String, Object>>) board.get("members")).extracting(m -> m.get("user")).containsExactly(me, viewer, editor); // owner, then the others by name
		Map<String, Object> card = ((List<Map<String, Object>>) board.get("cards")).get(0);
		assertThat((Map<String, Object>) card.get("values")).containsEntry(assignee, viewer).containsEntry(due, "2026-12-20");

		// not to someone without access, and not a made-up date
		MvcResult outsider = mvc.perform(post("/boards/card").param("board", id).with(as(editor)).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"columnId\":" + todo + ",\"title\":\"x\",\"values\":{\"" + assignee
						+ "\":\"" + stranger + "\"}}")).andReturn();
		assertThat(outsider.getResponse().getStatus()).isEqualTo(400);
		assertThat(send(post("/boards/card").param("board", id), "{\"columnId\":" + todo + ",\"title\":\"x\",\"values\":{\"" + due
				+ "\":\"2026-02-30\"}}").getResponse().getStatus()).isEqualTo(400);

		// once the viewer loses access they are no longer a member, but stay on the card until it is changed
		send(post("/boards/revoke").param("board", id), "{\"user\":\"" + viewer + "\"}");
		String cardId = "" + ((Number) card.get("id")).longValue();
		MvcResult kept = mvc.perform(put("/boards/card").param("board", id).param("card", cardId).with(loggedIn()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Review now\",\"values\":{\"" + assignee + "\":\"" + viewer
						+ "\"}}")).andReturn();
		assertThat(kept.getResponse().getStatus()).isEqualTo(200);
		board = (Map<String, Object>) json(kept).get("board");
		assertThat((List<Map<String, Object>>) board.get("members")).extracting(m -> m.get("user")).containsExactly(me, editor);
		assertThat((Map<String, Object>) ((List<Map<String, Object>>) board.get("cards")).get(0).get("values")).containsEntry(assignee, viewer);
	}

	@Test
	@SuppressWarnings("unchecked")
	void everyoneViewingABoardSeesItsChangesLive() throws Exception {
		String editor = me + "-liveeditor";
		String viewer = me + "-liveviewer";
		String stranger = me + "-livestranger";
		createUser(me);
		createUser(editor);
		createUser(viewer);
		createUser(stranger);
		Map<String, Object> board = (Map<String, Object>) json(send(post("/boards/board"), "{\"title\":\"Live board\"}")).get("board");
		String id = "" + ((Number) board.get("id")).longValue();
		long todo = ((Number) ((List<Map<String, Object>>) board.get("columns")).get(0).get("id")).longValue();
		send(post("/boards/grant").param("board", id), "{\"user\":\"" + editor + "\",\"canEdit\":true}");

		// the viewer's list hears about the board being shared with them
		MvcResult viewersList = mvc.perform(get("/boards/events").with(as(viewer))).andReturn();
		send(post("/boards/grant").param("board", id), "{\"user\":\"" + viewer + "\"}");
		assertThat(streamed(viewersList, "boards")).contains("\"type\":\"boards\"");

		assertThat(status(get("/boards/events").param("board", id).with(as(stranger)))).isEqualTo(404);
		MvcResult viewerStream = mvc.perform(get("/boards/events").param("board", id).with(as(viewer))).andReturn();
		MvcResult ownerStream = mvc.perform(get("/boards/events").param("board", id).with(loggedIn())).andReturn();
		assertThat(viewerStream.getResponse().getContentType()).startsWith("text/event-stream");

		// the editor adds a card: the viewer and the owner see it at once, with the editor's page id
		mvc.perform(post("/boards/card").param("board", id).with(as(editor)).with(csrf()).header("X-Client-Id", "editor-tab")
				.contentType(MediaType.APPLICATION_JSON).content("{\"columnId\":" + todo + ",\"title\":\"Live card\"}")).andReturn();
		assertThat(streamed(viewerStream, "Live card")).contains("\"type\":\"board\"").contains("\"title\":\"Live card\"")
				.contains("\"client\":\"editor-tab\"").doesNotContain("\"role\"");
		assertThat(streamed(ownerStream, "Live card")).contains("\"title\":\"Live card\"");

		// the viewer loses access: told, and their stream ends; nothing more reaches them
		send(post("/boards/revoke").param("board", id), "{\"user\":\"" + viewer + "\"}");
		assertThat(streamed(viewerStream, "revoked")).contains("\"type\":\"revoked\"");
		assertThat(streamed(ownerStream, "access")).contains("\"type\":\"access\"");
		send(post("/boards/card").param("board", id), "{\"columnId\":" + todo + ",\"title\":\"Secret card\"}");
		assertThat(streamed(ownerStream, "Secret card")).contains("Secret card");
		assertThat(viewerStream.getResponse().getContentAsString()).doesNotContain("Secret card");

		// the owner deletes the board: the editor's page is told
		MvcResult editorStream = mvc.perform(get("/boards/events").param("board", id).with(as(editor))).andReturn();
		mvc.perform(delete("/boards/board").param("id", id).with(loggedIn()).with(csrf())).andReturn();
		assertThat(streamed(editorStream, "deleted")).contains("\"type\":\"deleted\"");
	}

	@Test
	void boardPagesNeedLogin() throws Exception {
		assertThat(status(get("/boards.do"))).isEqualTo(302);
		assertThat(status(get("/board.do").param("id", "1"))).isEqualTo(302);
		assertThat(status(get("/boards/list"))).isIn(302, 401, 403);
	}

	@Test
	@SuppressWarnings("unchecked")
	void aFolderAndTheBlogSharedWithAGroupReachExactlyItsFriends() throws Exception {
		String bob = me + "-gbob";
		String carol = me + "-gcarol";
		String dave = me + "-gdave";
		createUser(me);
		createUser(bob);
		createUser(carol);
		createUser(dave);
		send(post("/files/folder"), "{\"folderPath\":\"home\",\"name\":\"family\"}");
		mvc.perform(post("/upload").with(loggedIn()).with(csrf()).param("folderpath", "home/family").header("X-File-Name", "photo.txt")
				.contentType("application/octet-stream").content("hi".getBytes(StandardCharsets.UTF_8))).andReturn();
		send(post("/blog/post"), "{\"topic\":\"Family news\",\"text\":\"hello all\"}");

		// a group with bob and carol
		Map<String, Object> made = json(send(post("/friends/group"), "{\"name\":\"Family\"}"));
		long family = ((Number) ((List<Map<String, Object>>) made.get("groups")).get(0).get("id")).longValue();
		send(post("/friends/member").param("group", "" + family), "{\"user\":\"" + bob + "\"}");
		Map<String, Object> groups = json(send(post("/friends/member").param("group", "" + family), "{\"user\":\"" + carol + "\"}"));
		assertThat((List<Map<String, Object>>) ((List<Map<String, Object>>) groups.get("groups")).get(0).get("members"))
				.extracting(m -> m.get("user")).containsExactly(bob, carol);
		assertThat(send(post("/friends/member").param("group", "" + family), "{\"user\":\"nobody-" + me + "\"}").getResponse().getStatus())
				.isEqualTo(404);

		// share the folder and the blog with the group
		assertThat(send(post("/files/grant"), "{\"folderPath\":\"home\",\"name\":\"family\",\"group\":" + family + "}")
				.getResponse().getStatus()).isEqualTo(200);
		assertThat(send(post("/blog/grant"), "{\"group\":\"" + family + "\"}").getResponse().getStatus()).isEqualTo(200);
		Map<String, Object> folderGrants = json(mvc.perform(get("/files/grants").param("folderpath", "home").param("name", "family")
				.with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) folderGrants.get("groups")).extracting(g -> g.get("name")).containsExactly("Family");
		Map<String, Object> home = json(mvc.perform(get("/files/list").with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) home.get("folders")).filteredOn(f -> "family".equals(f.get("name")))
				.extracting(f -> f.get("sharedWith")).containsExactly(1.0);

		// bob and carol see them; dave does not
		String today = java.time.LocalDate.now().toString();
		for (String friend : new String[] { bob, carol }) {
			Map<String, Object> shared = json(mvc.perform(get("/shared/list").with(as(friend))).andReturn());
			assertThat((List<Map<String, Object>>) shared.get("shares")).extracting(x -> x.get("folderPath")).containsExactly("home/family");
			assertThat((List<Map<String, Object>>) shared.get("blogs")).extracting(x -> x.get("owner")).containsExactly(me);
			assertThat(status(get("/shared/download").param("user", me).param("folderpath", "home/family").param("file", "photo.txt")
					.with(as(friend)))).isEqualTo(200);
			assertThat(status(get("/blog/posts").param("owner", me).param("from", today).param("to", today).with(as(friend)))).isEqualTo(200);
		}
		assertThat(status(get("/shared/download").param("user", me).param("folderpath", "home/family").param("file", "photo.txt")
				.with(as(dave)))).isEqualTo(404);
		assertThat(status(get("/blog/posts").param("owner", me).param("from", today).with(as(dave)))).isEqualTo(404);

		// dave joins later: he gets both; bob leaves: he loses both
		send(post("/friends/member").param("group", "" + family), "{\"user\":\"" + dave + "\"}");
		assertThat(status(get("/blog/posts").param("owner", me).param("from", today).with(as(dave)))).isEqualTo(200);
		mvc.perform(delete("/friends/member").param("group", "" + family).param("user", bob).with(loggedIn()).with(csrf())).andReturn();
		assertThat(status(get("/shared/download").param("user", me).param("folderpath", "home/family").param("file", "photo.txt")
				.with(as(bob)))).isEqualTo(404);
		assertThat(status(get("/blog/posts").param("owner", me).param("from", today).with(as(bob)))).isEqualTo(404);
		assertThat((List<Object>) json(mvc.perform(get("/shared/list").with(as(bob))).andReturn()).get("shares")).isEmpty();

		// a folder shared with carol directly AND through the group shows once
		send(post("/files/grant"), "{\"folderPath\":\"home\",\"name\":\"family\",\"user\":\"" + carol + "\"}");
		assertThat((List<Object>) json(mvc.perform(get("/shared/list").with(as(carol))).andReturn()).get("shares")).hasSize(1);

		// renaming the folder keeps the group's share; deleting the group ends it (carol keeps her own share)
		send(post("/files/rename"), "{\"folderPath\":\"home\",\"type\":\"folder\",\"oldName\":\"family\",\"newName\":\"relatives\"}");
		assertThat(status(get("/shared/download").param("user", me).param("folderpath", "home/relatives").param("file", "photo.txt")
				.with(as(dave)))).isEqualTo(200);
		mvc.perform(delete("/friends/group").param("id", "" + family).with(loggedIn()).with(csrf())).andReturn();
		assertThat(status(get("/shared/download").param("user", me).param("folderpath", "home/relatives").param("file", "photo.txt")
				.with(as(dave)))).isEqualTo(404);
		assertThat(status(get("/blog/posts").param("owner", me).param("from", today).with(as(dave)))).isEqualTo(404);
		assertThat(status(get("/shared/download").param("user", me).param("folderpath", "home/relatives").param("file", "photo.txt")
				.with(as(carol)))).isEqualTo(200);
		assertThat((List<Object>) json(mvc.perform(get("/friends/groups").with(loggedIn())).andReturn()).get("groups")).isEmpty();
	}

	@Test
	void theFriendsPageNeedsLogin() throws Exception {
		assertThat(status(get("/friends.do"))).isEqualTo(302);
		assertThat(mvc.perform(get("/friends.do").with(loggedIn())).andReturn().getResponse().getForwardedUrl()).isEqualTo("/views/friends.html");
	}

	@Test
	@SuppressWarnings("unchecked")
	void anEventIsBookedAnsweredAndCancelledWithEveryoneSeeingIt() throws Exception {
		String bob = me + "-ebob";
		String carol = me + "-ecarol";
		String dave = me + "-edave";
		String stranger = me + "-estranger";
		for (String user : new String[] { me, bob, carol, dave, stranger }) {
			createUser(user);
		}
		Map<String, Object> made = json(send(post("/friends/group"), "{\"name\":\"Team\"}"));
		long team = ((Number) ((List<Map<String, Object>>) made.get("groups")).get(0).get("id")).longValue();
		send(post("/friends/member").param("group", "" + team), "{\"user\":\"" + carol + "\"}");
		send(post("/friends/member").param("group", "" + team), "{\"user\":\"" + dave + "\"}");

		MvcResult bobsPage = mvc.perform(get("/events/live").with(as(bob))).andReturn();
		java.time.LocalDateTime start = java.time.LocalDateTime.now().plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0);
		MvcResult booked = send(post("/events/event"), "{\"title\":\"Kickoff\",\"place\":\"Room 3\",\"start\":\"" + start + "\",\"end\":\""
				+ start.plusHours(1) + "\",\"invitees\":[\"" + bob + "\"],\"groups\":[" + team + "]}");
		assertThat(booked.getResponse().getStatus()).isEqualTo(201);
		long id = ((Number) json(booked).get("id")).longValue();
		assertThat(streamed(bobsPage, "events")).contains("\"type\":\"events\"");

		// everyone invited sees it, waiting for their answer; the stranger does not
		Map<String, Object> bobs = ((List<Map<String, Object>>) json(mvc.perform(get("/events/list").with(as(bob))).andReturn()).get("events")).get(0);
		assertThat(bobs.get("title")).isEqualTo("Kickoff");
		assertThat(bobs.get("myAnswer")).isEqualTo("waiting");
		assertThat(bobs.get("start")).isEqualTo(start.toString());
		assertThat((List<Map<String, Object>>) bobs.get("invites")).extracting(i -> i.get("user")).containsExactlyInAnyOrder(bob, carol, dave);
		assertThat((List<Object>) json(mvc.perform(get("/events/list").with(as(stranger))).andReturn()).get("events")).isEmpty();
		assertThat(mvc.perform(post("/events/reply").param("id", "" + id).with(as(stranger)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"answer\":\"confirmed\"}")).andReturn().getResponse().getStatus()).isEqualTo(404);

		// bob confirms, carol declines; the organizer sees it
		mvc.perform(post("/events/reply").param("id", "" + id).with(as(bob)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"answer\":\"confirmed\"}")).andReturn();
		mvc.perform(post("/events/reply").param("id", "" + id).with(as(carol)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"answer\":\"declined\"}")).andReturn();
		Map<String, Object> mine = ((List<Map<String, Object>>) json(mvc.perform(get("/events/list").with(loggedIn())).andReturn()).get("events")).get(0);
		assertThat(mine.get("mine")).isEqualTo(true);
		assertThat((List<Map<String, Object>>) mine.get("invites")).extracting(i -> i.get("user") + "=" + i.get("status"))
				.containsExactlyInAnyOrder(bob + "=confirmed", carol + "=declined", dave + "=waiting");

		// only the organizer cancels; then nobody can answer, and it stays listed as cancelled
		assertThat(mvc.perform(post("/events/cancel").param("id", "" + id).with(as(bob)).with(csrf())).andReturn().getResponse().getStatus())
				.isEqualTo(403);
		assertThat(mvc.perform(post("/events/cancel").param("id", "" + id).with(loggedIn()).with(csrf())).andReturn().getResponse().getStatus())
				.isEqualTo(200);
		assertThat(mvc.perform(post("/events/reply").param("id", "" + id).with(as(dave)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"answer\":\"confirmed\"}")).andReturn().getResponse().getStatus()).isEqualTo(409);
		Map<String, Object> davesView = ((List<Map<String, Object>>) json(mvc.perform(get("/events/list").with(as(dave))).andReturn()).get("events")).get(0);
		assertThat(davesView.get("status")).isEqualTo("cancelled");
		assertThat(status(get("/events.do"))).isEqualTo(302);
	}

	@Test
	void sharedWithMePagesNeedLogin() throws Exception {
		assertThat(mvc.perform(get("/shared.do")).andReturn().getResponse().getRedirectedUrl()).endsWith("/login");
		assertThat(mvc.perform(get("/shared.do").with(loggedIn())).andReturn().getResponse().getForwardedUrl())
				.isEqualTo("/views/shared.html");
		assertThat(mvc.perform(get("/shared/browse.do").with(loggedIn())).andReturn().getResponse().getForwardedUrl())
				.isEqualTo("/views/publicshare.html");
	}

	// ------------------------------------------------------------------ blog on real SQL

	@Test
	@SuppressWarnings("unchecked")
	void blogPostsCanBeWrittenFoundChangedAndDeleted() throws Exception {
		assertThat(send(post("/blog/post"), "{\"topic\":\"Tom's <trip>\",\"text\":\"day 1\"}").getResponse().getStatus()).isEqualTo(201);
		String today = LocalDate.now().toString();
		Map<String, Object> list = json(mvc.perform(get("/blog/posts").param("from", today).param("to", today).with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) list.get("posts")).extracting(p -> p.get("topic")).containsExactly("Tom's <trip>");
		Map<String, Object> found = json(mvc.perform(get("/blog/posts").param("search", "<trip").with(loggedIn())).andReturn());
		assertThat((List<Map<String, Object>>) found.get("posts")).hasSize(1);

		assertThat(send(put("/blog/post").param("topic", "Tom's <trip>"), "{\"topic\":\"Trip\",\"text\":\"day 2\"}").getResponse().getStatus())
				.isEqualTo(200);
		Map<String, Object> post = json(mvc.perform(get("/blog/post").param("topic", "Trip").with(loggedIn())).andReturn());
		assertThat(post.get("text")).isEqualTo("day 2");

		assertThat(mvc.perform(delete("/blog/post").param("topic", "Trip").with(loggedIn()).with(csrf())).andReturn()
				.getResponse().getStatus()).isEqualTo(200);
		assertThat(mvc.perform(get("/blog/post").param("topic", "Trip").with(loggedIn())).andReturn().getResponse().getStatus())
				.isEqualTo(404);
	}
}
