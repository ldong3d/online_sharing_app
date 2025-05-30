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
response.setCharacterEncoding("UTF-8");
String user=request.getRemoteUser();
String folderPath = request.getParameter("folderpath");
if(folderPath==null||folderPath.equals("")) folderPath="home";
String lang="";
if(request.getParameter("lang")!=null&&request.getParameter("lang").equals("ch")){
    lang="ch";
    request.getSession().setAttribute("lang","ch");
}
else if(request.getParameter("lang")!=null&&request.getParameter("lang").equals("en")){
    lang="en";
    request.getSession().setAttribute("lang","en");
}
else if(request.getParameter("lang")==null&&request.getSession().getAttribute("lang")!=null){
    lang=(String)request.getSession().getAttribute("lang");
} else {
    lang="en";
}
String string1="";
String string2="";
String string3="";
String string4="";
String string5="";
if(lang.equals("ch")){
string1=" 上传文件";
string2="上传目标文件夹";
string3="根目录";
string4="请用下面的浏览器选择和更改目标文件夹";
string5="上传文件请点击这里";
}
else{
string1=" Upload Files";
string2="Upload Files to";
string3="Root Folder";
string4="Please Select Destination Folder!";
string5="Click Here To Upload Files";
}
%>


<html>
   <head>
   <script type="text/javascript" src="/oldwebapp/js/jquery-1.4.4.min.js"></script>
   <script type="text/javascript" src="/oldwebapp/js/jquery.treeview.js"></script>
   <script type="text/javascript" src="/oldwebapp/js/fileuploader.js"></script>
    <meta http-equiv="Content-Type" content="text/html; charset=utf-8" />


   <script type="text/javascript">

   $(document).ready(function(){
    $("#home").treeview();
  });
    
	var lang_click_en=function(){
            window.location="<c:url value='/upload.do'><c:param name='folderpath' value='<%= folderPath %>'/><c:param name='lang' value='en'/></c:url>";
        }

        var lang_click_ch=function() {
            window.location="<c:url value='/upload.do'><c:param name='folderpath' value='<%= folderPath %>'/><c:param name='lang' value='ch'/></c:url>";
        }
  </script>
  <link rel="stylesheet" href="/oldwebapp/css/jquery.treeview.css" type="text/css" />
   <link rel="stylesheet" href="/oldwebapp/css/fileuploader.css" type="text/css" />
<link rel="stylesheet" href="/oldwebapp/css/icons.css" type="text/css" />
<link rel="stylesheet" href="/oldwebapp/css/upload.css"  type="text/css"/>

 
   	    <title> Upload Files </title>
   </head>
   <body>
       <div id="head">
	  
		<table><tr><td id="headleft"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_get_blue" /><strong><%= string1 %></strong></td><td id="lang"><a onClick="lang_click_en()" href="#"><strong>English</strong></a><strong>&nbsp;&nbsp;/&nbsp;&nbsp;</strong>
		  <a onClick="lang_click_ch()" href="#"><strong>中文</strong></a></td></tr>
	    
	   
       <tr><td id="headmiddle" colspan="2"><strong><%= string2 %>:</strong> <%= folderPath.replaceFirst("home",string3).replaceAll("/"," / ") %></td></tr>
             <tr><td colspan="2"><strong><%= string4 %></strong></td></tr></table>
			 </div>
		 <div id="folderlist">
		 <%= request.getAttribute("folderList") %>
		 </div> 
   	    
             <div id="uploadfiles">
                  <script  type="text/javascript">
                     function createUploader(){
                 var uploader = new qq.FileUploader({
                element: document.getElementById('uploadfiles'),
                action: "<c:url value='/upload'><c:param name='folderpath' value='<%= folderPath%>'/></c:url>",
                debug: true
                });
              }
               // in your app create uploader as soon as the DOM is ready
        // don't wait for the window to load
          window.onload = createUploader;
         </script>
                 <noscript>
             <form method="post" enctype="multipart/form-data" action="<c:url value='/upload.do'><c:param name='folderpath' value='<%= folderPath%>'/></c:url>">
   	     	<dl>
   	     		<dd><input type="file" name="file1" /></dd>
   	     		<dd><input type="file" name="file2" /></dd>
   	     		<dd><input type="file" name="file3" /> </dd>
   	     		<dd><input type="file" name="file4" /></dd>
   	     		<dd><input type="submit" value="Upload File" /></dd>
   	     	</dl>
   	    </form>
                 </noscript>
             </div>
</body>
</html>