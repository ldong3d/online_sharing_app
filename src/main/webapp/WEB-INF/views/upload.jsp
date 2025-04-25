<%@ page import="java.io.*" pageEncoding="utf-8" contentType="text/html;charset=utf-8" %>
<%@ page import="java.sql.Timestamp" %>
<%@ page import="java.util.*" %>
<%@ page import="org.apache.commons.fileupload.*" %>
<%@ page import="org.apache.commons.fileupload.disk.*" %>
<%@ page import="org.apache.commons.fileupload.servlet.*" %>
<%@ page import="org.apache.commons.io.*" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ page import="java.net.URLEncoder" session="true" isELIgnored="false" %>
<% request.setCharacterEncoding("UTF-8"); 
response.setContentType("text/html; charset=utf-8");
String user=request.getRemoteUser();
String folderPath = request.getParameter("folderpath");
if(folderPath==null||folderPath.equals("")) folderPath="home"; %>

<html>
   <head>
   	    <meta http-equiv="Content-Type" content="text/html" />
   	    <title> Upload Files </title>
   </head>
   <body>
   	     <h3> Upload Files to:<br />( <%= folderPath %> )</h3> 
   	     <%
   	       if(request.getMethod().equals("POST"))
   	       {
   	        File tempFileName=new File("");
   	        File tempdir=new File("c:"+File.separator+"webtemp");
   	          if(!tempdir.exists()) 
   	              if(!tempdir.mkdir())
   	                out.println("<br />cant make directory!");
   	        try
			{
   	         if (ServletFileUpload.isMultipartContent(request))
   	         {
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
                         fileName = FilenameUtils.getName(fileName); %>
						<sql:query var="rs" dataSource="jdbc/MyWEBDB">
						select file_name from user_file where user_name="<%= user %>" and folder_path="<%= folderPath %>" and file_name="<%= fileName %>"
						</sql:query> 
						<c:if test="${not empty rs.rows[0].file_name}">
                         <% 
						  out.println("<br />file:( "+fileName+" ) already exists");
						 // throw new Exception();
						  // tempFileName.delete();
						  %> 
						  </c:if>
						  <c:if test="${empty rs.rows[0].file_name}">
                         <% if(fileSize>0){
						  tempFileName=new File(tempdir,fileName);
                          fileItemTemp.write(tempFileName); 
						  try { %>
    <sql:update dataSource="jdbc/MyWEBDB">
     insert into user_file set user_name="<%= user %>", folder_path="<%= folderPath %>", file_name="<%= fileName %>",file_size="<%= fileSize %>",modify_date="<%= new Timestamp(new Date().getTime())%>",file=load_file("<%= tempFileName.toString().replaceAll("\\\\","\\\\"+"\\\\")%>")
	 </sql:update>
						 <% out.println("<br />file:( "+fileName+" ) received successfully!");
						  } 
						  catch(Exception e)
						  {out.println("<br />file:( "+ fileName +" ) failed to upload!" + e.getMessage());}
						  
						  } %>
						  </c:if>
                         <% }
						 // else {
						 // out.println("<br />upload file is empty");
						 // throw new Exception();
						 // }
                       }
                      
                  }
   	          }   	         
   	        // out.println("<br />file was successfully received from your computer.");
   	        }
   	        catch(Exception e)
   	        {
   	         out.println("<br />File failed to upload from your computer."+e);
   	        }
           //  if((tempdir.exists()&&tempdir.list()!=null)&&tempdir.list().length>=1)   
   	       //  FileUtils.cleanDirectory(tempdir);
   	       }
   	      %>
   	     
   	     <form method="post" enctype="multipart/form-data">
   	     	<dl>
   	     		<dd><input type="file" name="file1" /></dd>
   	     		<dd><input type="file" name="file2" /></dd>
   	     		<dd><input type="file" name="file3" /> </dd>
   	     		<dd><input type="file" name="file4" /></dd>
   	     		<dd><input type="submit" value="Upload File" /></dd>
   	     	</dl>
   	    </form>
   	</body>
 </html>