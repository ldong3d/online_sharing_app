<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ page import="java.net.URLEncoder" session="true" isELIgnored="false" pageEncoding="utf-8"
contentType="text/html;charset=utf-8"%>
<%@ page import="org.apache.commons.io.FileUtils" %>
<%@ page import="java.io.File" %>
<% String BASE_DIR ="c:"+File.separator+"mywebdb"+File.separator+"upload";
request.setCharacterEncoding("UTF-8");
response.setCharacterEncoding("UTF-8");
response.setContentType("text/html; charset=utf-8");
String user=request.getRemoteUser();
String folderPath = request.getParameter("folderpath");
if(folderPath==null||folderPath.equals("")) folderPath="home";
String[] removeFolders = request.getParameterValues("removefolder");
String[] removeFiles = request.getParameterValues("removefile"); 
if (removeFolders!=null&&removeFolders.length>0)
for(int i=0; i<removeFolders.length;i++){
if(removeFolders[i]!=null&&removeFolders[i]!="") { %>
<c:catch>
 <% File tempDir=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+removeFolders[i]);
   if(tempDir.exists()) FileUtils.deleteDirectory(tempDir);
 %>
</c:catch>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
delete from user_folder where user_name="<%= user %>" and folder_path="<%= folderPath %>"
and folder_name="<%= removeFolders[i] %>"
</sql:update> 
</c:catch>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
delete from user_folder where user_name="<%= user %>" and (folder_path="<%= folderPath+"/"+removeFolders[i] %>" or folder_path like "<%= folderPath+"/"+removeFolders[i]+"/%" %>")
</sql:update>
</c:catch>
<%-- <c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
delete from user_folder where user_name="<%= user %>" and folder_path like "<%= folderPath+"/"+removeFolders[i]+"/%" %>"
</sql:update>
</c:catch> --%>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
delete from user_file where user_name="<%= user %>" and (folder_path="<%= folderPath+"/"+removeFolders[i] %>" or folder_path like "<%= folderPath+"/"+removeFolders[i]+"/%" %>")
</sql:update>
</c:catch>
<%-- <c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
delete from user_file where user_name="<%= user %>" and folder_path like "<%= folderPath+"/"+removeFolders[i]+"/%" %>"
</sql:update>
</c:catch> --%>
<% } }
if (removeFiles!=null&&removeFiles.length>0)
for(int i=0; i<removeFiles.length;i++){
if(removeFiles[i]!=null&&removeFiles[i]!="") { %>
<c:catch>
<% File tempFile=new File(BASE_DIR+File.separator+user+File.separator+folderPath.replaceAll("/", "\\\\")+File.separator+removeFiles[i]);
   if(tempFile.exists()&&tempFile.isFile()) FileUtils.forceDelete(tempFile);
 %>
</c:catch>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
delete from user_file where user_name="<%= user %>" and folder_path="<%= folderPath %>"
and file_name="<%= removeFiles[i] %>"
</sql:update>
</c:catch>
<% } }
 
 response.sendRedirect("/index.action?folderpath="+URLEncoder.encode(folderPath,"UTF-8")); %>