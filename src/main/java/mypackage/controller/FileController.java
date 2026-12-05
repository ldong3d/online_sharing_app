package mypackage.controller;

import java.io.File;
import java.io.IOException;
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

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import javax.sql.DataSource;

import org.apache.commons.io.FileUtils;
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

import mypackage.model.FileAction;

/**
 * JSON API behind the home page / file manager (js/index.js): list a folder, and
 * create, rename, remove, share, move and copy folders and files. Folder and file
 * rows live in the database; files of 20 MB and over also live on disk under
 * UploadController.BASE_DIR, so those are renamed, moved, copied and deleted there too.
 */
@Controller
public class FileController {

	static final String LIST_FOLDERS = "select folder_name,folder_share,modify_date from user_folder"
			+ " where user_name=? and folder_path=? order by folder_name";
	static final String LIST_FILES = "select file_name,file_size,modify_date,file_share from user_file"
			+ " where user_name=? and folder_path=? order by file_name";
	static final String LOGIN_INFO = "select login_time,firstname,lastname from users where user_name=?";
	static final String UPDATE_LOGIN = "update users set login_time=? where user_name=?";

	static final String FOLDER_EXISTS = "select 1 from user_folder where user_name=? and folder_path=? and folder_name=?";
	static final String FILE_EXISTS = "select 1 from user_file where user_name=? and folder_path=? and file_name=?";

	static final String INSERT_FOLDER = "insert into user_folder(user_name,folder_path,folder_name,modify_date)"
			+ " values(?,?,?,?)";
	static final String RENAME_FOLDER = "update user_folder set folder_name=?,modify_date=?"
			+ " where user_name=? and folder_path=? and folder_name=?";
	static final String MOVE_FOLDER = "update user_folder set folder_path=?,modify_date=?"
			+ " where user_name=? and folder_path=? and folder_name=?";
	/** Rewrites the start of every path inside a folder: new prefix, then the rest after the old prefix. */
	static final String REPATH_SUBFOLDERS = "update user_folder set folder_path=concat(?,substring(folder_path,?))"
			+ " where user_name=? and (folder_path=? or folder_path like ?)";
	static final String REPATH_FILES = "update user_file set folder_path=concat(?,substring(folder_path,?))"
			+ " where user_name=? and (folder_path=? or folder_path like ?)";
	static final String RENAME_FILE = "update user_file set file_name=?,modify_date=?"
			+ " where user_name=? and folder_path=? and file_name=?";
	static final String MOVE_FILE = "update user_file set folder_path=?,modify_date=?"
			+ " where user_name=? and folder_path=? and file_name=?";

	static final String DELETE_FOLDER = "delete from user_folder where user_name=? and folder_path=? and folder_name=?";
	static final String DELETE_SUBFOLDERS = "delete from user_folder where user_name=? and (folder_path=? or folder_path like ?)";
	static final String DELETE_FOLDER_FILES = "delete from user_file where user_name=? and (folder_path=? or folder_path like ?)";
	static final String DELETE_FILE = "delete from user_file where user_name=? and folder_path=? and file_name=?";

	// folders shared with other users (Share With User); folder_path is the shared folder's full path
	static final String LIST_GRANTS = "select shared_with,share_date from user_folder_grant"
			+ " where owner_name=? and folder_path=? order by shared_with";
	static final String COUNT_GRANTS = "select folder_path,count(*) as shares from (select folder_path from user_folder_grant"
			+ " where owner_name=? and folder_path like ? union all select folder_path from user_folder_group_grant"
			+ " where owner_name=? and folder_path like ?) s group by folder_path";
	static final String GRANT_EXISTS = "select 1 from user_folder_grant where owner_name=? and folder_path=? and shared_with=?";
	static final String INSERT_GRANT = "insert into user_folder_grant(owner_name,folder_path,shared_with,share_date)"
			+ " values(?,?,?,?)";
	static final String DELETE_GRANT = "delete from user_folder_grant where owner_name=? and folder_path=? and shared_with=?";
	static final String DELETE_GRANTS_INSIDE = "delete from user_folder_grant"
			+ " where owner_name=? and (folder_path=? or folder_path like ?)";
	static final String REPATH_GRANTS = "update user_folder_grant set folder_path=concat(?,substring(folder_path,?))"
			+ " where owner_name=? and (folder_path=? or folder_path like ?)";
	// folders shared with a group of friends (everyone in the group)
	static final String LIST_GROUP_GRANTS = "select g.group_id,f.name,g.share_date from user_folder_group_grant g"
			+ " join friend_group f on f.group_id=g.group_id and f.owner_name=g.owner_name where g.owner_name=? and g.folder_path=?"
			+ " order by f.name";
	static final String GROUP_GRANT_EXISTS = "select 1 from user_folder_group_grant where owner_name=? and folder_path=? and group_id=?";
	static final String INSERT_GROUP_GRANT = "insert into user_folder_group_grant(owner_name,folder_path,group_id,share_date)"
			+ " values(?,?,?,?)";
	static final String DELETE_GROUP_GRANT = "delete from user_folder_group_grant where owner_name=? and folder_path=? and group_id=?";
	static final String DELETE_GROUP_GRANTS_INSIDE = "delete from user_folder_group_grant"
			+ " where owner_name=? and (folder_path=? or folder_path like ?)";
	static final String REPATH_GROUP_GRANTS = "update user_folder_group_grant set folder_path=concat(?,substring(folder_path,?))"
			+ " where owner_name=? and (folder_path=? or folder_path like ?)";
	static final String USER_EXISTS = "select 1 from users where user_name=?";

	static final String SHARE_FILE = "update user_file set file_share=? where user_name=? and folder_path=? and file_name=?";
	static final String SHARE_FOLDER = "update user_folder set folder_share=? where user_name=? and folder_path=? and folder_name=?";
	static final String SHARE_SUBFOLDERS = "update user_folder set folder_share=?"
			+ " where user_name=? and (folder_path=? or folder_path like ?)";
	static final String SHARE_FOLDER_FILES = "update user_file set file_share=?"
			+ " where user_name=? and (folder_path=? or folder_path like ?)";

	static final String LIST_SUBTREE_FOLDERS = "select folder_path,folder_name from user_folder"
			+ " where user_name=? and (folder_path=? or folder_path like ?)";
	static final String LIST_SUBTREE_FILES = "select folder_path,file_name from user_file"
			+ " where user_name=? and (folder_path=? or folder_path like ?)";
	static final String COPY_FILE = "insert into user_file(user_name,folder_path,file_name,file_size,modify_date,file,"
			+ "file_small,file_big) select user_name,?,file_name,file_size,?,file,file_small,file_big from user_file"
			+ " where user_name=? and folder_path=? and file_name=?";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDs;

	/** Sharing a folder with a group of friends. */
	@Autowired(required = false)
	private FriendGroups groups;

	// ------------------------------------------------------------------ list

	/** The folder's subfolders and files, the page language, and the "signed in as" box. */
	@RequestMapping(value = "/files/list", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> list(@RequestParam(value = "folderpath", required = false) String folderPath,
			HttpServletRequest request) {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("lang", Language.remember(request));
		folderPath = (folderPath == null || folderPath.isEmpty()) ? UploadController.ROOT : folderPath;
		if (!UploadController.isSafeFolder(folderPath)) {
			body.put("error", "Invalid folder");
			return respond(HttpStatus.BAD_REQUEST, body);
		}
		String user = request.getRemoteUser();
		body.put("user", user);
		body.put("welcome", welcome(request.getSession(), user));
		SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
		List<Map<String, Object>> folders = new ArrayList<Map<String, Object>>();
		List<Map<String, Object>> files = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection()) {
			try (PreparedStatement ps = con.prepareStatement(LIST_FOLDERS)) {
				ps.setString(1, user);
				ps.setString(2, folderPath);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						Map<String, Object> folder = new LinkedHashMap<String, Object>();
						folder.put("name", rs.getString("folder_name"));
						folder.put("share", share(rs.getString("folder_share")));
						folder.put("modified", format(iso, rs.getTimestamp("modify_date")));
						folders.add(folder);
					}
				}
			}
			Map<String, Long> grants = new java.util.HashMap<String, Long>();
			try (PreparedStatement ps = con.prepareStatement(COUNT_GRANTS)) { // shares with users and with groups
				ps.setString(1, user);
				ps.setString(2, likeInside(folderPath));
				ps.setString(3, user);
				ps.setString(4, likeInside(folderPath));
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						grants.put(rs.getString("folder_path"), rs.getLong("shares"));
					}
				}
			}
			for (Map<String, Object> folder : folders) {
				Long count = grants.get(child(folderPath, (String) folder.get("name")));
				folder.put("sharedWith", count == null ? 0L : count);
			}
			try (PreparedStatement ps = con.prepareStatement(LIST_FILES)) {
				ps.setString(1, user);
				ps.setString(2, folderPath);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						Map<String, Object> file = new LinkedHashMap<String, Object>();
						file.put("name", rs.getString("file_name"));
						file.put("size", rs.getLong("file_size"));
						file.put("share", share(rs.getString("file_share")));
						file.put("modified", format(iso, rs.getTimestamp("modify_date")));
						files.add(file);
					}
				}
			}
		} catch (SQLException e) {
			body.put("error", "Could not load this folder");
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, body);
		}
		body.put("folderPath", folderPath);
		body.put("folders", folders);
		body.put("files", files);
		return respond(HttpStatus.OK, body);
	}

	/**
	 * Name and previous login time, read once per session from the users table;
	 * the login time is then set to now (as the old home page did).
	 */
	private Map<String, Object> welcome(HttpSession session, String user) {
		if (session.getAttribute("firstname") == null && user != null) {
			try (Connection con = authDs.getConnection()) {
				try (PreparedStatement ps = con.prepareStatement(LOGIN_INFO)) {
					ps.setString(1, user);
					try (ResultSet rs = ps.executeQuery()) {
						if (rs.next()) {
							session.setAttribute("time", rs.getTimestamp("login_time"));
							session.setAttribute("firstname", nullToEmpty(rs.getString("firstname")));
							session.setAttribute("lastname", nullToEmpty(rs.getString("lastname")));
						}
					}
				}
				try (PreparedStatement ps = con.prepareStatement(UPDATE_LOGIN)) {
					ps.setTimestamp(1, new Timestamp(System.currentTimeMillis()));
					ps.setString(2, user);
					ps.executeUpdate();
				}
			} catch (SQLException e) {
				// the box just stays empty
			}
		}
		Map<String, Object> welcome = new LinkedHashMap<String, Object>();
		welcome.put("firstName", session.getAttribute("firstname"));
		welcome.put("lastName", session.getAttribute("lastname"));
		welcome.put("lastLogin", format(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss"),
				(Timestamp) session.getAttribute("time")));
		return welcome;
	}

	// ------------------------------------------------------------------ new folder

	@RequestMapping(value = "/files/folder", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> newFolder(@RequestBody FileAction action, HttpServletRequest request) {
		String folderPath = folder(action.getFolderPath());
		String name = action.getName() == null ? null : action.getName().trim();
		if (folderPath == null) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid folder"));
		}
		if (!UploadController.isSafeName(name)) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid name"));
		}
		String user = request.getRemoteUser();
		try (Connection con = ds.getConnection()) {
			if (exists(con, FOLDER_EXISTS, user, folderPath, name)) {
				return respond(HttpStatus.CONFLICT, error("A folder with this name already exists"));
			}
			update(con, INSERT_FOLDER, user, folderPath, name, now());
			return respond(HttpStatus.CREATED, ok());
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not create the folder"));
		}
	}

	// ------------------------------------------------------------------ rename

	@RequestMapping(value = "/files/rename", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> rename(@RequestBody FileAction action, HttpServletRequest request) {
		String folderPath = folder(action.getFolderPath());
		String oldName = action.getOldName();
		String newName = action.getNewName() == null ? null : action.getNewName().trim();
		boolean isFolder = "folder".equals(action.getType());
		if (folderPath == null || !("folder".equals(action.getType()) || "file".equals(action.getType()))
				|| !UploadController.isSafeName(oldName)) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
		}
		if (!UploadController.isSafeName(newName)) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid name"));
		}
		if (newName.equals(oldName)) {
			return respond(HttpStatus.OK, ok());
		}
		String user = request.getRemoteUser();
		String existsSql = isFolder ? FOLDER_EXISTS : FILE_EXISTS;
		try (Connection con = ds.getConnection()) {
			if (!exists(con, existsSql, user, folderPath, oldName)) {
				return respond(HttpStatus.NOT_FOUND, error("It does not exist any more"));
			}
			if (exists(con, existsSql, user, folderPath, newName)) {
				return respond(HttpStatus.CONFLICT, error("That name is already used here"));
			}
			con.setAutoCommit(false);
			try {
				if (isFolder) {
					update(con, RENAME_FOLDER, newName, now(), user, folderPath, oldName);
					repath(con, user, child(folderPath, oldName), child(folderPath, newName));
				} else {
					update(con, RENAME_FILE, newName, now(), user, folderPath, oldName);
				}
				con.commit();
			} catch (SQLException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(true);
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not rename"));
		}
		File from = onDisk(user, folderPath, oldName);
		if (from.exists()) {
			from.renameTo(onDisk(user, folderPath, newName));
		}
		return respond(HttpStatus.OK, ok());
	}

	// ------------------------------------------------------------------ remove

	@RequestMapping(value = "/files/remove", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> remove(@RequestBody FileAction action, HttpServletRequest request) {
		String folderPath = folder(action.getFolderPath());
		if (folderPath == null || !allSafe(action.getFolders()) || !allSafe(action.getFiles())) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
		}
		String user = request.getRemoteUser();
		try (Connection con = ds.getConnection()) {
			con.setAutoCommit(false);
			try {
				for (String name : action.getFolders()) {
					String path = child(folderPath, name);
					update(con, DELETE_FOLDER, user, folderPath, name);
					update(con, DELETE_SUBFOLDERS, user, path, likeInside(path));
					update(con, DELETE_FOLDER_FILES, user, path, likeInside(path));
					update(con, DELETE_GRANTS_INSIDE, user, path, likeInside(path));
					update(con, DELETE_GROUP_GRANTS_INSIDE, user, path, likeInside(path));
				}
				for (String name : action.getFiles()) {
					update(con, DELETE_FILE, user, folderPath, name);
				}
				con.commit();
			} catch (SQLException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(true);
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not delete"));
		}
		for (String name : action.getFolders()) {
			FileUtils.deleteQuietly(onDisk(user, folderPath, name));
		}
		for (String name : action.getFiles()) {
			File file = onDisk(user, folderPath, name);
			if (file.isFile()) {
				FileUtils.deleteQuietly(file);
			}
		}
		return respond(HttpStatus.OK, ok());
	}

	// ------------------------------------------------------------------ share

	/** shareType Public, Friend or No; a folder's setting also applies to everything inside it. */
	@RequestMapping(value = "/files/share", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> share(@RequestBody FileAction action, HttpServletRequest request) {
		String folderPath = folder(action.getFolderPath());
		String shareType = action.getShareType();
		if (folderPath == null || !("Public".equals(shareType) || "Friend".equals(shareType) || "No".equals(shareType))
				|| !allSafe(action.getFolders()) || !allSafe(action.getFiles())) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
		}
		String user = request.getRemoteUser();
		try (Connection con = ds.getConnection()) {
			con.setAutoCommit(false);
			try {
				for (String name : action.getFiles()) {
					update(con, SHARE_FILE, shareType, user, folderPath, name);
				}
				for (String name : action.getFolders()) {
					String path = child(folderPath, name);
					update(con, SHARE_FOLDER, shareType, user, folderPath, name);
					update(con, SHARE_SUBFOLDERS, shareType, user, path, likeInside(path));
					update(con, SHARE_FOLDER_FILES, shareType, user, path, likeInside(path));
				}
				con.commit();
			} catch (SQLException e) {
				con.rollback();
				throw e;
			} finally {
				con.setAutoCommit(true);
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not change sharing"));
		}
		return respond(HttpStatus.OK, ok());
	}

	// ------------------------------------------------------------------ move and copy

	@RequestMapping(value = "/files/move", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> move(@RequestBody FileAction action, HttpServletRequest request) {
		return moveOrCopy(action, request, false);
	}

	@RequestMapping(value = "/files/copy", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> copy(@RequestBody FileAction action, HttpServletRequest request) {
		return moveOrCopy(action, request, true);
	}

	/**
	 * Each item gets a result: "moved"/"copied", "exists" (same name already in the
	 * destination, nothing done) or "intoItself" (a folder into itself or its own subfolder).
	 */
	private ResponseEntity<Map<String, Object>> moveOrCopy(FileAction action, HttpServletRequest request, boolean copy) {
		String folderPath = folder(action.getFolderPath());
		String dest = folder(action.getDestFolder());
		if (folderPath == null || dest == null || !allSafe(action.getFolders()) || !allSafe(action.getFiles())) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
		}
		String user = request.getRemoteUser();
		String done = copy ? "copied" : "moved";
		List<Map<String, Object>> results = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection()) {
			for (String name : action.getFiles()) {
				String result;
				if (dest.equals(folderPath) && !copy) {
					result = done; // already there
				} else if (exists(con, FILE_EXISTS, user, dest, name)) {
					result = "exists";
				} else {
					if (copy) {
						update(con, COPY_FILE, dest, now(), user, folderPath, name);
					} else {
						update(con, MOVE_FILE, dest, now(), user, folderPath, name);
					}
					File from = onDisk(user, folderPath, name);
					if (from.isFile()) {
						copyOrMove(from, onDisk(user, dest, name), copy);
					}
					result = done;
				}
				results.add(result("file", name, result));
			}
			for (String name : action.getFolders()) {
				String from = child(folderPath, name);
				String to = child(dest, name);
				String result;
				if (dest.equals(from) || dest.startsWith(from + "/")) {
					result = "intoItself";
				} else if (exists(con, FOLDER_EXISTS, user, dest, name)) {
					result = "exists";
				} else {
					con.setAutoCommit(false);
					try {
						if (copy) {
							copyFolderRows(con, user, dest, name, from, to);
						} else {
							update(con, MOVE_FOLDER, dest, now(), user, folderPath, name);
							repath(con, user, from, to);
						}
						con.commit();
					} catch (SQLException e) {
						con.rollback();
						throw e;
					} finally {
						con.setAutoCommit(true);
					}
					File dir = onDisk(user, folderPath, name);
					if (dir.isDirectory()) {
						copyOrMove(dir, onDisk(user, dest, name), copy);
					}
					result = done;
				}
				results.add(result("folder", name, result));
			}
		} catch (SQLException e) {
			Map<String, Object> body = error(copy ? "Could not copy" : "Could not move");
			body.put("results", results);
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, body);
		}
		Map<String, Object> body = ok();
		body.put("results", results);
		return respond(HttpStatus.OK, body);
	}

	private void copyFolderRows(Connection con, String user, String dest, String name, String from, String to)
			throws SQLException {
		Timestamp now = now();
		update(con, INSERT_FOLDER, user, dest, name, now);
		List<String[]> subfolders = query(con, LIST_SUBTREE_FOLDERS, "folder_path", "folder_name", user, from,
				likeInside(from));
		for (String[] row : subfolders) {
			update(con, INSERT_FOLDER, user, to + row[0].substring(from.length()), row[1], now);
		}
		List<String[]> files = query(con, LIST_SUBTREE_FILES, "folder_path", "file_name", user, from, likeInside(from));
		for (String[] row : files) {
			update(con, COPY_FILE, to + row[0].substring(from.length()), now, user, row[0], row[1]);
		}
	}

	private static void copyOrMove(File from, File to, boolean copy) {
		try {
			if (from.isDirectory()) {
				if (copy) {
					FileUtils.copyDirectory(from, to);
				} else {
					FileUtils.moveDirectory(from, to);
				}
			} else if (copy) {
				FileUtils.copyFile(from, to);
			} else {
				FileUtils.moveFile(from, to);
			}
		} catch (IOException e) {
			// the database is already updated; a missing disk copy only affects files of 20 MB and over
		}
	}

	// ------------------------------------------------------------------ share with user

	/** Who a folder is shared with: ?folderpath=parent&name=folder. */
	@RequestMapping(value = "/files/grants", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> grants(@RequestParam(value = "folderpath", required = false) String folderPath,
			@RequestParam(value = "name", required = false) String name, HttpServletRequest request) {
		folderPath = folder(folderPath);
		if (folderPath == null || !UploadController.isSafeName(name)) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
		}
		SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
		List<Map<String, Object>> grants = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(LIST_GRANTS)) {
			bind(ps, request.getRemoteUser(), child(folderPath, name));
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> grant = new LinkedHashMap<String, Object>();
					grant.put("user", rs.getString("shared_with"));
					grant.put("date", format(iso, rs.getTimestamp("share_date")));
					grants.add(grant);
				}
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load the sharing"));
		}
		List<Map<String, Object>> groupGrants = new ArrayList<Map<String, Object>>();
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(LIST_GROUP_GRANTS)) {
			bind(ps, request.getRemoteUser(), child(folderPath, name));
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Map<String, Object> grant = new LinkedHashMap<String, Object>();
					grant.put("id", rs.getLong("group_id"));
					grant.put("name", rs.getString("name"));
					grant.put("date", format(iso, rs.getTimestamp("share_date")));
					groupGrants.add(grant);
				}
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not load the sharing"));
		}
		Map<String, Object> body = ok();
		body.put("grants", grants);
		body.put("groups", groupGrants);
		return respond(HttpStatus.OK, body);
	}

	/**
	 * Shares folder {folderPath}/{name} with {user}, or with everyone in one of your groups of
	 * friends ({group}): they can browse and download it, not change it.
	 */
	@RequestMapping(value = "/files/grant", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> grant(@RequestBody FileAction action, HttpServletRequest request) {
		String folderPath = folder(action.getFolderPath());
		String name = action.getName();
		String other = action.getUser() == null ? null : action.getUser().trim();
		String me = request.getRemoteUser();
		if (folderPath == null || !UploadController.isSafeName(name)) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
		}
		if (action.getGroup() != null) {
			return grantGroup(folderPath, name, action.getGroup(), me);
		}
		if (other == null || other.isEmpty()) {
			return respond(HttpStatus.BAD_REQUEST, error("Please type in a username"));
		}
		if (other.equals(me)) {
			return respond(HttpStatus.BAD_REQUEST, error("This is your own folder"));
		}
		try (Connection auth = authDs.getConnection()) {
			if (!exists(auth, USER_EXISTS, other)) {
				return respond(HttpStatus.NOT_FOUND, error("There is no user called " + other));
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not share the folder"));
		}
		String path = child(folderPath, name);
		try (Connection con = ds.getConnection()) {
			if (!exists(con, FOLDER_EXISTS, me, folderPath, name)) {
				return respond(HttpStatus.NOT_FOUND, error("It does not exist any more"));
			}
			if (!exists(con, GRANT_EXISTS, me, path, other)) {
				update(con, INSERT_GRANT, me, path, other, now());
			}
			return respond(HttpStatus.OK, ok());
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not share the folder"));
		}
	}

	private ResponseEntity<Map<String, Object>> grantGroup(String folderPath, String name, long group, String me) {
		String path = child(folderPath, name);
		try {
			if (groups == null || groups.nameOf(me, group) == null) {
				return respond(HttpStatus.NOT_FOUND, error("There is no such group of yours"));
			}
			try (Connection con = ds.getConnection()) {
				if (!exists(con, FOLDER_EXISTS, me, folderPath, name)) {
					return respond(HttpStatus.NOT_FOUND, error("It does not exist any more"));
				}
				if (!exists(con, GROUP_GRANT_EXISTS, me, path, group)) {
					update(con, INSERT_GROUP_GRANT, me, path, group, now());
				}
				return respond(HttpStatus.OK, ok());
			}
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not share the folder"));
		}
	}

	/** Stops sharing folder {folderPath}/{name} with {user}, or with {group}. */
	@RequestMapping(value = "/files/revoke", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> revoke(@RequestBody FileAction action, HttpServletRequest request) {
		String folderPath = folder(action.getFolderPath());
		if (folderPath == null || !UploadController.isSafeName(action.getName()) || (action.getUser() == null && action.getGroup() == null)) {
			return respond(HttpStatus.BAD_REQUEST, error("Invalid request"));
		}
		try (Connection con = ds.getConnection()) {
			if (action.getGroup() != null) {
				update(con, DELETE_GROUP_GRANT, request.getRemoteUser(), child(folderPath, action.getName()), action.getGroup());
			} else {
				update(con, DELETE_GRANT, request.getRemoteUser(), child(folderPath, action.getName()), action.getUser());
			}
			return respond(HttpStatus.OK, ok());
		} catch (SQLException e) {
			return respond(HttpStatus.INTERNAL_SERVER_ERROR, error("Could not stop sharing"));
		}
	}

	// ------------------------------------------------------------------ helpers

	/** Points every folder and file inside oldPath at newPath instead. */
	private static void repath(Connection con, String user, String oldPath, String newPath) throws SQLException {
		int rest = oldPath.length() + 1; // SQL substring() counts from 1
		update(con, REPATH_SUBFOLDERS, newPath, rest, user, oldPath, likeInside(oldPath));
		update(con, REPATH_FILES, newPath, rest, user, oldPath, likeInside(oldPath));
		update(con, REPATH_GRANTS, newPath, rest, user, oldPath, likeInside(oldPath));
		update(con, REPATH_GROUP_GRANTS, newPath, rest, user, oldPath, likeInside(oldPath));
	}

	/** LIKE pattern for everything below path; escapes \ % _ so names can't act as wildcards. */
	static String likeInside(String path) {
		return path.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "/%";
	}

	private static String child(String folderPath, String name) {
		return folderPath + "/" + name;
	}

	/** null when the folder path is not a safe "home/..." path; empty means home. */
	private static String folder(String path) {
		if (path == null || path.isEmpty()) {
			return UploadController.ROOT;
		}
		return UploadController.isSafeFolder(path) ? path : null;
	}

	private static boolean allSafe(List<String> names) {
		for (String name : names) {
			if (!UploadController.isSafeName(name)) {
				return false;
			}
		}
		return true;
	}

	static File onDisk(String user, String folderPath, String name) {
		return new File(UploadController.BASE_DIR + File.separator + user + File.separator
				+ folderPath.replace("/", File.separator) + File.separator + name);
	}

	/** Old rows store "no" in lower case (the column default); the page expects Public, Friend or No. */
	private static String share(String value) {
		if ("public".equalsIgnoreCase(value)) {
			return "Public";
		}
		if ("friend".equalsIgnoreCase(value)) {
			return "Friend";
		}
		return "No";
	}

	private static String format(SimpleDateFormat format, Timestamp time) {
		return time == null ? null : format.format(time);
	}

	private static String nullToEmpty(String s) {
		return s == null ? "" : s;
	}

	private static Timestamp now() {
		return new Timestamp(System.currentTimeMillis());
	}

	private static boolean exists(Connection con, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	private static int update(Connection con, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			bind(ps, params);
			return ps.executeUpdate();
		}
	}

	private static List<String[]> query(Connection con, String sql, String column1, String column2, Object... params)
			throws SQLException {
		List<String[]> rows = new ArrayList<String[]>();
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					rows.add(new String[] { rs.getString(column1), rs.getString(column2) });
				}
			}
		}
		return rows;
	}

	private static void bind(PreparedStatement ps, Object... params) throws SQLException {
		for (int i = 0; i < params.length; i++) {
			ps.setObject(i + 1, params[i]);
		}
	}

	private static Map<String, Object> result(String type, String name, String result) {
		Map<String, Object> item = new LinkedHashMap<String, Object>();
		item.put("type", type);
		item.put("name", name);
		item.put("result", result);
		return item;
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
