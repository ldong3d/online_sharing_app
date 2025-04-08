<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ page import="java.net.URLEncoder" session="true" isELIgnored="false" pageEncoding="utf-8"
contentType="text/html;charset=utf-8" %>

<% request.setCharacterEncoding("UTF-8"); 
response.setContentType("text/html; charset=utf-8");
String user=request.getRemoteUser();
String folderPath = request.getParameter("folderpath");
if(folderPath==null||folderPath.equals("")) folderPath="home";
String newName=request.getParameter("newname");
String oldName=request.getParameter("oldname");
String renameType=request.getParameter("renametype");
if(newName==null||newName==""||oldName==null||oldName==""||renameType==null||renameType=="")
{response.sendRedirect("/index.jsp?folderpath="+URLEncoder.encode(folderPath)); }
if(renameType.equals("folder")) { 
%>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
update user_folder set folder_name="<%= newName %>" where user_name="<%= user %>" and folder_path="<%= folderPath %>" and folder_name="<%= oldName %>"
</sql:update>
</c:catch>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
update user_folder set folder_path=insert(folder_path,1,character_length("<%= folderPath+"/"+oldName %>"),"<%= folderPath+"/"+newName %>") where user_name="<%= user %>" and folder_path like "<%= folderPath+"/"+oldName+"%" %>" 
</sql:update>
</c:catch> 
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
update user_file set folder_path=insert(folder_path,1,character_length("<%= folderPath+"/"+oldName %>"),"<%= folderPath+"/"+newName %>") where user_name="<%= user %>" and folder_path like "<%= folderPath+"/"+oldName+"%" %>" 
</sql:update>
</c:catch> 
<% 
} 
if(renameType.equals("file")) { %>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
update user_file set file_name="<%= newName %>" where user_name="<%= user %>" and folder_path="<%= folderPath %>" and file_name="<%= oldName %>"
</sql:update>
</c:catch>
<% }
response.sendRedirect("/index.jsp?folderpath="+URLEncoder.encode(folderPath)); %>

