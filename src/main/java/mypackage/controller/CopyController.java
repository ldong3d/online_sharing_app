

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
import java.util.ArrayList;


import org.apache.commons.io.FileUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.io.File;

/**
 *
 * @author Carol Smith
 */

@Controller
public class CopyController extends HttpServlet{
	private static InitialContext initialContext;
    private static Context envContext;
    private static DataSource ds;
    
    
@RequestMapping(value="/copy.do", method=RequestMethod.GET)
public void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

    request.setCharacterEncoding("UTF-8");
    response.setCharacterEncoding("UTF-8");
    response.setContentType("text/html; charset=UTF-8");

    Connection con=null;
    Statement statement=null;
    ResultSet rs;
    String lang;
    if(request.getSession().getAttribute("lang")!=null) {
    lang=(String)request.getSession().getAttribute("lang");
    }
    else {lang="en";}
    ArrayList<String> copyFolderPath;
    ArrayList<String> copyFolderName;
    ArrayList<String> copyFileName;
    String BASE_DIR ="c:"+File.separator+"mywebdb"+File.separator+"upload";

    String user=request.getRemoteUser();
    String[] copyFiles=request.getParameterValues("copyfile");
    String[] copyFolders=request.getParameterValues("copyfolder");
    String destFolder=request.getParameter("destfolder");
    String folderPath=request.getParameter("folderpath");
    Timestamp modifyDate = new Timestamp(new Date().getTime());
    if(folderPath==null||folderPath.equals("")) folderPath="home";
      try{
    	  
    	  initialContext = new InitialContext();
          envContext = (Context)initialContext.lookup("java:/comp/env");
          ds = (DataSource)envContext.lookup("jdbc/MyWEBDB");
          con = ds.getConnection();
          statement = con.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_UPDATABLE);        
          if(copyFiles!=null&&copyFiles.length>0)
              for(int i=0;i<copyFiles.length;i++){

                  rs=statement.executeQuery("select file_size,file_name from user_file where user_name=\""
                 +user+"\" and folder_path=\""+destFolder+"\"and file_name=\""
                 +copyFiles[i]+"\"");
                  if(rs!=null&&rs.next()){
                      rs=null;
                      if(lang.equals("ch")){
                    	  response.getWriter().print("文件: "+copyFiles[i]+" 已经存在于目标文件夹! </br>");
                      }
                      else {
                      response.getWriter().print("File: "+copyFiles[i]+" already exist in dest folder! </br>");
                      }
                  }
                  else{
                      statement.executeUpdate("insert into user_file (user_name,folder_path,file_name,file_size,modify_date,file,file_small,file_big) select user_name,\""+
                              destFolder+"\",file_name,file_size,\""+modifyDate+"\",file,file_small,file_big from user_file where user_name=\""+
                              user+"\" and folder_path=\""+folderPath+"\" and file_name=\""+copyFiles[i]+"\"");
                            
                      File tempFile=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+copyFiles[i]);
                      if(tempFile.exists()&&tempFile.isFile()) {
                          File destFile=new File(BASE_DIR+File.separator+user+File.separator+destFolder.replaceAll("/", "\\\\")+File.separator+copyFiles[i]);
                          FileUtils.copyFile(tempFile,destFile);
                                             }
                      if(lang.equals("ch")){
                    	  response.getWriter().print("文件: "+copyFiles[i]+" 复制成功! </br>");  
                      }
                      else {
                      response.getWriter().print("File: "+copyFiles[i]+" copyed! </br>");
                      }
                  }
              }
          if(copyFolders!=null&&copyFolders.length>0)
              for(int i=0;i<copyFolders.length;i++){
                  if(destFolder.indexOf(folderPath+"/"+copyFolders[i]+"/")==0||destFolder.equals(folderPath+"/"+copyFolders[i])){
                	  if(lang.equals("ch")){
                	   response.getWriter().print("文件夹: "+copyFolders[i]+" 不能被复制到它的子文件夹! </br>");  
                	  }
                	  else {
                   response.getWriter().print("Folder: "+copyFolders[i]+" can not be copyed to subfolder! </br>");
                	  }
                  }
                  else {
                  rs=statement.executeQuery("select folder_name from user_folder where user_name=\""
                 +user+"\" and folder_path=\""+destFolder+"\"and folder_name=\""
                 +copyFolders[i]+"\"");
                  if(rs!=null&&rs.next()){
                      rs=null;
                      if(lang.equals("ch")){
                    response.getWriter().print("文件夹: "+copyFolders[i]+" 已经存在于目标文件夹! </br>");  
                      }
                      else {
                      response.getWriter().print("Folder: "+copyFolders[i]+" already exist in dest folder! </br>");
                      }
                  } else {
                      statement.executeUpdate("insert into user_folder(user_name,folder_path,folder_name) values(\""+user+"\",\""+destFolder+"\",\""+copyFolders[i]+"\")");
                      rs=statement.executeQuery("select folder_path,folder_name from user_folder where user_name=\""
                 +user+"\" and (folder_path=\""+folderPath+"/"+copyFolders[i]+"\" or folder_path like \""+folderPath+"/"+copyFolders[i]+"/%\")");
                      copyFolderPath=new ArrayList<String>();
                      copyFolderName=new ArrayList<String>();
                      while(rs.next()){
                     copyFolderPath.add(rs.getString("folder_path").replaceFirst(folderPath, destFolder));
                     copyFolderName.add(rs.getString("folder_name"));
                      }
                      if(copyFolderPath.size()>0)
                      for(int j=0;j<copyFolderPath.size();j++)
                      {
                          statement.executeUpdate("insert into user_folder(user_name,folder_path,folder_name) values(\"" + user + "\",\""
                              +copyFolderPath.get(j)+"\",\""
                              +copyFolderName.get(j)+"\")");
                      }

                      rs=statement.executeQuery("select folder_path,file_name from user_file where user_name=\""+
                              user+"\" and  (folder_path=\""+folderPath+"/"+copyFolders[i]+"\" or folder_path like \""+folderPath+"/"+copyFolders[i]+"/%\")");
                      copyFolderPath=new ArrayList<String>();
                      copyFileName=new ArrayList<String>();
                       while(rs.next()){
                     copyFolderPath.add(rs.getString("folder_path"));
                     copyFileName.add(rs.getString("file_name"));
                      }
                      if(copyFolderPath.size()>0)
                        for(int j=0;j<copyFolderPath.size();j++)
                      {
                          statement.executeUpdate("insert into user_file (user_name,folder_path,file_name,file_size,modify_date,file,file_small,file_big)  select user_name,\""+
                              copyFolderPath.get(j).replaceFirst(folderPath, destFolder)+"\",file_name,file_size,\""+modifyDate+"\",file,file_small,file_big from user_file where user_name=\""+
                              user+"\" and  folder_path=\""+copyFolderPath.get(j)+"\" and file_name=\""+copyFileName.get(j)+"\"");
                      }
                                      
                       File tempDir=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+copyFolders[i]);
                      if(tempDir.exists()&&tempDir.isDirectory()) {
                          File destDir=new File(BASE_DIR+File.separator+user+File.separator+destFolder.replaceAll("/", "\\\\")+File.separator+copyFolders[i]);
                          FileUtils.copyDirectory(tempDir,destDir);
                                             }
                     if(lang.equals("ch")){
                    	 response.getWriter().print("文件夹: "+copyFolders[i]+" 复制成功! </br>");
                     }
                     else {
                      response.getWriter().print("Folder: "+copyFolders[i]+" copyed! </br>");
                     }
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
