package mypackage.controller;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.FileInputStream;
import java.io.File;

import java.nio.charset.Charset;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;

import java.net.URLEncoder;

import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import javax.naming.InitialContext;
import javax.naming.Context;

import javax.sql.DataSource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.sql.Connection;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.Blob;
import java.sql.SQLException;


/**
 *
 * @author Carol Smith
 */

@Controller
public class DownloadController {
    
    private static final int DEFAULT_BUFFER_SIZE = 10240;
    private static final String BASE_DIR ="c:"+File.separator+"mywebdb"+File.separator+"upload";

    @RequestMapping(value="/download.do", method=RequestMethod.GET)
    public void doGet(HttpServletRequest request,HttpServletResponse response)
            throws ServletException, IOException {
     request.setCharacterEncoding("UTF-8");
     response.setCharacterEncoding("UTF-8");
     Charset GB2312=Charset.forName("GB2312");
     Charset UTF8=Charset.forName("UTF-8");
     InitialContext initialContext;
     Context envContext;
     DataSource ds;
     Connection con;
     Statement statement;
     ResultSet rs;
     response.setContentType("application/zip");
    // response.setContentType("application/octet-stream");
    // response.setHeader("Content-Disposition", "attachment; filename=\"allfiles.zip\"");
     String[] files;
     files=request.getParameterValues("file");
     String[] folders;
     folders=request.getParameterValues("folder");
   //  byte[] fileBytes = files[0].getBytes("UTF-8");
  //   byte[] fileBytes1 = files[0].getBytes("GB2312");
  //   String zipfilename = new String(fileBytes,"UTF-8");
  //   String zipfilename1 = new String(fileBytes,"GB2312");
 //    String zipfilename2 = new String(fileBytes1,"UTF-8");
 //    String zipfilename3 = new String(fileBytes1,"GB2312");
     String folderPath = request.getParameter("folderpath");
     if(folderPath==null||folderPath.equals("")) folderPath="home";
     String zipFileName=(folderPath.lastIndexOf("/")==-1)?"home":folderPath.substring(folderPath.lastIndexOf("/")+1, folderPath.length());
     String useragent=request.getHeader("user-agent");
     if(useragent!=null&&useragent.indexOf("Mozilla/5.0")==0)
     {
         response.setHeader("Content-Disposition", "attachment; filename=\"" + new String(zipFileName.getBytes(UTF8), "ISO-8859-1") + ".zip\"");
        } else {
      response.setHeader("Content-Disposition", "attachment; filename=\""+URLEncoder.encode(zipFileName, "UTF-8")+".zip\"");}
     
     String user=request.getRemoteUser();

     //response.setHeader("Content-Disposition", "attachment; filename=\""+
     //        user+folderPath+files[0]+".zip\"");
     ZipOutputStream output = null;
     byte[] buffer = new byte[DEFAULT_BUFFER_SIZE];
     try {
        // Charset iso8859=Charset.forName("ISO-8859-1");
     output = new ZipOutputStream(new BufferedOutputStream(response.getOutputStream(),
                 DEFAULT_BUFFER_SIZE),GB2312);
    //     output = new ZipOutputStream(response.getOutputStream());
     if((files!=null&&files.length>0)||(folders!=null&&folders.length>0)){
         initialContext = new InitialContext();
         envContext = (Context)initialContext.lookup("java:/comp/env");
         ds = (DataSource)envContext.lookup("jdbc/MyWEBDB");
         con = ds.getConnection();
         statement = con.createStatement(ResultSet.TYPE_FORWARD_ONLY,
                 ResultSet.CONCUR_READ_ONLY);
         statement.setFetchSize(Integer.MIN_VALUE);
         InputStream input = null;
     for(int i=0;i<((files!=null)?files.length:0);i++)
     {  rs=statement.executeQuery("select file_size,file from user_file where user_name=\""
                 +user+"\" and folder_path=\""+folderPath+"\"and file_name=\""
                 +files[i]+"\"");
          
         if(rs.next()){
             try{
             //    Blob blob = rs.getBlob("file");
                 if(rs.getLong("file_size")<20000000l) {
             InputStream blobInputStream=rs.getBlob("file").getBinaryStream();
             input = new BufferedInputStream(blobInputStream, DEFAULT_BUFFER_SIZE);
             output.putNextEntry(new ZipEntry(files[i]));
            // long pos=1;
           //  while((buffer=blob.getBytes(pos, DEFAULT_BUFFER_SIZE))!=null){
             for (int length = 0; (length = input.read(buffer)) > 0;) {
                 output.write(buffer, 0, length);
              //   output.write(buffer);
             //    pos=pos+buffer.length;
             //    if(pos%10000000==0){System.gc();}
             }
             output.closeEntry();
             System.gc();
                 }
                 else{
                     File tempFileName=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+files[i]);
                     InputStream fileInputStream=new FileInputStream(tempFileName);
                     input = new BufferedInputStream(fileInputStream, DEFAULT_BUFFER_SIZE);
                      output.putNextEntry(new ZipEntry(files[i]));
                       for (int length = 0; (length = input.read(buffer)) > 0;) {
                 output.write(buffer, 0, length);
               }
             output.closeEntry();
             System.gc();
                 }
             } catch (Exception e) {
             }
             }
           rs.close();
           System.gc();
           }
         for(int i=0;i<((folders!=null)?folders.length:0);i++)
         {
          rs=statement.executeQuery("select folder_path,file_name,file_size,file from user_file where user_name=\""
                 +user+"\" and (folder_path=\""+folderPath+"/"+folders[i]+"\" or folder_path like \""+folderPath+"/"+folders[i]+"/%\") order by folder_path,file_name");
          while(rs.next())
               {
              try{
                   if(rs.getLong("file_size")<20000000l) {
              InputStream blobInputStream=rs.getBlob("file").getBinaryStream();
             input = new BufferedInputStream(blobInputStream, DEFAULT_BUFFER_SIZE);
             String rsFolderPath=rs.getString("folder_path");
             output.putNextEntry(new ZipEntry(rsFolderPath.substring(folderPath.length()+1, rsFolderPath.length())+"/"+rs.getString("file_name")));
              for (int length = 0; (length = input.read(buffer)) > 0;) {
                 output.write(buffer, 0, length);
                   }
                output.closeEntry();
                System.gc();
                       } else {
                        String rsFolderPath=rs.getString("folder_path");
                       File tempFileName=new File(BASE_DIR+File.separator+user+File.separator+rsFolderPath.replaceAll("/", "\\\\")+File.separator+rs.getString("file_name"));
                     InputStream fileInputStream=new FileInputStream(tempFileName);
                     input = new BufferedInputStream(fileInputStream, DEFAULT_BUFFER_SIZE);
                      output.putNextEntry(new ZipEntry(rsFolderPath.substring(folderPath.length()+1, rsFolderPath.length())+"/"+rs.getString("file_name")));
              for (int length = 0; (length = input.read(buffer)) > 0;) {
                 output.write(buffer, 0, length);
                   }
                output.closeEntry();
                System.gc();
                       
                       }
                   
                   } catch (Exception e) {
                   }
                }
               rs.close();
               System.gc();
               }
          statement.close();
          try{if(!con.isClosed())
             con.close();}
           catch(SQLException e){}
           if (output!= null)
             try { output.close();}
             catch (IOException e) { }
          System.gc();
       }
     }
     catch(Exception e) {}
     finally {
         
            if (output!= null)
             try { output.close();}
             catch (IOException e) { }
            System.gc();
     }
    }
}
