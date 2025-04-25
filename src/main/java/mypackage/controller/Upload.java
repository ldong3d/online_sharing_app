
package mypackage.controller;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.nio.charset.Charset;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;

import javax.naming.InitialContext;
import javax.naming.Context;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Timestamp;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import java.io.IOException;
import java.io.FileOutputStream;
import java.io.BufferedInputStream;

import java.net.URLDecoder;

import java.util.List;
import java.util.Iterator;
import java.util.Date;
import java.io.File;

import org.apache.commons.fileupload.*;
import org.apache.commons.fileupload.servlet.ServletFileUpload;
import org.apache.commons.fileupload.disk.DiskFileItemFactory;
import org.apache.commons.io.FilenameUtils;
/**
 *
 * @author Owner
 */
public class Upload extends HttpServlet {
    private static final int DEFAULT_BUFFER_SIZE = 10240;
    private static final String BASE_DIR ="c:"+File.separator+"mywebdb"+File.separator+"upload";
    private static InitialContext initialContext;
    private static Context envContext;
    private static DataSource ds;
    
    public void init(){
    	try{
        	initialContext = new InitialContext();
            envContext = (Context)initialContext.lookup("java:/comp/env");
            ds = (DataSource)envContext.lookup("jdbc/MyWEBDB");}
    	catch(Exception e){}
    	
    }
    
    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) 
                throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        Charset GB2312=Charset.forName("GB2312");
        Charset UTF8=Charset.forName("UTF-8");
        
        Connection con=null;
        PreparedStatement pstmt=null;
        response.setContentType("text/html; charset=UTF-8");
        String user=request.getRemoteUser();
        String folderPath = request.getParameter("folderpath");
        Timestamp modifyDate = new Timestamp(new Date().getTime());
        if(folderPath==null||folderPath.equals("")) folderPath="home";
        byte[] buffer = new byte[DEFAULT_BUFFER_SIZE];
         try
			{
   	   //     if (ServletFileUpload.isMultipartContent(request))
   	    //     {
   	          ServletFileUpload servletFileUpload = new ServletFileUpload(new DiskFileItemFactory());
   	          List fileItemsList = servletFileUpload.parseRequest(request);
   	          FileItem fileItem = null;
   	              Iterator it = fileItemsList.iterator();
                  while (it.hasNext())
                  {
                  FileItem fileItemTemp = (FileItem)it.next();
                    if(!fileItemTemp.isFormField())
                      {
                      String fileName=fileItemTemp.getName();
		      long fileSize=fileItemTemp.getSize();
                        if(fileName!=null&&(!fileName.equals("")))
                         {
                         fileName = FilenameUtils.getName(fileName);
                           if(fileSize<20000000l) {
                         
                        con = ds.getConnection();
                         con.setAutoCommit(false);
                         String query ="insert into user_file set user_name=\""+user+"\", folder_path=\""
                             +folderPath+"\", file_name=\""+fileName+"\",file_size=\""+fileSize+"\",modify_date=\""
                             +modifyDate+"\",file=?";
                   pstmt = con.prepareStatement(query);
                  byte[] bais = fileItemTemp.get();
                   pstmt.setBytes(1,bais);
                  pstmt.execute();
                  con.commit();
                  pstmt.close();
                  response.getWriter().write("{upload:success}");
                  response.flushBuffer();
                  try{if(!con.isClosed())
                 con.close();}
                 catch(SQLException e){}  }
                           else{
                             
                 
                            File tempFileName=new File("");
   	                    File tempdir=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\"));
   	          if((tempdir.exists()&&tempdir.isFile())||!tempdir.exists())
   	              if(!tempdir.mkdirs())
                      { throw new Exception("cant make dir");}
                            tempFileName=new File(tempdir,fileName);
                            if(tempFileName.exists()){throw new Exception("file already exist!");}
                            fileItemTemp.write(tempFileName);
                          try{   
                        con = ds.getConnection();
                         con.setAutoCommit(false);
                         String query ="insert into user_file set user_name=\""+user+"\", folder_path=\""
                             +folderPath+"\", file_name=\""+fileName+"\",file_size=\""+fileSize+"\",modify_date=\""
                             +modifyDate+"\",file=?";
                   pstmt = con.prepareStatement(query);
                   pstmt.setString(1, BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+fileName);
                  pstmt.execute();
                           con.commit();
                           pstmt.close();
                         try{if(!con.isClosed())
                         con.close();}
                          catch(SQLException e){}
                           response.getWriter().write("{upload:success}");
                            response.flushBuffer();  }
                 catch(SQLException sqle){
                     if(tempFileName.exists())
                         tempFileName.delete();
                            response.getWriter().write("{upload:failed}");
                            response.flushBuffer();
                 }                  
                          
                           }
                        }
                        }
                      }
              //       }     
             /*   else {
                    
                    String fileName =  URLDecoder.decode(request.getHeader("X-File-Name"), "UTF-8");
                    int fileSize = request.getContentLength();
                    if(fileSize<20000000) {
                        con = ds.getConnection();
                        con.setAutoCommit(false);
                         String query ="insert into user_file set user_name=\""+user+"\", folder_path=\""
                             +folderPath+"\", file_name=\""+fileName+"\",file_size=\""+fileSize+"\",modify_date=\""
                             +modifyDate+"\",file=?";
                    pstmt = con.prepareStatement(query);
                    pstmt.setBinaryStream(1,request.getInputStream(),fileSize);
                   pstmt.execute();
                   con.commit();
                   pstmt.close();
      
               //    BufferedInputStream bis = new BufferedInputStream(request.getInputStream(),DEFAULT_BUFFER_SIZE);
               //    ByteArrayOutputStream baos = new ByteArrayOutputStream();
               //     for (int length = 0; (length = bis.read(buffer)) > 0;) {
               //        baos.write(buffer, 0, length);
                //       }
                //    byte[] ba=baos.toByteArray();
                //     baos.flush();
               //   bis.close();
                  response.setStatus(response.SC_OK);
                  response.getWriter().write("{success: true}");
                  response.flushBuffer();
                  try{if(!con.isClosed())
                 con.close();}
                 catch(SQLException e){
                 }
                    }else {
                            File tempFileName=new File("");
   	                    File tempdir=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\"));
   	                 if((tempdir.exists()&&tempdir.isFile())||!tempdir.exists())
   	              if(!tempdir.mkdirs())
                      { throw new Exception("cant make dir");}
                            tempFileName=new File(tempdir,fileName);
                            if(tempFileName.exists()){throw new Exception("file already exist!");}
                            FileOutputStream fos = new FileOutputStream(tempFileName);
                            BufferedInputStream bis = new BufferedInputStream(request.getInputStream(),DEFAULT_BUFFER_SIZE);
                            for (int length = 0; (length = bis.read(buffer)) > 0;) {
                            fos.write(buffer, 0, length);
                              }
                            fos.flush();
                             try{  
                        con = ds.getConnection();
                         con.setAutoCommit(false);
                         String query ="insert into user_file set user_name=\""+user+"\", folder_path=\""
                             +folderPath+"\", file_name=\""+fileName+"\",file_size=\""+fileSize+"\",modify_date=\""
                             +modifyDate+"\",file=?";
                   pstmt = con.prepareStatement(query);
                   pstmt.setString(1, BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+fileName);
                  pstmt.execute();
                           con.commit();
                           pstmt.close();
                         try{if(!con.isClosed())
                         con.close();}
                          catch(SQLException e){}
                           response.getWriter().write("{success:true}");
                            response.flushBuffer();  }
                              catch(Exception e){
                        if(tempFileName.exists())
                         tempFileName.delete();
                            response.getWriter().write("{success:false}");
                            response.flushBuffer();
                 }                              
                    }
               }  */
              } catch(Exception e){
                  response.getWriter().write("{upload: failed}");
                   response.flushBuffer();}
              finally{
              	if(pstmt!=null){
              		try{pstmt.close();}
              		catch(Exception e){}
              		pstmt=null;}
              	if(con!=null){
              		try{con.close();}
              		catch(Exception e){}
              		con=null;}
              	
              }
    }

}
