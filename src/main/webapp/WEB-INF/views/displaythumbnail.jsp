<%@ page import="java.io.*" %>
<% String dir=request.getParameter("dir"); 
String[] path=dir.split("/");
String album="";
if(path[2].equals("old")) {
album="OLD MEMORY";}
else if(path[2].equals("family")) {
album="FAMILY ALBUM";}
else if(path[2].equals("alice")){
album="ALICE'S PIC";}
else if(path[2].equals("bob")){
album="BOB'S PIC";}
else if(path[2].equals("carol")){
album="CAROL'S PIC";}
<%--String homeDirString="C:\\Program Files\\Apache Software Foundation\\Tomcat 5.5\\webapps\\ROOT";--%>
String homeDirString="C:\\backup\\apache-tomcat-6.0.37\\wtpwebapps\\oldwebapp";
String iconDirString="";
iconDirString=homeDirString+"\\"+path[1]+"\\"+path[2]+"\\icon";
File iconDir=new File(iconDirString);
File[] iconFiles=iconDir.listFiles(new FilenameFilter(){public boolean accept(File dir,String name) {return name.endsWith(".jpg")||name.endsWith(".JPG");}});
if(iconFiles==null){
iconFiles=new File[1];
iconFiles[0]=new File("");}
String[] iconURL = new String[iconFiles.length];
for(int i=0; i<iconFiles.length;i++)
iconURL[i]=iconFiles[i].toString().replaceAll("\\Q"+iconDirString+"\\\\E","");
%>
<html>
<head>
<title>PHOTO GALLERY/<%= album %></title>
<!--[if IE]>
<style type="text/css" media="screen">
body {
behavior: url(/css/csshover3.htc);
font-size: 100%;
}
</style>
<![endif]-->
<style type="text/css">
<!--
.page{
	height: auto;
	width: 800px;
}
.head{
	width: 800px;
	border-bottom-width: thin;
	border-bottom-style: solid;
	border-bottom-color: #999999;
	text-align: left;
	font-size: 14px;
	padding-top: 25px;
	text-decoration: none;
	padding-left: 10px;
	padding-bottom:2px;
	margin:0px;
}
.head a{
     margin:0px;
	text-decoration: none;
	font-weight: bold;
	font-size: 14px;
	color: #000000;
	white-space: nowrap;
	font-family: "Times New Roman", Times, serif;
}
.head a:hover{
color:#FF3300;
}
.thumbnail table{
	width: 800px;
	height: auto;
	margin: 0px;
	padding: 0px;
}
.thumbnail table td{
	height: 200px;
	width: 200px;
}
.thumbnail img{
	border: thin solid #333333;
	margin: 20px;
}
.thumbnail a{
	text-decoration: none;
	color: #000000;
}
.thumbnail a:hover label{
color:#FF3300;
}
.thumbnail label{
	text-align:center;
	font-family: Arial, Helvetica, sans-serif;
	font-size: 12px;
	font-weight: bold;
	display: block;
}
-->
</style>
</head>
<body>
<div class="page">
<div class="head">
<a href="/">HOME</a><strong>&nbsp;/&nbsp;</strong>
<a href="/photo/index.html">PHOTO GALLERY</a><strong>&nbsp;/&nbsp;</strong>
<a href="?dir=<%= dir %>"><%= album %></a>
</div>
<div class="thumbnail">
<table>
<%  for(int i=0; i<iconFiles.length/4; i++) { %>
  <tr>
    <td><a href="/showpic.do?dir=<%= dir %>&pic=<%= (i*4+1)+".jpg" %>"><img src="<%= dir+"icon/"+"icon"+(i*4+1)+".jpg" %>" />
	<label><%= "icon"+(i*4+1)+".jpg" %></label></a>
	</td>
    <td><a href="/showpic.do?dir=<%= dir %>&pic=<%= (i*4+2)+".jpg" %>"><img src="<%= dir+"icon/"+"icon"+(i*4+2)+".jpg" %>" />
	<label><%= "icon"+(i*4+2)+".jpg" %></label></a>
	</td>
    <td><a href="/showpic.do?dir=<%= dir %>&pic=<%= (i*4+3)+".jpg" %>"><img src="<%= dir+"icon/"+"icon"+(i*4+3)+".jpg" %>" />
	<label><%= "icon"+(i*4+3)+".jpg" %></label></a>
	</td>
    <td><a href="/showpic.do?dir=<%= dir %>&pic=<%= (i*4+4)+".jpg" %>"><img src="<%= dir+"icon/"+"icon"+(i*4+4)+".jpg" %>" />
	<label><%= "icon"+(i*4+4)+".jpg" %></label></a>
	</td>
  </tr>
  <% } %>
  <% if(iconFiles.length%4!=0&&iconURL[0]!=""){ %>
   <tr>
     <% for(int i=1; i<=iconFiles.length%4; i++) { %>
	 <td><a href="/showpic.do?dir=<%= dir %>&pic=<%= ((iconFiles.length/4)*4+i)+".jpg" %>"><img src="<%= dir+"icon/"+"icon"+((iconFiles.length/4)*4+i)+".jpg" %>" />
	<label><%= "icon"+((iconFiles.length/4)*4+i)+".jpg" %></label></a>
	</td>
	<% } for(int i=1; i<=(4-iconFiles.length%4);i++) { %>
	<td>&nbsp;</td>
	<% } %>
	</tr> <% } %>
</table>

  </div>
</div>
</body>
</html>