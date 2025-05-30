package mypackage.controller;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
@MultipartConfig
public class UploadController {

	private static final String BASE_DIR = "c:" + File.separator + "mywebdb" + File.separator + "upload";
	
	@Autowired
	@Qualifier("webDataSource")
	private DataSource ds;


	@RequestMapping(value = "/upload", method = RequestMethod.GET)
	public String getUploadPage(HttpServletRequest request, Model model)
			throws IOException, ServletException, Exception {
		String user = request.getRemoteUser();
		String folderPath = request.getParameter("folderpath");
		if (folderPath == null || folderPath.equals(""))
			folderPath = "home";

		String lang = "";
		if (request.getParameter("lang") != null && request.getParameter("lang").equals("ch")) {
			lang = "ch";
			request.getSession().setAttribute("lang", "ch");
		} else if (request.getParameter("lang") != null && request.getParameter("lang").equals("en")) {
			lang = "en";
			request.getSession().setAttribute("lang", "en");
		} else if (request.getParameter("lang") == null && request.getSession().getAttribute("lang") != null) {
			lang = (String) request.getSession().getAttribute("lang");
		} else {
			lang = "en";
		}
		String string3 = "";
		if (lang.equals("ch")) {
			string3 = "根目录";
		} else {
			string3 = "Root Folder";
		}

		Connection con = ds.getConnection();
		Statement statement = con.createStatement();
		ResultSet rs = statement
				.executeQuery("select folder_path,folder_name from user_folder where user_name=\"" + user +"\"");
		ArrayList<Map<String, String>> resultArrayList = new ArrayList<Map<String, String>>();
		while (rs != null && rs.next()) {
			Map<String, String> rowMap = new HashMap<String, String>();
			rowMap.put("folder_path", rs.getString("folder_path"));
			rowMap.put("folder_name", rs.getString("folder_name"));
			resultArrayList.add(rowMap);
		}

		String folderList = "<ul class=\"filetree\" id=\"home\"><li><span class=\"folder\"><a "
				+ ((folderPath.equals("home")) ? ("class=\"selected\"") : "") + " href=\"upload.do?folderpath=home\">"
				+ string3 + "</a></span>";
		folderList = createFolderList("", "home", resultArrayList, folderPath, folderList);
		model.addAttribute("folderList", folderList);
		model.addAttribute("lang", lang);

		return "upload";
	}
	
	
	public String createFolderList(String fp, String fn, ArrayList<Map<String, String>> rs, String folderPath,
			String folderList) {
		ArrayList<Map<String, String>> childFolders = new ArrayList<Map<String, String>>();
		childFolders = getChildFolders(fp, fn, rs);
		if (childFolders != null && childFolders.size() > 0)
			for (int i = 0; i < childFolders.size(); i++) {
				String folder_path = childFolders.get(i).get("folder_path");
				String folder_name = childFolders.get(i).get("folder_name");
				folderList = folderList + "<ul><li "
						+ ((folderPath.indexOf(folder_path + "/" + folder_name) == 0) ? "" : "class=\"closed\"")
						+ "><span class=\"folder\"><a"
						+ (((folder_path + "/" + folder_name).equals(folderPath)) ? " class=\"selected\"" : "")
						+ " href=\"upload.do?folderpath=" + folder_path + "/" + folder_name + "\">" + folder_name
						+ "</a></span>";
				folderList = createFolderList(folder_path, folder_name, rs, folderPath, folderList);
			}
		else {
			folderList = folderList + "</li>";
		}
		folderList = folderList + "</ul>";
		return folderList;

	}

	public ArrayList<Map<String, String>> getChildFolders(String fp, String fn, ArrayList<Map<String, String>> rs) {
		ArrayList<Map<String, String>> childFolders = new ArrayList<Map<String, String>>();
		if (rs != null && rs.size() > 0)
			for (int i = 0; i < rs.size(); i++) {
				if ((rs.get(i)).get("folder_path").equals((fp == "") ? fn : (fp + "/" + fn))) {
					childFolders.add(rs.get(i));
				}
			}
		return childFolders;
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
