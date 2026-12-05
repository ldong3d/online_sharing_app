package mypackage.controller;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import javax.sql.DataSource;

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
 * Thumbnail page (AngularJS, see js/viewthumbnail.js) and the JSON list of a
 * folder's subfolders and pictures, which the picture page uses as well.
 */
@Controller
public class ViewThumbnailController {

	static final String LIST_SUBFOLDERS = "select folder_name from user_folder where user_name=? and folder_path=?"
			+ " order by folder_name";
	static final String LIST_PICTURES = "select file_name from user_file where user_name=? and folder_path=?"
			+ " and lower(file_name) like '%.jpg' order by file_name";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@RequestMapping(value = "/viewthumbnail.do", method = RequestMethod.GET)
	public String getViewThumbnailPage(HttpServletRequest request) {
		Language.remember(request);
		return "viewthumbnail";
	}

	/** {"lang":..,"folderPath":..,"folders":[names],"pictures":[.jpg file names]} */
	@RequestMapping(value = "/pictures", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<Map<String, Object>> listPictures(
			@RequestParam(value = "folderpath", required = false) String folderPath, HttpServletRequest request) {
		String lang = Language.remember(request);
		if (folderPath == null || folderPath.isEmpty()) {
			folderPath = UploadController.ROOT;
		}
		Map<String, Object> body = new LinkedHashMap<String, Object>();
		body.put("lang", lang);
		if (!UploadController.isSafeFolder(folderPath)) {
			body.put("error", "Invalid folder");
			return new ResponseEntity<Map<String, Object>>(body, HttpStatus.BAD_REQUEST);
		}
		String user = request.getRemoteUser();
		try (Connection con = ds.getConnection()) {
			body.put("folderPath", folderPath);
			body.put("folders", names(con, LIST_SUBFOLDERS, user, folderPath, "folder_name"));
			body.put("pictures", names(con, LIST_PICTURES, user, folderPath, "file_name"));
			return new ResponseEntity<Map<String, Object>>(body, HttpStatus.OK);
		} catch (SQLException e) {
			body.remove("folderPath");
			body.put("error", "Could not load pictures");
			return new ResponseEntity<Map<String, Object>>(body, HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private static List<String> names(Connection con, String sql, String user, String folderPath, String column)
			throws SQLException {
		List<String> names = new ArrayList<String>();
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, user);
			ps.setString(2, folderPath);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					names.add(rs.getString(column));
				}
			}
		}
		return names;
	}
}
