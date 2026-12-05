package mypackage.controller;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import mypackage.model.FolderNode;

/**
 * Upload page (AngularJS, see js/upload.js), the folder tree it shows, and the
 * upload endpoint. Files under 20 MB are stored in the database; larger files
 * go to BASE_DIR on disk and only their path is stored.
 */
@Controller
public class UploadController {

	static final String BASE_DIR = "c:" + File.separator + "mywebdb" + File.separator + "upload";
	static final long DISK_THRESHOLD = 20000000L;
	static final String ROOT = "home";

	static final String LIST_FOLDERS = "select folder_path,folder_name from user_folder where user_name=?";
	static final String INSERT_FILE = "insert into user_file (user_name,folder_path,file_name,file_size,modify_date,file)"
			+ " values(?,?,?,?,?,?)";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@RequestMapping(value = "/upload", method = RequestMethod.GET)
	public String getUploadPage(HttpServletRequest request) {
		rememberLanguage(request);
		return "upload";
	}

	/** The user's folder tree, rooted at "home", plus the page language (en or ch). */
	@RequestMapping(value = "/upload/folders", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> getFolders(HttpServletRequest request) {
		String lang = rememberLanguage(request);
		List<String[]> rows = new ArrayList<String[]>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(LIST_FOLDERS)) {
			ps.setString(1, request.getRemoteUser());
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					rows.add(new String[] { rs.getString("folder_path"), rs.getString("folder_name") });
				}
			}
		} catch (SQLException e) {
			return new ResponseEntity<Map<String, Object>>(error("Could not load folders"),
					HttpStatus.INTERNAL_SERVER_ERROR);
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("lang", lang);
		body.put("root", buildTree(rows));
		return new ResponseEntity<Map<String, Object>>(body, HttpStatus.OK);
	}

	/** Builds the tree from (folder_path, folder_name) rows; children are sorted by name. */
	static FolderNode buildTree(List<String[]> rows) {
		Map<String, List<String>> childrenByParent = new HashMap<String, List<String>>();
		for (String[] row : rows) {
			List<String> names = childrenByParent.get(row[0]);
			if (names == null) {
				names = new ArrayList<String>();
				childrenByParent.put(row[0], names);
			}
			names.add(row[1]);
		}
		FolderNode root = new FolderNode(ROOT, ROOT);
		addChildren(root, childrenByParent);
		return root;
	}

	private static void addChildren(FolderNode parent, Map<String, List<String>> childrenByParent) {
		List<String> names = childrenByParent.get(parent.getPath());
		if (names == null) {
			return;
		}
		Collections.sort(names, new Comparator<String>() {
			@Override
			public int compare(String a, String b) {
				return a.compareToIgnoreCase(b);
			}
		});
		for (String name : names) {
			FolderNode child = new FolderNode(name, parent.getPath() + "/" + name);
			parent.getChildren().add(child);
			addChildren(child, childrenByParent);
		}
	}

	/** Applies ?lang=en|ch to the session and returns the language to use. */
	private static String rememberLanguage(HttpServletRequest request) {
		String lang = request.getParameter("lang");
		if ("ch".equals(lang) || "en".equals(lang)) {
			request.getSession().setAttribute("lang", lang);
			return lang;
		}
		Object saved = request.getSession().getAttribute("lang");
		return "ch".equals(saved) ? "ch" : "en";
	}

	/**
	 * Stores one file. The body is the raw file; X-File-Name carries the file name,
	 * URL-encoded (encodeURIComponent) so any characters survive the HTTP header.
	 */
	@RequestMapping(value = "/upload", method = RequestMethod.POST, consumes = "application/octet-stream",
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> doUploadPost(@RequestBody byte[] fileData,
			@RequestParam(value = "folderpath", required = false) String folderPath, HttpServletRequest request) {
		String user = request.getRemoteUser();
		if (folderPath == null || folderPath.isEmpty()) {
			folderPath = ROOT;
		}
		String fileName = decode(request.getHeader("X-File-Name"));
		if (!isSafeName(fileName)) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid file name"));
		}
		if (!isSafeFolder(folderPath)) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid folder"));
		}
		Timestamp modifyDate = new Timestamp(System.currentTimeMillis());

		if (fileData.length < DISK_THRESHOLD) {
			try (Connection con = ds.getConnection()) {
				insertFile(con, user, folderPath, fileName, fileData.length, modifyDate, fileData);
				return respond(HttpStatus.OK, ok());
			} catch (SQLException e) {
				return respond(HttpStatus.BAD_REQUEST, error("Upload failed"));
			}
		}

		File dir = new File(BASE_DIR + File.separator + user + File.separator + folderPath.replace("/", File.separator));
		File target = new File(dir, fileName);
		if (target.exists()) {
			return respond(HttpStatus.CONFLICT, error("File already exists"));
		}
		try {
			if (!dir.isDirectory() && !dir.mkdirs()) {
				return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not create folder"));
			}
			Files.write(target.toPath(), fileData);
		} catch (IOException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not save file"));
		}
		try (Connection con = ds.getConnection()) {
			insertFile(con, user, folderPath, fileName, fileData.length, modifyDate, target.getPath());
			return respond(HttpStatus.OK, ok());
		} catch (SQLException e) {
			target.delete();
			return respond(HttpStatus.BAD_REQUEST, error("Upload failed"));
		}
	}

	private static void insertFile(Connection con, String user, String folderPath, String fileName, long size,
			Timestamp modifyDate, Object content) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(INSERT_FILE)) {
			ps.setString(1, user);
			ps.setString(2, folderPath);
			ps.setString(3, fileName);
			ps.setString(4, String.valueOf(size));
			ps.setTimestamp(5, modifyDate);
			if (content instanceof byte[]) {
				ps.setBytes(6, (byte[]) content);
			} else {
				ps.setString(6, (String) content);
			}
			ps.executeUpdate();
		}
	}

	private static String decode(String header) {
		if (header == null) {
			return null;
		}
		try {
			return URLDecoder.decode(header, "UTF-8");
		} catch (UnsupportedEncodingException | IllegalArgumentException e) {
			return null;
		}
	}

	/** A plain file name: no folders, no "." or "..". */
	static boolean isSafeName(String name) {
		return name != null && !name.trim().isEmpty() && !name.contains("/") && !name.contains("\\")
				&& !name.equals(".") && !name.equals("..") && name.indexOf('\0') < 0;
	}

	/** "home" or "home/..." with no empty, "." or ".." parts and no backslashes. */
	static boolean isSafeFolder(String path) {
		if (path.contains("\\") || path.indexOf('\0') >= 0) {
			return false;
		}
		String[] parts = path.split("/", -1);
		if (!ROOT.equals(parts[0])) {
			return false;
		}
		for (String part : parts) {
			if (part.isEmpty() || part.equals(".") || part.equals("..")) {
				return false;
			}
		}
		return true;
	}

	private static Map<String, Object> ok() {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("success", true);
		return body;
	}

	private static Map<String, Object> error(String message) {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("success", false);
		body.put("error", message);
		return body;
	}

	private static ResponseEntity<Map<String, Object>> respond(HttpStatus status, Map<String, Object> body) {
		return new ResponseEntity<Map<String, Object>>(body, status);
	}
}
