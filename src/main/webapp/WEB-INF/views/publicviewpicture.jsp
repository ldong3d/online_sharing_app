<%@ page session="true" isELIgnored="false"
         contentType="text/html;charset=utf-8" pageEncoding="UTF-8" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ page import="java.net.URLEncoder" %>
<%@ page import="java.io.*" %>
<% request.setCharacterEncoding("UTF-8");
response.setContentType("text/html; charset=UTF-8");
String user="";
String folderPath = "";
String picName = "";
picName = request.getParameter("pic");
user=(String)request.getSession().getAttribute("user");
folderPath=request.getParameter("p1");
String rootPath=(String)request.getSession().getAttribute("rootpath");
String[] folderPathArray=folderPath.split("/");
String currentFolderPath = rootPath;
request.setAttribute("folderpath",folderPath);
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
/** begin language setting for this page **/
String string1=""; 
String string2="";
String string3="";
String string4="";
String string5="";
String string6="";
String string7="";
String string8="";
String string9="";
String string10="";
String string11="";
String string12="";
String string13="";
String string14="";
String string15="";
String string16="";
String string17="";
String string18="";
String string19="";
String string20="";
String string21="";
String string22="";
String string23="";
String string24="";
String string25="";
String string26="";
String string27="";
String string28="";
String string29="";
String string30="";
String string31="";
String string32="";
String string33="";
String string34="";
String string35="";
String string36="";
String string37="";
String string38="";
String string39="";
String string40="";
String string41="";
String string42="";
String string43="";
String string44="";
String string45="";
String string46="";
String string47="";
String string48="";
String string49="";
String string50="";
String string51="";
String string52="";
String string53="";
String string54="";
String string55="";
String string56="";
String string57="";

if(lang.equals("ch")){
string1="主页";
string2=" 上传文件";
string3=" 新建文件夹";
string4=" 下载文件";
string5=" 修改文件名";
string6=" 删除文档";
string7=" 浏览图片";
string8=" 根目录";
string9="文件名";
string10="大小";
string11="修改日期";
string12="欢迎你回来:";
string13="你上次登陆是:";
string14="退出";
string15=" 上级目录";
string16="创建相册";
string17="我的好友";
string18="共享文件";
string19="共享相册";
string20="我的博客";
string21=" 移动到";
string22=" 复制到";
string23="请先选择文件夹和文件！";
string24="请确认你要删除这些文件夹和文件？";
string25="请选择你要下载的文件和文件夹！";
string26="请确认更改 </br>旧文件(夹): ";
string27="</br>为新文件(夹): ";
string28="新建文件夹";
string29="创建";
string30="取消";
string31="删除";
string32="请只选择一个文件或文件夹！";
string33="更改";
string34="移动";
string35="请选择目标文件夹!";
string36="文件夹";
string37="文件";
string38="复制";
string39="共享给每个人";
string40="共享给朋友";
string41="取消共享";
string42="复制共享链接";
string43="共享给";
string44="每个人";
string45="朋友";
string46="无";
string47="全部选中";
string48="取消选中";
string49="加入收藏夹";
string50="请复制下面的共享链接";
string51="的共享文件";
string52="回到主菜单";
string53="第";
string54="张照片, 总共";
string55="张照片";
string56="上一张";
string57="下一张";
}
else{
string1="Home";
string2=" Upload Files";
string3=" New Folder";
string4=" Download Files";
string5=" Rename / Edit";
string6=" Remove / Delete";
string7=" View Pictures";
string8="Root Folder";
string9="Name";
string10="Size";
string11="Modified";
string12=" You Signed In As:";
string13=" You Last Login On: ";
string14="Log Out";
string15=" Parent Folder";
string16="Create Albums";
string17="My Friends";
string18="Share Files";
string19="Share Albums";
string20="My Blog";
string21=" Move To";
string22=" Copy To";
string23="You Did Not Select Any Folder or File!";
string24="Do You Want to Delete Selected?";
string25="Please Select Files to Download";
string26="Do You Want to Change </br>Old Name: ";
string27="</br>To New Name: ";
string28="New Folder";
string29="Create";
string30="Cancel";
string31="Delete";
string32="Please Just Select One!";
string33="Rename";
string34="Move";
string35="Please Select Destination Folder!";
string36="Folder";
string37="File";
string38="Copy";
string39="Share To Public";
string40="Share To Friend";
string41="Cancel Share";
string42="Get Share Link";
string43="Share To";
string44="Public";
string45="Friend";
string46="No";
string47="Select All";
string48="Unselect All";
string49="Add To Bookmark";
string50="The Public Share Link is";
string51="'s Share Files";
string52="Back To Main Menu";
string53="Pic";
string54=",Of Total";
string55="Pics";
string56="PREVIOUS";
string57="NEXT";
}
%>
<c:catch>
<sql:query var="filers" dataSource="jdbc/MyWEBDB" >
select file_name from user_file where user_name="<%= user %>" and file_share="Public" and folder_path="<%= folderPath %>" and LCASE(file_name) like "%.jpg" order by file_name
</sql:query>
</c:catch>
<c:catch>
    <c:forEach var="row" items="${filers.rows}" varStatus="counter">
        <c:if test="${row.file_name==param.pic}">
            <c:set var="currentcounter" value="${counter.count}"></c:set>
        </c:if>
    </c:forEach>
</c:catch>



<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <link href="/css/icons.css" rel="stylesheet" type="text/css"/>
        <title>View Picture</title>
		<script type='text/javascript'>
		 var lang_click_en=function(){
            window.location="<c:url value='/public/publicviewpicture.do'><c:param name='p1' value='<%= folderPath %>'/><c:param name='pic' value='<%=picName%>'/><c:param name='lang' value='en'/></c:url>";
        }

        var lang_click_ch=function() {
            window.location="<c:url value='/public/publicviewpicture.do'><c:param name='p1' value='<%= folderPath %>'/><c:param name='pic' value='<%=picName%>'/><c:param name='lang' value='ch'/></c:url>";
        }
		</script>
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
body a:hover {
    cursor: pointer;
}
.page{
	height: auto;
	width: 900px;
}
.head{
	width: 900px;
	border-top-width: thin;
	border-top-style: solid;
	border-top-color: #999999;
	border-bottom-width: thin;
	border-bottom-style: solid;
	border-bottom-color: #999999;
	text-align: left;
	font-size: 14px;
	padding-top: 5px;
	padding-bottom: 5px;
	text-decoration: none;
	padding-left: 10px;
	margin-top:10px;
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
.head a:hover strong{
color:#FF3300;
text-decoration:underline;
}


.head #backhome {
    clear:right;
    float:right;
    padding: 0px;
    width:160px;
    text-align: right;
}
.head #nav {
    width: 500px;
}
.picture table{
	width: 900px;
	height: auto;
	margin: 0px;
	padding: 0px;
}
.picture table td{
	height: auto;
	width: 900px;
}
.picture img{
	border: thin solid #333333;
	margin-top: 5px;
	margin-right: auto;
	padding: 2px;
	margin-left: 50px;
	position: relative;
	top: 5px;
}
#parentfolder{
	float: right;
	width: 140px;	
}
#parentfolder a {
    text-decoration: none;
	color: #000000;
	font-size: 14px;
	font-weight: bold;
	display: block;
}
#parentfolder a:hover{
color:#FF3300;
text-decoration:underline;
cursor: pointer;
}

#piccontrol{
padding-top: 10px;
padding-bottom: 10px;
}
#piccontrol table td{
	text-align: center;
	font-weight: normal;
	font-size: 12px;
	width:900px;
}
#piccontrol table td strong{
	
	font-weight: bold;
	font-size: 16px;
}
#lang{
	padding: 0px;
	margin-left:775px;
	margin-top:5px;
}
#lang table td {
	height: 20px;
	width: 120px;
	text-align: center;
	border: thin solid #CCCCCC;
	}
#lang table td a {
text-decoration: none;
}
#lang table td strong {
	font-family: "Times New Roman", Times, serif;
	font-size: 12px;
	color: #333333;
	text-decoration: none;
	margin: 0px;
	}
#lang a:hover strong{
cursor:pointer;
text-decoration:underline;
color: #CC6600;
}
-->
</style>
</head>
<body>
<div class="page">
<div id="lang">
		<table><tr><td><a onClick="lang_click_en()" href="#"><strong>English</strong></a><strong>&nbsp;&nbsp;/&nbsp;&nbsp;</strong>
		  <a onClick="lang_click_ch()" href="#"><strong>中文</strong></a></td></tr></table>
  </div>
<div class="head">
    <div id="backhome">
       
              <strong>&nbsp;&nbsp;&nbsp;</strong> <a href="<c:url value='/public/publicshare.do'>
        <c:param name='p1' value='<%= folderPath %>'/></c:url>">
        <img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_star" />
        <strong><%= string52 %></strong></a></div>
		<div id="parentfolder">
	  <% if (!folderPath.equals("home")) { %>
		  <table  cellpadding="0" cellspacing="0" border="0"><tr><td><a href="/public/publicviewthumbnail.do?p1=<%= URLEncoder.encode(folderPath,"utf-8") %>"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_turn_up" /><%= string15 %></a></td></tr></table><% } %>
	 </div>
    <div id="nav">
<a href="/public/publicviewthumbnail.do?p1=<%= URLEncoder.encode(rootPath,"utf-8") %>"><strong><%= string8 %></strong></a>
<% if(folderPathArray.length-rootPath.split("/").length>0) for(int i=0;i<folderPathArray.length-rootPath.split("/").length;i++) { 
    currentFolderPath = currentFolderPath + "/" + folderPathArray[i+rootPath.split("/").length]; %>   
    <strong>&gt;&gt;</strong><a href="/public/publicviewthumbnail.do?p1=<%= URLEncoder.encode(currentFolderPath,"utf-8") %>"><strong><%= folderPathArray[i+rootPath.split("/").length] %></strong></a>
<% } %>
    </div>

</div>
<div id="piccontrol">
<table cellpadding="0" cellspacing="0" border="0"><tr>
<td><%= string53 %><strong>&nbsp;${currentcounter}&nbsp;</strong><%= string54 %><strong>&nbsp;${filers.rowCount}&nbsp;</strong><%= string55 %></td></tr>
     <tr><td><c:choose>
            <c:when test="${currentcounter>1}">
                <input type="button" onClick="location.href='<c:url value="/public/publicviewpicture.do"><c:param name="p1" value="<%= folderPath %>"/><c:param name="pic" value="${filers.rows[currentcounter-2].file_name}"/></c:url>'" value="&lt;&lt;<%=string56%>"/>
            </c:when>
                <c:when test="${currentcounter==1}">
            <input type="button" value="&lt; <%=string56%>"/>
            </c:when>
        </c:choose>
         <strong>&nbsp;&nbsp;</strong>
        <c:choose>
            <c:when test="${currentcounter<filers.rowCount}">
<input type="button" onClick="location.href='<c:url value="/public/publicviewpicture.do"><c:param name="p1" value="<%= folderPath %>"/><c:param name="pic" value="${filers.rows[currentcounter].file_name}"/></c:url>'" value="<%=string57%> &gt;&gt;"/>
            </c:when>
              <c:when test="${currentcounter==filers.rowCount}">
              <input type="button" value="<%=string57%> &gt;"/>
            </c:when>
         </c:choose></td></tr></table>
</div>
<div class="picture">
<table>
  <tr>
    <td><img alt="<%= picName %>" src="<c:url value='/public/publicgetpicture.do'><c:param name='p1' value='<%= folderPath %>' />
                   <c:param name="pic" value='<%= picName %>'/>
      <c:param name='size' value='big'/></c:url>" />
	</td>
	</tr>
</table>
  </div>
</div>
</body>
</html>