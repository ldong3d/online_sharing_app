<%@ page import="java.io.*" %>
<% String dir=request.getParameter("dir");
String pic=request.getParameter("pic"); 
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
String picDirString="";
picDirString=homeDirString+"\\"+path[1]+"\\"+path[2];
File picDir=new File(picDirString);
File[] picFiles=picDir.listFiles(new FilenameFilter(){public boolean accept(File dir,String name) {return name.endsWith(".jpg")||name.endsWith(".JPG");}});
int picNum=picFiles.length-1;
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
	font-weight: bold;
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
.dir{
	clear: left;
	width: auto;
}
.navigate{
	float: right;
	width: auto;
}
.picture table{
	width: 800px;
	height: auto;
	margin: 0px;
	padding: 0px;
}
.picture table td{
	height: 500px;
	width: 800px;
}
.picture img{
	border: thin solid #333333;
	margin-top: 0px;
	margin-right: auto;
	padding: 2px;
	margin-bottom: 50px;
	margin-left: 100px;
}
-->
</style>
</head>
<body>
<div class="page">
<div class="head">
<div class="navigate">
<strong><%= pic.replaceAll("\\.jpg","") %> OF <%= picNum %></strong>
<strong>&nbsp;&nbsp;&nbsp;</strong>
<%  if((new Integer(pic.replaceAll("\\.jpg","")).intValue())>1) { %>
<input type=button onClick="location.href='?dir=<%= dir %>&pic=<%= (new Integer(pic.replaceAll("\\.jpg","")).intValue()-1)+".jpg" %>'" value="&lt;PREVIOUS"></input>
<% } else { %>
<input type=button value="&lt;PREVIOUS"></input>
<% } %>
<strong>&nbsp;&nbsp;</strong>
<% if((new Integer(pic.replaceAll("\\.jpg","")).intValue())<picNum) { %>
<input type=button onClick="location.href='?dir=<%= dir %>&pic=<%= (new Integer(pic.replaceAll("\\.jpg","")).intValue()+1)+".jpg" %>'" value="NEXT &gt;"></input>
<% } else { %>
<input type=button value="NEXT &gt;"></input>
<% } %>
</div>
<div class="dir">
<a href="/">HOME</a><strong>&nbsp;/&nbsp;</strong>
<a href="/photo/index.html">PHOTO GALLERY</a><strong>&nbsp;/&nbsp;</strong>
<a href="/thumbnail.do?dir=<%= dir %>"><%= album %></a>
</div>
</div>
<div class="picture">
<table>
  <tr>
    <td><img src="<%= dir+"/"+pic %>" />
	</td>
	</tr>
</table>
  </div>
</div>
</body>
</html>