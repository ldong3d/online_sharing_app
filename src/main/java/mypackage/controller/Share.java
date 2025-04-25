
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

/**
 *
 * @author Carol Smith
 */
public class Share  extends HttpServlet{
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
    public void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");
    response.setCharacterEncoding("UTF-8");
    response.setContentType("text/html; charset=UTF-8");

   
    Connection con=null;
    Statement statement=null;
    ResultSet rs;
    String user=request.getRemoteUser();
    String[] shareFiles=request.getParameterValues("sharefile");
    String[] shareFolders=request.getParameterValues("sharefolder");
    String shareType=request.getParameter("sharetype");
    String folderPath=request.getParameter("folderpath");
    if(folderPath==null||folderPath.equals("")) folderPath="home";
    try{
          
          con = ds.getConnection();
          statement = con.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_UPDATABLE);
          if(shareFiles!=null&&shareFiles.length>0)
          for(int i=0;i<shareFiles.length;i++){
          statement.executeUpdate("update user_file set file_share=\""+shareType+"\" where user_name=\""+
                              user+"\" and folder_path=\""+folderPath+"\" and file_name=\""+shareFiles[i]+"\"");
          }
          if(shareFolders!=null&&shareFolders.length>0)
          for(int i=0;i<shareFolders.length;i++){
              
          statement.executeUpdate("update user_folder set folder_share=\""+shareType+"\" where user_name=\""+
                              user+"\" and folder_path=\""+folderPath+"\" and folder_name=\""
                              +shareFolders[i]+"\"");
          statement.executeUpdate("update user_folder set folder_share=\""+shareType+"\" where user_name=\""+
                              user+"\" and (folder_path=\""+folderPath+"/"+shareFolders[i]+"\" or folder_path like \""
                              + folderPath+"/"+shareFolders[i]+"/%\")");
          statement.executeUpdate("update user_file set file_share=\""+shareType+"\" where user_name=\""+
                              user+"\" and (folder_path=\""+folderPath+"/"+shareFolders[i]+"\" or folder_path like \""
                              + folderPath+"/"+shareFolders[i]+"/%\")");
          }
          response.getWriter().print("succeed");
          response.flushBuffer();
          statement.close();
          statement=null;
          con.close();
          con=null;
        }catch(Exception e){}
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
