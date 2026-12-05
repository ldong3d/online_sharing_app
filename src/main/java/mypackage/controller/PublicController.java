package mypackage.controller;

import java.io.IOException;
import java.io.InputStream;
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
import java.util.zip.ZipOutputStream;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
 * Public share pages and their data (SharedController reuses the data methods, without
 * the Public filter, for folders shared with one user). Everything under /public/ is open without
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
	// the same queries without the Public filter, for folders shared with a user (SharedController)
	static final String LIST_FOLDERS_ALL = "select folder_name,modify_date from user_folder where user_name=? and folder_path=?"
			+ " order by folder_name";
	static final String LIST_FILES_ALL = "select file_name,file_size,modify_date from user_file where user_name=? and folder_path=?"
			+ " order by file_name";
	static final String GET_PICTURE_ALL = "select file_%s,file from user_file where user_name=? and folder_path=? and file_name=?";
	static final String GET_FILE_ALL = "select file_size,file from user_file where user_name=? and folder_path=? and file_name=?";
	static final String LIST_SUBTREE_FILES_ALL = "select folder_path,file_name,file_size,file from user_file"
			+ " where user_name=? and (folder_path=? or folder_path like ?) order by folder_path,file_name";
	static final String LIST_SUBTREE_FILES = "select folder_path,file_name,file_size,file from user_file"
			+ " where user_name=? and (folder_path=? or folder_path like ?) and " + String.format(PUBLIC, "file_share")
			+ " order by folder_path,file_name";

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
		return files(user, folderPath, request, true);
	}

	/** publicOnly: only items marked Public; otherwise everything (the caller has checked access). */
	ResponseEntity<Map<String, Object>> files(String user, String folderPath, HttpServletRequest request, boolean publicOnly) {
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
			try (PreparedStatement ps = statement(con, publicOnly ? LIST_FOLDERS : LIST_FOLDERS_ALL, user, folderPath); ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> folder = new LinkedHashMap<String, Object>();
					folder.put("name", rs.getString("folder_name"));
					folder.put("modified", format(iso, rs.getTimestamp("modify_date")));
					folders.add(folder);
				}
			}
			try (PreparedStatement ps = statement(con, publicOnly ? LIST_FILES : LIST_FILES_ALL, user, folderPath); ResultSet rs = ps.executeQuery()) {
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
		return pictures(user, folderPath, request, true);
	}

	ResponseEntity<Map<String, Object>> pictures(String user, String folderPath, HttpServletRequest request, boolean publicOnly) {
		ResponseEntity<Map<String, Object>> listing = files(user, folderPath, request, publicOnly);
		Map<String, Object> source = listing.getBody();
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("lang", source.get("lang"));
		if (listing.getStatusCode() != HttpStatus.OK) {
			body.put("error", source.get("error"));
			return new ResponseEntity<Map<String, Object>>(body, listing.getStatusCode());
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
		picture(user, folderPath, pic, size, response, true);
	}

	void picture(String user, String folderPath, String pic, String size, HttpServletResponse response, boolean publicOnly)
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
				PreparedStatement ps = statement(con, String.format(publicOnly ? GET_PICTURE : GET_PICTURE_ALL, size), user, folderPath, pic);
				ResultSet rs = ps.executeQuery()) {
			if (!rs.next()) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			image = bytes(rs.getBlob("file_" + size));
			if (image == null) {
				image = Pictures.resize(bytes(rs.getBlob("file")), "big".equals(size) ? Pictures.BIG_WIDTH : Pictures.SMALL_WIDTH);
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
		download(user, folderPath, files, folders, response, true);
	}

	void download(String user, String folderPath, List<String> files, List<String> folders, HttpServletResponse response,
			boolean publicOnly) throws IOException {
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
		response.setContentType("application/zip");
		response.setHeader("Content-Disposition", Zips.contentDisposition(folderPath.substring(folderPath.lastIndexOf('/') + 1)));
		try (Connection con = ds.getConnection();
				ZipOutputStream zip = new ZipOutputStream(response.getOutputStream(), Zips.ENTRY_NAMES)) {
			for (String name : files) {
				try (PreparedStatement ps = statement(con, publicOnly ? GET_FILE : GET_FILE_ALL, user, folderPath, name);
						ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						Zips.addEntry(zip, name, rs, user, folderPath, name);
					}
				}
			}
			for (String name : folders) {
				String path = folderPath + "/" + name;
				try (PreparedStatement ps = statement(con, publicOnly ? LIST_SUBTREE_FILES : LIST_SUBTREE_FILES_ALL, user, path, FileController.likeInside(path));
						ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						String rowPath = rs.getString("folder_path");
						String fileName = rs.getString("file_name");
						String entry = rowPath.substring(folderPath.length() + 1) + "/" + fileName;
						Zips.addEntry(zip, entry, rs, user, rowPath, fileName);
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
