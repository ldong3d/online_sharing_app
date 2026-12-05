package mypackage.controller;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Public share pages and their data. Everything under /public/ is open without
 * logging in (see web.xml), so every query here only returns items marked Public.
 * A visitor names the owner (?user=, or p2 in the page URLs) and the folder.
 */
@Controller
public class PublicController {

	static final String PUBLIC = "lower(%s)='public'";
	static final String LIST_FOLDERS = "select folder_name,modify_date from user_folder where user_name=? and folder_path=?"
			+ " and " + String.format(PUBLIC, "folder_share") + " order by folder_name";
	static final String LIST_FILES = "select file_name,file_size,modify_date from user_file where user_name=? and folder_path=?"
			+ " and " + String.format(PUBLIC, "file_share") + " order by file_name";
	static final String OWNER = "select firstname,lastname from users where user_name=?";
	static final String GET_PICTURE = "select file_%s,file from user_file where user_name=? and folder_path=? and file_name=?"
			+ " and " + String.format(PUBLIC, "file_share");
	static final String SAVE_RESIZED = "update user_file set file_%s=? where user_name=? and folder_path=? and file_name=?";
	static final String GET_FILE = "select file_size,file from user_file where user_name=? and folder_path=? and file_name=?"
			+ " and " + String.format(PUBLIC, "file_share");
	static final String LIST_SUBTREE_FILES = "select folder_path,file_name,file_size,file from user_file"
			+ " where user_name=? and (folder_path=? or folder_path like ?) and " + String.format(PUBLIC, "file_share")
			+ " order by folder_path,file_name";

	private static final Charset GB2312 = Charset.forName("GB2312");

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDs;

	// ------------------------------------------------------------------ pages

	@RequestMapping(value = "/public/publicshare.do", method = RequestMethod.GET)
	public String getSharePage(HttpServletRequest request) {
		Language.remember(request);
		return "publicshare";
	}

	@RequestMapping(value = "/public/publicviewthumbnail.do", method = RequestMethod.GET)
	public String getThumbnailPage(HttpServletRequest request) {
		Language.remember(request);
		return "viewthumbnail"; // the same page as for your own pictures; js/picturesource.js sees the /public/ URL
	}

	@RequestMapping(value = "/public/publicviewpicture.do", method = RequestMethod.GET)
	public String getPicturePage(HttpServletRequest request) {
		Language.remember(request);
		return "viewpicture"; // the same page as for your own pictures; js/picturesource.js sees the /public/ URL
	}

	// ------------------------------------------------------------------ data

	/** The owner's public folders and files in one folder, and the owner's name. */
	@RequestMapping(value = "/public/files", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> files(@RequestParam(value = "user", required = false) String user,
			@RequestParam(value = "folderpath", required = false) String folderPath, HttpServletRequest request) {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("lang", Language.remember(request));
		folderPath = folderOrHome(folderPath);
		if (!UploadController.isSafeName(user) || folderPath == null) {
			body.put("error", "Invalid share link");
			return respond(HttpStatus.BAD_REQUEST, body);
		}
		SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
		List<Map<String, Object>> folders = new ArrayList<Map<String, Object>>();
		List<Map<String, Object>> files = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection()) {
			try (PreparedStatement ps = statement(con, LIST_FOLDERS, user, folderPath); ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> folder = new LinkedHashMap<String, Object>();
					folder.put("name", rs.getString("folder_name"));
					folder.put("modified", format(iso, rs.getTimestamp("modify_date")));
					folders.add(folder);
				}
			}
			try (PreparedStatement ps = statement(con, LIST_FILES, user, folderPath); ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> file = new LinkedHashMap<String, Object>();
					file.put("name", rs.getString("file_name"));
					file.put("size", rs.getLong("file_size"));
					file.put("modified", format(iso, rs.getTimestamp("modify_date")));
					files.add(file);
				}
			}
		} catch (SQLException e) {
			body.put("error", "Could not load this folder");
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, body);
		}
		body.put("owner", owner(user));
		body.put("user", user);
		body.put("folderPath", folderPath);
		body.put("folders", folders);
		body.put("files", files);
		return respond(HttpStatus.OK, body);
	}

	/** Same shape as /pictures (the private thumbnail list), for the public picture pages. */
	@RequestMapping(value = "/public/pictures", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> pictures(@RequestParam(value = "user", required = false) String user,
			@RequestParam(value = "folderpath", required = false) String folderPath, HttpServletRequest request) {
		ResponseEntity<Map<String, Object>> listing = files(user, folderPath, request);
		Map<String, Object> source = listing.getBody();
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("lang", source.get("lang"));
		if (listing.getStatusCode() != HttpStatus.OK) {
			body.put("error", source.get("error"));
			return respond(listing.getStatusCode(), body);
		}
		body.put("folderPath", source.get("folderPath"));
		body.put("folders", names(source.get("folders"), false));
		body.put("pictures", names(source.get("files"), true));
		return respond(HttpStatus.OK, body);
	}

	/** A public picture, resized to 150 (small) or 800 (big) pixels wide; the resized copy is kept. */
	@RequestMapping(value = "/public/picture", method = RequestMethod.GET)
	public void picture(@RequestParam(value = "user", required = false) String user,
			@RequestParam(value = "folderpath", required = false) String folderPath,
			@RequestParam(value = "pic", required = false) String pic,
			@RequestParam(value = "size", required = false) String size, HttpServletResponse response)
			throws IOException {
		folderPath = folderOrHome(folderPath);
		if (!"big".equals(size)) {
			size = "small";
		}
		if (!UploadController.isSafeName(user) || folderPath == null || !UploadController.isSafeName(pic)) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		byte[] image;
		try (Connection con = ds.getConnection();
				PreparedStatement ps = statement(con, String.format(GET_PICTURE, size), user, folderPath, pic);
				ResultSet rs = ps.executeQuery()) {
			if (!rs.next()) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			image = bytes(rs.getBlob("file_" + size));
			if (image == null) {
				image = resize(bytes(rs.getBlob("file")), "big".equals(size) ? 800 : 150);
				if (image == null) {
					response.sendError(HttpServletResponse.SC_NOT_FOUND);
					return;
				}
				try (PreparedStatement save = statement(con, String.format(SAVE_RESIZED, size), image, user, folderPath, pic)) {
					save.executeUpdate();
				} catch (SQLException e) {
					// still show the picture; it is just resized again next time
				}
			}
		} catch (SQLException e) {
			response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			return;
		}
		response.setContentType("image/jpeg");
		response.setContentLength(image.length);
		response.getOutputStream().write(image);
	}

	/** Zip of the chosen public files and the public files inside the chosen folders. */
	@RequestMapping(value = "/public/download", method = RequestMethod.GET)
	public void download(@RequestParam(value = "user", required = false) String user,
			@RequestParam(value = "folderpath", required = false) String folderPath,
			@RequestParam(value = "file", required = false) List<String> files,
			@RequestParam(value = "folder", required = false) List<String> folders, HttpServletResponse response)
			throws IOException {
		folderPath = folderOrHome(folderPath);
		files = files == null ? new ArrayList<String>() : files;
		folders = folders == null ? new ArrayList<String>() : folders;
		boolean namesOk = true;
		for (String name : files) {
			namesOk &= UploadController.isSafeName(name);
		}
		for (String name : folders) {
			namesOk &= UploadController.isSafeName(name);
		}
		if (!UploadController.isSafeName(user) || folderPath == null || !namesOk) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		String zipName = folderPath.substring(folderPath.lastIndexOf('/') + 1);
		String encoded = URLEncoder.encode(zipName, "UTF-8").replace("+", "%20");
		response.setContentType("application/zip");
		response.setHeader("Content-Disposition",
				"attachment; filename=\"" + encoded + ".zip\"; filename*=UTF-8''" + encoded + ".zip");
		try (Connection con = ds.getConnection();
				ZipOutputStream zip = new ZipOutputStream(response.getOutputStream(), GB2312)) {
			for (String name : files) {
				try (PreparedStatement ps = statement(con, GET_FILE, user, folderPath, name);
						ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						addEntry(zip, name, rs, user, folderPath, name);
					}
				}
			}
			for (String name : folders) {
				String path = folderPath + "/" + name;
				try (PreparedStatement ps = statement(con, LIST_SUBTREE_FILES, user, path, FileController.likeInside(path));
						ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						String rowPath = rs.getString("folder_path");
						String fileName = rs.getString("file_name");
						String entry = rowPath.substring(folderPath.length() + 1) + "/" + fileName;
						addEntry(zip, entry, rs, user, rowPath, fileName);
					}
				}
			}
		} catch (SQLException e) {
			if (!response.isCommitted()) {
				response.reset();
				response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			}
		}
	}

	// ------------------------------------------------------------------ helpers

	private static void addEntry(ZipOutputStream zip, String entry, ResultSet rs, String user, String folderPath,
			String fileName) throws SQLException, IOException {
		if (rs.getLong("file_size") < UploadController.DISK_THRESHOLD) {
			Blob blob = rs.getBlob("file");
			if (blob == null) {
				return;
			}
			zip.putNextEntry(new ZipEntry(entry));
			try (InputStream in = blob.getBinaryStream()) {
				StreamUtils.copy(in, zip);
			}
		} else {
			File onDisk = FileController.onDisk(user, folderPath, fileName);
			if (!onDisk.isFile()) {
				return;
			}
			zip.putNextEntry(new ZipEntry(entry));
			Files.copy(onDisk.toPath(), zip);
		}
		zip.closeEntry();
	}

	/** Scales to the given width keeping the shape; null if the bytes are not a picture. */
	static byte[] resize(byte[] original, int width) throws IOException {
		if (original == null) {
			return null;
		}
		BufferedImage image = ImageIO.read(new ByteArrayInputStream(original));
		if (image == null) {
			return null;
		}
		int height = Math.max(1, Math.round(width * (float) image.getHeight() / image.getWidth()));
		BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = resized.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(image, 0, 0, width, height, null);
		g.dispose();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(resized, "jpg", out);
		return out.toByteArray();
	}

	private Map<String, Object> owner(String user) {
		Map<String, Object> owner = new LinkedHashMap<String, Object>();
		owner.put("firstName", "");
		owner.put("lastName", "");
		try (Connection con = authDs.getConnection(); PreparedStatement ps = statement(con, OWNER, user);
				ResultSet rs = ps.executeQuery()) {
			if (rs.next()) {
				owner.put("firstName", nullToEmpty(rs.getString("firstname")));
				owner.put("lastName", nullToEmpty(rs.getString("lastname")));
			}
		} catch (SQLException e) {
			// show the share without a name
		}
		return owner;
	}

	@SuppressWarnings("unchecked")
	private static List<String> names(Object items, boolean picturesOnly) {
		List<String> names = new ArrayList<String>();
		for (Map<String, Object> item : (List<Map<String, Object>>) items) {
			String name = (String) item.get("name");
			if (!picturesOnly || name.toLowerCase().endsWith(".jpg")) {
				names.add(name);
			}
		}
		return names;
	}

	private static byte[] bytes(Blob blob) throws SQLException, IOException {
		if (blob == null) {
			return null;
		}
		try (InputStream in = blob.getBinaryStream()) {
			return StreamUtils.copyToByteArray(in);
		}
	}

	private static PreparedStatement statement(Connection con, String sql, Object... params) throws SQLException {
		PreparedStatement ps = con.prepareStatement(sql);
		for (int i = 0; i < params.length; i++) {
			ps.setObject(i + 1, params[i]);
		}
		return ps;
	}

	private static String folderOrHome(String path) {
		if (path == null || path.isEmpty()) {
			return UploadController.ROOT;
		}
		return UploadController.isSafeFolder(path) ? path : null;
	}

	private static String format(SimpleDateFormat format, Timestamp time) {
		return time == null ? null : format.format(time);
	}

	private static String nullToEmpty(String s) {
		return s == null ? "" : s;
	}

	private static ResponseEntity<Map<String, Object>> respond(HttpStatus status, Map<String, Object> body) {
		return new ResponseEntity<Map<String, Object>>(body, status);
	}
}
