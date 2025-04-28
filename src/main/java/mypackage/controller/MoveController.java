package mypackage.controller;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;

import javax.naming.InitialContext;
import javax.naming.Context;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Timestamp;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;


import java.net.URLDecoder;

import java.util.Date;

import org.apache.commons.io.FileUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.io.File;

/**
 *
 * @author Owner
 */

@Controller
public class MoveController extends HttpServlet{
	private static InitialContext initialContext;
    private static Context envContext;
    private static DataSource ds;
    
    
@RequestMapping(value="/move.do", method=RequestMethod.GET)
public void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

    request.setCharacterEncoding("UTF-8");
    response.setCharacterEncoding("UTF-8");
    response.setContentType("text/html; charset=UTF-8");
    
    Connection con=null;
    Statement statement=null;
    ResultSet rs;
    String BASE_DIR ="c:"+File.separator+"mywebdb"+File.separator+"upload";
    
    String user=request.getRemoteUser();
    String[] moveFiles=request.getParameterValues("movefile");
    String[] moveFolders=request.getParameterValues("movefolder");
    String destFolder=request.getParameter("destfolder");
    String folderPath=request.getParameter("folderpath");
    Timestamp modifyDate = new Timestamp(new Date().getTime());
    if(folderPath==null||folderPath.equals("")) folderPath="home";
      try{
    	  initialContext = new InitialContext();
          envContext = (Context)initialContext.lookup("java:/comp/env");
          ds = (DataSource)envContext.lookup("jdbc/MyWEBDB");
          con = ds.getConnection();
          statement = con.createStatement();
          if(moveFiles!=null&&moveFiles.length>0)
              for(int i=0;i<moveFiles.length;i++){

                  rs=statement.executeQuery("select file_size,file_name from user_file where user_name=\""
                 +user+"\" and folder_path=\""+destFolder+"\"and file_name=\""
                 +moveFiles[i]+"\"");
                  if(rs!=null&&rs.next()){
                      rs=null;
                      response.getWriter().print("File: "+moveFiles[i]+" already exist in dest folder! </br>");
                  }
                  else{
                      statement.executeUpdate("update user_file set folder_path=\""+destFolder+"\", modify_date=\""+modifyDate+"\" where user_name=\""+
                              user+"\" and folder_path=\""+folderPath+"\" and file_name=\""+moveFiles[i]+"\"");
                      File tempFile=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+moveFiles[i]);
                      if(tempFile.exists()&&tempFile.isFile()) {
                          File destFile=new File(BASE_DIR+File.separator+user+File.separator+destFolder.replaceAll("/", "\\\\")+File.separator+moveFiles[i]);
                          FileUtils.moveFile(tempFile,destFile);
                                             }
                      response.getWriter().print("File: "+moveFiles[i]+" moved! </br>");
                  }
              }
          if(moveFolders!=null&&moveFolders.length>0)
              for(int i=0;i<moveFolders.length;i++){
                  if(destFolder.indexOf(folderPath+"/"+moveFolders[i]+"/")==0||destFolder.equals(folderPath+"/"+moveFolders[i])){
                   response.getWriter().print("Folder: "+moveFolders[i]+" can not be moved to subfolder! </br>");
                  }
                  else {
                  rs=statement.executeQuery("select folder_name from user_folder where user_name=\""
                 +user+"\" and folder_path=\""+destFolder+"\"and folder_name=\""
                 +moveFolders[i]+"\"");
                  if(rs!=null&&rs.next()){
                      rs=null;
                      response.getWriter().print("Folder: "+moveFolders[i]+" already exist in dest folder! </br>");
                  } else {
                      statement.executeUpdate("update user_folder set folder_path=\""+destFolder+"\" where user_name=\""+
                              user+"\" and folder_path=\""+folderPath+"\" and folder_name=\""+moveFolders[i]+"\"");
                      statement.executeUpdate("update user_folder set folder_path=insert(folder_path,1,character_length(\""+folderPath+"\"),\""+destFolder+"\") where user_name=\""+
                              user+"\" and  (folder_path=\""+folderPath+"/"+moveFolders[i]+"\" or folder_path like \""+folderPath+"/"+moveFolders[i]+"/%\")");
                      statement.executeUpdate("update user_file set folder_path=insert(folder_path,1,character_length(\""+folderPath+"\"),\""+destFolder+"\"),modify_date=\""+modifyDate+"\" where user_name=\""+
                              user+"\" and  (folder_path=\""+folderPath+"/"+moveFolders[i]+"\" or folder_path like \""+folderPath+"/"+moveFolders[i]+"/%\")");

                       File tempDir=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+moveFolders[i]);
                      if(tempDir.exists()&&tempDir.isDirectory()) {
                          File destDir=new File(BASE_DIR+File.separator+user+File.separator+destFolder.replaceAll("/", "\\\\")+File.separator+moveFolders[i]);
                          FileUtils.moveDirectory(tempDir,destDir);
                                             }
                     
                      response.getWriter().print("Folder: "+moveFolders[i]+" moved! </br>");
                  } }

              }
          response.flushBuffer();
          statement.close();
          statement=null;
          con.close();
          con=null;
          }
      catch(Exception e){}
      finally{
        	if(statement!=null){
        		try{statement.close();}
        		catch(Exception e){}
        		statement=null;}
        	if(con!=null){
        		try{con.close();}
        		catch(Exception e){}
        		con=null;}
        	
        }
  }

}
