package mypackage.controller;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.sql.DataSource;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * The logged-in user's pictures for the thumbnail and picture pages:
 * /getpicture.do?folderpath=..&pic=..&size=small|big[&rotate=true].
 * Resized copies are kept in file_small / file_big; rotate=true turns the kept copy
 * 90 degrees clockwise and saves it.
 */
@Controller
public class PictureController {

	static final String GET_PICTURE = "select file_%s,file from user_file where user_name=? and folder_path=? and file_name=?";
	static final String SAVE_RESIZED = "update user_file set file_%s=? where user_name=? and folder_path=? and file_name=?";

	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;

	@RequestMapping(value = "/getpicture.do", method = RequestMethod.GET)
	public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		String user = request.getRemoteUser();
		String folderPath = request.getParameter("folderpath");
		if (folderPath == null || folderPath.isEmpty()) {
			folderPath = UploadController.ROOT;
		}
		String pic = request.getParameter("pic");
		String size = "big".equals(request.getParameter("size")) ? "big" : "small";
		boolean rotate = "true".equals(request.getParameter("rotate"));
		if (!UploadController.isSafeName(pic) || !UploadController.isSafeFolder(folderPath)) {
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
			boolean changed = false;
			if (image == null) {
				image = Pictures.resize(bytes(rs.getBlob("file")), "big".equals(size) ? Pictures.BIG_WIDTH : Pictures.SMALL_WIDTH);
				changed = true;
			}
			if (image != null && rotate) {
				image = Pictures.rotateClockwise(image);
				changed = true;
			}
			if (image == null) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND); // not a picture
				return;
			}
			if (changed) {
				try (PreparedStatement save = statement(con, String.format(SAVE_RESIZED, size), image, user, folderPath, pic)) {
					save.executeUpdate();
				} catch (SQLException e) {
					// still show it; it is just resized again next time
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
}
