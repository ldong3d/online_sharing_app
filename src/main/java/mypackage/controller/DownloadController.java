package mypackage.controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.zip.ZipOutputStream;

import javax.sql.DataSource;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * Zip download of the logged-in user's files and folders:
 * /download.do?folderpath=..&file=..&file=..&folder=.. (named after the folder).
 */
@Controller
public class DownloadController {

	static final String GET_FILE = "select file_size,file from user_file where user_name=? and folder_path=? and file_name=?";
	static final String LIST_SUBTREE_FILES = "select folder_path,file_name,file_size,file from user_file"
			+ " where user_name=? and (folder_path=? or folder_path like ?) order by folder_path,file_name";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@RequestMapping(value = "/download.do", method = RequestMethod.GET)
	public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		String user = request.getRemoteUser();
		String folderPath = request.getParameter("folderpath");
		if (folderPath == null || folderPath.isEmpty()) {
			folderPath = UploadController.ROOT;
		}
		String[] files = request.getParameterValues("file");
		String[] folders = request.getParameterValues("folder");
		files = files == null ? new String[0] : files;
		folders = folders == null ? new String[0] : folders;
		boolean namesOk = UploadController.isSafeFolder(folderPath);
		for (String name : files) {
			namesOk &= UploadController.isSafeName(name);
		}
		for (String name : folders) {
			namesOk &= UploadController.isSafeName(name);
		}
		if (!namesOk) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		response.setContentType("application/zip");
		response.setHeader("Content-Disposition", Zips.contentDisposition(folderPath.substring(folderPath.lastIndexOf('/') + 1)));
		try (ZipOutputStream zip = new ZipOutputStream(response.getOutputStream(), Zips.ENTRY_NAMES)) {
			if (files.length == 0 && folders.length == 0) {
				return; // an empty zip
			}
			try (Connection con = ds.getConnection()) {
				for (String name : files) {
					try (PreparedStatement ps = statement(con, GET_FILE, user, folderPath, name);
							ResultSet rs = ps.executeQuery()) {
						if (rs.next()) {
							Zips.addEntry(zip, name, rs, user, folderPath, name);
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
							Zips.addEntry(zip, rowPath.substring(folderPath.length() + 1) + "/" + fileName, rs, user, rowPath,
									fileName);
						}
					}
				}
			} catch (SQLException e) {
				// the zip ends with what was written so far
			}
		}
	}

	private static PreparedStatement statement(Connection con, String sql, Object... params) throws SQLException {
		PreparedStatement ps = con.prepareStatement(sql);
		for (int i = 0; i < params.length; i++) {
			ps.setObject(i + 1, params[i]);
		}
		return ps;
	}
}
