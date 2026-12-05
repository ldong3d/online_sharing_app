package mypackage.controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Folders other users shared with the logged-in user (Share With User on the home page).
 * The "Shared With Me" page lists them; browsing reuses the public share pages under
 * /shared/ (js/picturesource.js sees the URL). Access is view and download only, and is
 * checked on every request: the folder asked for must be a shared folder or inside one.
 */
@Controller
public class SharedController {

	// shared with me directly, or with a group of friends the owner put me in (a folder or blog
	// shared both ways comes twice: list() keeps the first)
	static final String SHARED_WITH_ME = "select owner_name,folder_path,share_date from user_folder_grant where shared_with=?"
			+ " union select g.owner_name,g.folder_path,g.share_date from user_folder_group_grant g" + FriendGroups.MEMBERS_OF_GRANT
			+ " where m.member_name=? order by owner_name,folder_path,share_date";
	static final String BLOGS_SHARED_WITH_ME = "select owner_name,share_date from user_blog_grant where shared_with=?"
			+ " union select g.owner_name,g.share_date from user_blog_group_grant g" + FriendGroups.MEMBERS_OF_GRANT
			+ " where m.member_name=? order by owner_name,share_date";
	static final String GRANTED_PATHS = "select folder_path from user_folder_grant where owner_name=? and shared_with=?"
			+ " union select g.folder_path from user_folder_group_grant g" + FriendGroups.MEMBERS_OF_GRANT
			+ " where g.owner_name=? and m.member_name=?";
	static final String OWNER_NAME = "select firstname,lastname from users where user_name=?";

	private static final String NOT_SHARED = "This folder is not shared with you";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@Autowired
	@Qualifier("authDataSource")
	private DataSource authDs;

	/** Project boards shared with the user. */
	@Autowired
	private BoardStore boards;

	/** Lists, pictures and zips come from the public share code, without its Public filter. */
	@Autowired
	private PublicController reader;

	// ------------------------------------------------------------------ pages

	@RequestMapping(value = "/shared.do", method = RequestMethod.GET)
	public String getSharedWithMePage(HttpServletRequest request) {
		Language.remember(request);
		return "shared";
	}

	@RequestMapping(value = "/shared/browse.do", method = RequestMethod.GET)
	public String getBrowsePage(HttpServletRequest request) {
		Language.remember(request);
		return "publicshare";
	}

	@RequestMapping(value = "/shared/viewthumbnail.do", method = RequestMethod.GET)
	public String getThumbnailPage(HttpServletRequest request) {
		Language.remember(request);
		return "viewthumbnail";
	}

	@RequestMapping(value = "/shared/viewpicture.do", method = RequestMethod.GET)
	public String getPicturePage(HttpServletRequest request) {
		Language.remember(request);
		return "viewpicture";
	}

	// ------------------------------------------------------------------ data

	/**
	 * {"lang":..,"shares":[{owner, ownerName, folderPath, name, date}],"blogs":[{owner, ownerName, date}],
	 * "boards":[{id, title, owner, ownerName, canEdit, date}]}
	 */
	@RequestMapping(value = "/shared/list", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	@SuppressWarnings("unchecked")
	public ResponseEntity<Map<String, Object>> list(HttpServletRequest request) {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("lang", Language.remember(request));
		SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
		List<Map<String, Object>> shares = new ArrayList<Map<String, Object>>();
		java.util.Set<String> seen = new java.util.HashSet<String>(); // shared directly and through a group: once
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(SHARED_WITH_ME)) {
			ps.setString(1, request.getRemoteUser());
			ps.setString(2, request.getRemoteUser());
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					String path = rs.getString("folder_path");
					if (!seen.add(rs.getString("owner_name") + "/" + path)) {
						continue;
					}
					Timestamp date = rs.getTimestamp("share_date");
					Map<String, Object> share = new LinkedHashMap<String, Object>();
					share.put("owner", rs.getString("owner_name"));
					share.put("folderPath", path);
					share.put("name", path.substring(path.lastIndexOf('/') + 1));
					share.put("date", date == null ? null : iso.format(date));
					shares.add(share);
				}
			}
			try (PreparedStatement blogs = con.prepareStatement(BLOGS_SHARED_WITH_ME)) {
				blogs.setString(1, request.getRemoteUser());
				blogs.setString(2, request.getRemoteUser());
				try (ResultSet rs = blogs.executeQuery()) {
					List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
					while (rs.next()) {
						if (!seen.add("blog:" + rs.getString("owner_name"))) {
							continue;
						}
						Timestamp date = rs.getTimestamp("share_date");
						Map<String, Object> blog = new LinkedHashMap<String, Object>();
						blog.put("owner", rs.getString("owner_name"));
						blog.put("date", date == null ? null : iso.format(date));
						list.add(blog);
					}
					body.put("blogs", list);
				}
			}
			body.put("boards", boards.boardsSharedWith(request.getRemoteUser()));
		} catch (SQLException e) {
			body.put("error", "Could not load the shared folders");
			return new ResponseEntity<Map<String, Object>>(body, HttpStatus.INTERNAL_SERVER_ERROR);
		}
		Map<String, String> names = new HashMap<String, String>();
		List<Map<String, Object>> everything = new ArrayList<Map<String, Object>>(shares);
		everything.addAll((List<Map<String, Object>>) body.get("blogs"));
		everything.addAll((List<Map<String, Object>>) body.get("boards"));
		for (Map<String, Object> share : everything) {
			String owner = (String) share.get("owner");
			if (!names.containsKey(owner)) {
				names.put(owner, ownerName(owner));
			}
			share.put("ownerName", names.get(owner));
		}
		body.put("shares", shares);
		return new ResponseEntity<Map<String, Object>>(body, HttpStatus.OK);
	}

	@RequestMapping(value = "/shared/files", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> files(@RequestParam(value = "user", required = false) String owner,
			@RequestParam(value = "folderpath", required = false) String folderPath, HttpServletRequest request) {
		if (!canRead(owner, request.getRemoteUser(), folderPath)) {
			return notShared(request);
		}
		return reader.files(owner, folderPath, request, false);
	}

	@RequestMapping(value = "/shared/pictures", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> pictures(@RequestParam(value = "user", required = false) String owner,
			@RequestParam(value = "folderpath", required = false) String folderPath, HttpServletRequest request) {
		if (!canRead(owner, request.getRemoteUser(), folderPath)) {
			return notShared(request);
		}
		return reader.pictures(owner, folderPath, request, false);
	}

	@RequestMapping(value = "/shared/picture", method = RequestMethod.GET)
	public void picture(@RequestParam(value = "user", required = false) String owner,
			@RequestParam(value = "folderpath", required = false) String folderPath,
			@RequestParam(value = "pic", required = false) String pic,
			@RequestParam(value = "size", required = false) String size, HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		if (!canRead(owner, request.getRemoteUser(), folderPath)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		reader.picture(owner, folderPath, pic, size, response, false);
	}

	@RequestMapping(value = "/shared/download", method = RequestMethod.GET)
	public void download(@RequestParam(value = "user", required = false) String owner,
			@RequestParam(value = "folderpath", required = false) String folderPath,
			@RequestParam(value = "file", required = false) List<String> files,
			@RequestParam(value = "folder", required = false) List<String> folders, HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		if (!canRead(owner, request.getRemoteUser(), folderPath)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		reader.download(owner, folderPath, files, folders, response, false);
	}

	// ------------------------------------------------------------------ access

	/** True when owner shared folderPath, or a folder it is inside, with me. */
	boolean canRead(String owner, String me, String folderPath) {
		if (me == null || !UploadController.isSafeName(owner) || owner.equals(me) || folderPath == null
				|| !UploadController.isSafeFolder(folderPath)) {
			return false;
		}
		try (Connection con = ds.getConnection(); PreparedStatement ps = con.prepareStatement(GRANTED_PATHS)) {
			ps.setString(1, owner);
			ps.setString(2, me);
			ps.setString(3, owner);
			ps.setString(4, me);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					String granted = rs.getString("folder_path");
					if (folderPath.equals(granted) || folderPath.startsWith(granted + "/")) {
						return true;
					}
				}
			}
		} catch (SQLException e) {
			return false;
		}
		return false;
	}

	private String ownerName(String owner) {
		try (Connection con = authDs.getConnection(); PreparedStatement ps = con.prepareStatement(OWNER_NAME)) {
			ps.setString(1, owner);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					String name = ((rs.getString("lastname") == null ? "" : rs.getString("lastname")) + "  "
							+ (rs.getString("firstname") == null ? "" : rs.getString("firstname"))).trim();
					return name.isEmpty() ? owner : name;
				}
			}
		} catch (SQLException e) {
			// fall back to the login name
		}
		return owner;
	}

	private static ResponseEntity<Map<String, Object>> notShared(HttpServletRequest request) {
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("lang", Language.remember(request));
		body.put("error", NOT_SHARED);
		return new ResponseEntity<Map<String, Object>>(body, HttpStatus.NOT_FOUND);
	}
}
