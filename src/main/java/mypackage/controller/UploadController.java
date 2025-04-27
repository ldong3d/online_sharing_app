package mypackage.controller;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.sql.DataSource;

import org.apache.commons.fileupload.FileItem;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.fileupload.servlet.ServletFileUpload;
import org.apache.commons.io.FilenameUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
@MultipartConfig
public class UploadController {

	private static final String BASE_DIR = "c:" + File.separator + "mywebdb" + File.separator + "upload";
	private static InitialContext initialContext;
	private static Context envContext;
	private static DataSource ds;


	@RequestMapping(value = "/upload", method = RequestMethod.GET)
	public String getUploadPage(Model model) {
		return "upload";
	}

	@RequestMapping(value = "/upload", method = RequestMethod.POST, consumes = "application/octet-stream")
	public void doUploadPost(@RequestBody byte[] fileData, HttpServletRequest request, HttpServletResponse response)throws IOException, ServletException,Exception {
		request.setCharacterEncoding("UTF-8");
		response.setCharacterEncoding("UTF-8");
		Charset GB2312 = Charset.forName("GB2312");
		Charset UTF8 = Charset.forName("UTF-8");

		Connection con = null;
		PreparedStatement pstmt = null;
		response.setContentType("application/json; charset=UTF-8");
		String user = request.getRemoteUser();
		String folderPath = request.getParameter("folderpath");
		String fileName = request.getHeader("X-File-Name");
		Timestamp modifyDate = new Timestamp(new Date().getTime());
		if (folderPath == null || folderPath.equals(""))
			folderPath = "home";

		try {
			
			initialContext = new InitialContext();
			envContext = (Context) initialContext.lookup("java:/comp/env");
			ds = (DataSource) envContext.lookup("jdbc/MyWEBDB");

			if (fileData.length < 20000000l) {

				con = ds.getConnection();
				con.setAutoCommit(false);
				String query = "insert into user_file set user_name=\"" + user + "\", folder_path=\"" + folderPath
						+ "\", file_name=\"" + fileName + "\",file_size=\"" + fileData.length + "\",modify_date=\""
						+ modifyDate + "\",file=?";
				pstmt = con.prepareStatement(query);

				pstmt.setBytes(1, fileData);
				pstmt.execute();
				con.commit();
				pstmt.close();
				response.setStatus(HttpServletResponse.SC_OK);
				response.getWriter().println("{success:true}");
				
				response.flushBuffer();
				try {
					if (!con.isClosed())
						con.close();
				} catch (SQLException e) {
				}
			} else {

				File tempFileName = new File("");
				File tempdir = new File(
						BASE_DIR + File.separator + user + File.separator + folderPath.replaceAll("/", "\\\\"));
				if ((tempdir.exists() && tempdir.isFile()) || !tempdir.exists())
					if (!tempdir.mkdirs()) {
						throw new Exception("cant make dir");
					}
				tempFileName = new File(tempdir, fileName);
				if (tempFileName.exists()) {
					throw new Exception("file already exist!");
				}
				Path filePath = Paths.get(tempdir.getPath(), fileName);
				Files.write(filePath, fileData);
				try {
					con = ds.getConnection();
					con.setAutoCommit(false);
					String query = "insert into user_file set user_name=\"" + user + "\", folder_path=\"" + folderPath
							+ "\", file_name=\"" + fileName + "\",file_size=\"" + fileData.length + "\",modify_date=\""
							+ modifyDate + "\",file=?";
					pstmt = con.prepareStatement(query);
					pstmt.setString(1, BASE_DIR + File.separator + user + File.separator
							+ folderPath.replaceAll("/", "\\\\") + File.separator + fileName);
					pstmt.execute();
					con.commit();
					pstmt.close();
					try {
						if (!con.isClosed())
							con.close();
					} catch (SQLException e) {

					}
					response.setStatus(HttpServletResponse.SC_OK);
					response.getWriter().println("{success:true}");
					response.flushBuffer();
				} catch (SQLException sqle) {
					if (tempFileName.exists())
						tempFileName.delete();
					response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
					response.getWriter().println("{upload:failed}");
					response.flushBuffer();
				}

			}

		} catch (SQLException sqle) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			response.getWriter().println("{upload:failed}");
			response.flushBuffer();
		}
	}

}
