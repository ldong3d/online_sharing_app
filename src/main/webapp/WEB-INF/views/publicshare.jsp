<%@ page import="mypackage.WeatherInfo" session="true" isELIgnored="false" pageEncoding="UTF-8"
contentType="text/html;charset=UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ page import="java.text.*" %>
<%@ page import="java.util.*" %>
<%@ page import="java.sql.Timestamp" %>
<%@ page import="java.net.URLEncoder" %>
<% request.setCharacterEncoding("UTF-8");
response.setContentType("text/html; charset=UTF-8");
response.setCharacterEncoding("UTF-8");
String folderPath = request.getParameter("p1");
String rootPath=(String)request.getSession().getAttribute("rootpath");
if(rootPath==null||rootPath.equals("")){
rootPath=folderPath;
request.getSession().setAttribute("rootpath",rootPath);
}
String user=request.getParameter("p2");
String[] folderPathArray=folderPath.split("/");
String currentFolderPath = rootPath;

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
}
else{
string1="Home";
string2=" Upload Files";
string3=" New Folder";
string4=" Download Files";
string5=" Rename / Edit";
string6=" Remove / Delete";
string7=" View Pictures";
string8="My Home";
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
}
%>
<c:catch>
<c:if test="${empty user}">
<sql:query var="rs" dataSource="jdbc/MySQLDB" >
select firstname,lastname from users where user_name="<%= user %>"
</sql:query>
<c:set var="user" value="${param.p2}" scope="session"/>
<c:set var="firstname" value="${rs.rows[0].firstname}" scope="session" />
<c:set var="lastname" value="${rs.rows[0].lastname}" scope="session" />
</c:if>
</c:catch>

<c:catch>
<sql:query var="folderrs" dataSource="jdbc/MyWEBDB" >
select folder_name,modify_date from user_folder where user_name="${user}" and folder_share="Public" and folder_path="<%= folderPath %>" order by folder_name
</sql:query>

<sql:query var="filers" dataSource="jdbc/MyWEBDB" >
select file_name,file_size,modify_date from user_file where user_name="${user}" and folder_path="<%= folderPath %>" and file_share="Public" order by file_name
</sql:query>
</c:catch>


<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <title>${lastname}&nbsp;&nbsp;${firstname}&nbsp;<%= string51 %></title>
		
<script type="text/javascript" src="/js/jquery-1.4.4.min.js"></script>
<script type="text/javascript" src="/js/jquery-impromptu.3.1.min.js"></script>
<script type='text/javascript'>
	
        function getXYpos(elem) {
        if (!elem) {
      return {"x":0,"y":0};
        }
       var xy={"x":elem.offsetLeft,"y":elem.offsetTop}
      var par=getXYpos(elem.offsetParent);
      for (var key in par) {
          xy[key]+=par[key];
           }
        return xy;
             }

        var lang_click_en=function(){
            window.location="<c:url value='/public/publicshare.do'><c:param name='p1' value='<%= folderPath %>'/><c:param name='lang' value='en'/></c:url>";
        }

        var lang_click_ch=function() {
            window.location="<c:url value='/public/publicshare.do'><c:param name='p1' value='<%= folderPath %>'/><c:param name='lang' value='ch'/></c:url>";
        }

      	
	var $el = function (id) {
	return document.getElementById(id);
	}
	
		
	var checkall_click = function()
	{
	 var inputs = document.getElementsByTagName("input");
	 if($el("checkall").checked==true)
	   { 
	     for(var i=0; i<inputs.length; i++)
		   {
		    if(inputs[i].type=="checkbox"&&(inputs[i].name=="filecheckbox"||inputs[i].name=="foldercheckbox"))
			    {inputs[i].checked=true;}
		    }
	    }
	  else 
	    {
		  for(var i=0; i<inputs.length; i++)
		   {
		    if(inputs[i].type=="checkbox")
			    {inputs[i].checked=false;}
		    }
		 }	
	}
	
	
   var download_click = function()
   { 
    var inputs = document.getElementsByTagName("input"); //or document.forms[0].elements;   
    var cbs = []; //will contain all checkboxes   
    var folderchecked = []; //will contain all checked folder checkboxes 
	var filechecked = []; //will contain all checked file checkboxes 
	
    for (var i = 0; i < inputs.length; i++) 
   {   
    if (inputs[i].type == "checkbox") 
	  {   
       cbs.push(inputs[i]);   
       if (inputs[i].checked&&inputs[i].name=="foldercheckbox") 
	    {  
         folderchecked.push(inputs[i]);   
         } 
	   else if(inputs[i].checked&&inputs[i].name=="filecheckbox") 
	    {
	   filechecked.push(inputs[i]);
	     } 
	  }   
    }
	if (filechecked.length==0&&folderchecked.length==0)
	{
	var alerttext = "<%= string25 %>";
	$.prompt(alerttext);
//	alert("Please Select Files to Download");
	}
	else {
    //         var els=[];
   //  els=document.getElementsByTagName("UL");
   //  for(var i=0;i<els.length;i++)
   //      {
    //         if(els[i].getAttribute("CLASS")=="menu2list")
    //         {
    //           els[i].style.display="none";
    //         }
     //    }
   var requesturl="<c:url value='/public/publicdownload.do'><c:param name='folderpath' value='<%= folderPath %>'/></c:url>";
    for(var i=0;i<filechecked.length;i++)
	{ requesturl=requesturl+"&file="+encodeURI(filechecked[i].value);}
        for(var i=0;i<folderchecked.length;i++)
	{ requesturl=requesturl+"&folder="+encodeURI(folderchecked[i].value);}
   window.location=requesturl; //window.open(requesturl,"Download_Files","width=500,height=500,resizeable=0,menubar=0,directories=0,scrollbars=0,location=0,toolbar=0,status=0");  
    
    }
   }
   var viewthumbnail_click = function(){
   window.location="<c:url value='/public/publicviewthumbnail.do'><c:param name='p1' value='<%=folderPath %>'/></c:url>";
   }
	
	window.onload = function() {
	$el("checkall").onclick=checkall_click;
	var pagerealheight=$el("middlebar").clientHeight+250;
	$el("page").style.height=pagerealheight+"px";
	}
	
	function checkallunselect_click(){
	$el("checkall").checked=false;
	checkall_click();
	}
	
	function checkallselect_click(){
	$el("checkall").checked=true;
	checkall_click();
	}
	
	function sharelink_click(){
	var sharelink="http://"+window.location.host+"/public/publicshare.do?p1="
	  +encodeURIComponent("<%= rootPath %>")+"&p2="+encodeURIComponent("${user}");
	  var prompttext="<%= string50 %>"+":</br><textarea id='sharelinktextarea'>" +sharelink+"</textarea>";
	  $.prompt(prompttext);
	}
	
	function bookmark_click(){
	var bookmarklink = "http://"+window.location.host+"/public/publicshare.do?p1="
	+encodeURIComponent("<%= rootPath %>")+"&p2="+encodeURIComponent("${user}");
	var bookmarkname = "${lastname}"+" "+"${firstname}"+" "+"<%= string51 %>";
	if(window.sidebar){
	window.sidebar.addPanel(bookmarkname,bookmarklink,"");
	                  }
	else if(window.external){
	window.external.AddFavorite(bookmarklink,bookmarkname);
	                        }
    
		}
	
	</script>
	 <link rel="shortcut icon" href="/favicon.ico"/>
	<link href="/css/icons.css" rel="stylesheet" type="text/css"/>
	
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
body {
	margin-left: 10px;
	margin-right: 10px;
	position:relative;
	z-index:1;
	background-color: #ffffff;
}
a img {border: 0;}


#page {
	width:900px;
	margin: 0 auto;
	background-color: #f8ffff;
	color:white;
	border: 2px solid #999999;
	display: block;
}
.header{
	text-align:center;
	vertical-align: middle;
	padding: 0px;
	margin: 0px;
	border-top-width: thin;
	border-right-width: thin;
	border-bottom-width: 1px;
	border-left-width: thin;
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: solid;
	border-left-style: none;
	height: 30px;
	border-bottom-color: #CCCCCC;
}
.header p {
	width: 600px;
	margin: 0px;
	padding: 0px;
}
.menu{
	height: 30px;
	background: #444444;
	border-top:1px solid white;
	border-bottom:1px solid white;
	font-family:arial, verdana, sans-serif;

}
.menu .menu1list{
	margin:0;
	padding:0;
	list-style:none;
	white-space:nowrap;
	position: relative;
	height: 30px;
	width: auto;
	z-index: 500;
}
.menu li{
   position:relative;
   z-index:500;
   border-top-width: 0px;
	border-right-width: 1px;
	border-bottom-width: 0px;
	border-left-width: 0px;
	border-right-style: solid;
	border-left-style: none;
	border-top-style: none;
	border-bottom-style: none;
	margin: 0px;
	padding: 0px;
}

.menu ul ul ul, .menu ul ul{position:absolute;}
.menu1list .menu1{
    float:left;
	width: 145px;
	text-align: center;
	height: 30px;
	display:block;
}
.menu1list .menu1 a{
    display:block;
	height: 30px;
	color: white;
	text-decoration: none;
	text-align: center;
	line-height:30px;
}
.menu1list .menu1 a:hover{
color:#FFFF00;
cursor:pointer;
text-decoration:underline;
}
.menu1list .menu1 strong{
	display:block;
	height: 30px;
	white-space:nowrap;
	font-size: 12px;
	}
.menu ul.menu1list ul.menu2list,
.menu ul.menu1list ul.menu2list ul.menu3list{
display:none;
}
.menu .menu2list{
margin:0;
padding:0;
list-style:none;
width:145px;
top:30px;
left:0px;
text-align:center;
background:#888888;
	z-index: 500;
}
.menu .menu1list .menu2list .menu3list{
margin:0;
padding:0;
list-style:none;
width:145px;
top:-1px;
left:149px;
}
.menu li.menu2, .menu li.menu3{
	height:30px;
	margin:0px;
	padding:0px;
	text-align:center;
	border-top-width:1px;
	border-right-width: 1px;
	border-bottom-width: 1px;
	border-left-width: 1px;
	border-top-style: solid;
	border-right-style: solid;
	border-bottom-style: solid;
	border-left-style: solid;
}

.menu ul.menu1list li:hover ul.menu2list{
display:block;
background:#888888;
}
.menu ul.menu1list ul.menu2list li:hover ul.menu3list{
display:block;
background:#888888;
}
.leftbar{
	color: #000066;
	height: 400px;
	width: 160px;
	float: left;
	line-height: normal;
	clear: left;
	display: block;
	margin: 0px;
	padding: 0px;
}
.leftbar ul {
	text-align: center;
	margin-top: 20px;
	list-style-type: none;
	margin-right: 0px;
	margin-bottom: 0px;
	margin-left: 0px;
	background-color: #f7ffff;
	border: 1px none #CCCCCC;
	font-size: 12px;
	padding-top: 0px;
	padding-right: 0px;
	padding-bottom: 0px;
	padding-left: 10px;
}
.leftbar li {
	border: 1px solid #CCCCCC;
	height: 35px;
	display:block;
	text-align: left;
	padding-left: 20px;
}
.leftbar li a{
	text-decoration: none;
	font-size: 12px;
}
.leftbar li img{
	position: relative;
	top: 3px;
}
.leftbar ul li strong.actionlabel{
	font-size: 12px;
	color: #333333;
	font-weight: normal;
	margin: 0px;
	padding: 0px;
	position: relative;
	top: 5px;
	font-family: "Times New Roman", Times, serif;
}

.leftbar ul li:hover strong{
	font-size: 12px;
	font-weight: bold;
	color: #CC6600;
	text-decoration: underline;
    cursor:pointer; 
}

#middlebar{
	width: 700px;
	float: right;
	padding: 0px;
	display: block;
	border-top-style: dotted;
	border-right-style: dotted;
	border-bottom-style: dotted;
	border-left-style: dotted;
	border-top-width: thin;
	border-right-width: thin;
	border-bottom-width: thin;
	border-left-width: thin;
	margin-top: 10px;
	margin-right: 0px;
	margin-bottom: 0px;
	margin-left: 10px;
	clear: none;
}
#middlebar table{
margin-top: 10px;
margin-left:10px;}
#middlebar table td{
height:auto;}
#middlebar table td.nav a{
	color: #333333;
	font-size: 12px;
	text-decoration: none;
}
#middlebar table td.nav a:hover{
    cursor:pointer;
	font-weight: bold;
	text-decoration: underline;
	color:#CC6600;
	
}
 #navdetail{
	overflow: auto;
	margin: 0px;
	padding: 0px;
	height: 400px;
	width: 700px;
	float: right;
	
}

#middlebar ul{
	margin-top: 0px;
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: none;
	border-left-style: none;
	list-style-type: none;
	color: #333333;
	margin-right: 0px;
	margin-bottom: 0px;
	margin-left: 10px;
	padding: 0px;
	font-size: 12px;
}
#middlebar ul li{
	width:655px;
	padding-left:10px;
	display: block;
	height: 25px;
	margin: 0px;
}
#middlebar ul li img{
	position: relative;
	top: 3px;
}
#middlebar ul li.detaillistrename img{
	position: relative;
	top: 1px;
}
#middlebar ul li input.checkbox{
	position: relative;
	top: 2px;
	float: left;
	clear: left;
}
#middlebar ul li.desc{
	border-top-width: 1px;
	border-right-width: 1px;
	border-bottom-width: 1px;
	border-left-width: 1px;
	border-top-style: solid;
	border-bottom-style: solid;
	border-top-color: #999999;
	border-right-color: #999999;
	border-bottom-color: #999999;
	border-left-color: #999999;
	font-weight: bold;
}
#middlebar ul li.desc strong.label1{
	float: left;
	width: 415px;
	padding-top: 4px;
}

#middlebar li a{
	text-decoration: none;
	color: #333333;
	font-size: 12px;
}
#middlebar li.parentfolder a:hover,
#middlebar li.nav a:hover{
	cursor:pointer;
	font-weight: bold;
	text-decoration: underline;
}

#middlebar li input.checkbox{
	float: left;
}
#middlebar li input.folderinputrename,
#middlebar li input.fileinputrename{
	width:180px;
	font-size: 12px;
}
#middlebar li strong.label1{
	width: 415px;
	float: left;
	clear: none;
	border: 1px none #999999;
}
#middlebar li strong.label2{
	width: 70px;
	float: left;
	border: 1px none #999999;
	padding-top: 4px;

}
#middlebar li strong.label3{
	width: 120px;
	float: left;
	border: 1px none #999999;
	padding-top: 4px;
}

#middlebar li strong.label4{
	width: 70px;
	float: right;
	clear: right;
	border: 1px none #999999;
	padding-top: 4px;
}
#middlebar li.detaillist strong{
	font-size: 12px;
	font-weight: normal;
}

#middlebar ul li.detaillist:hover{
    cursor:pointer;
	display:block;
	border-top-width: 1px;
	border-right-width: 1px;
	border-bottom-width: 1px;
	border-left-width: 1px;
	border-top-style: solid;
	border-bottom-style: solid;
	border-left-style: solid;
	border-right-style: solid;
	border-top-color: #999999;
	border-right-color: #999999;
	border-bottom-color: #999999;
	border-left-color: #999999;
	background-color: #f4ffff;
}
#middlebar ul li.detaillist strong:hover{
cursor:pointer;
}
#lang{
	clear: right;
	float: right;
	margin-right: 10px;
	margin-top: 5px;
	border: 1px solid #999999;
	padding: 0px;
	height: 20px;
	width: 120px;
	text-align: center;
	margin-bottom: 5px;
}
#lang a {
text-decoration: none;
}
#lang strong {
	font-family: "Times New Roman", Times, serif;
	font-size: 12px;
	color: #333333;
	text-decoration: none;
	margin: 0px;
	padding: 2px;
}
#lang a:hover strong{
cursor:pointer;
text-decoration:underline;
color: #CC6600;


}
/* begin style sheet for prompt function */
.jqifade{
	position: absolute;
	background-color: #aaaaaa;
}
div.jqi{
	width: 500px;
	font-family: Verdana, Geneva, Arial, Helvetica, sans-serif;
	position: absolute;
	background-color: #ffffff;
	font-size: 11px;
	text-align: left;
	border: solid 1px #eeeeee;
	border-radius: 10px;
	-moz-border-radius: 10px;
	-webkit-border-radius: 10px;
	padding: 7px;
}
div.jqi .jqicontainer{
	font-weight: bold;
}
div.jqi .jqiclose{
	position: absolute;
	top: 4px; right: -2px;
	width: 18px;
	cursor: default;
	color: #bbbbbb;
	font-weight: bold;
}
div.jqi .jqimessage{
	padding: 10px;
	line-height: 20px;
	color: #444444;
}
div.jqi .jqibuttons{
	text-align: right;
	padding: 5px 0 5px 0;
	border: solid 1px #eeeeee;
	background-color: #f4f4f4;
}
div.jqi button{
	padding: 3px 10px;
	margin: 0 10px;
	background-color: #2F6073;
	border: solid 1px #f4f4f4;
	color: #ffffff;
	font-weight: bold;
	font-size: 12px;
}
div.jqi button:hover{
	background-color: #728A8C;
}
div.jqi button.jqidefaultbutton{
	background-color: #BF5E26;
}
.jqiwarning .jqi .jqibuttons{
	background-color: #BF5E26;
}
 #sharelinktextarea{
	width: 450px;
	height:100px;
	overflow: auto;
}
/* end style sheet for prompt function */
 
-->
    </style>
	
    </head>
	<body>
		<div id="page" >
		  <div class="header">
		  <div id="lang">
		  <a onClick="lang_click_en()" href="#"><strong>English</strong></a><strong> / </strong>
		  <a onClick="lang_click_ch()" href="#"><strong>中文</strong></a>
		  </div>
		  <p>&nbsp;</p>
		  </div> 
		  <div class="menu">
			<ul class="menu1list">
		  <li class="menu1"><a onClick="download_click()" href="#"><strong><%= string4 %></strong></a></li>
		  <li class="menu1"><a onClick="viewthumbnail_click()" href="#"><strong><%= string7 %></strong></a></li>
		   <li class="menu1"><a onClick="checkallselect_click()" href="#"><strong><%= string47 %></strong></a>
		    <!--  <ul class="menu2list">
		      <li class="menu2"><a href=""><strong>List Albums</strong></a></li>
		      <li class="menu2"><a href=""><strong>New Album</strong></a></li>
                      <li class="menu2"><a href=""><strong>Download Albums</strong></a></li>
                      <li class="menu2"><a href=""><strong>Rename Album</strong></a></li>
			  <li class="menu2"><a href=""><strong>Delete An Album</strong></a></li>
		      </ul> -->
		  </li>
		  <li class="menu1"><a onClick="checkallunselect_click()" href="#"><strong><%= string48 %></strong></a></li>
		  <li class="menu1"><a onClick="sharelink_click()" href="#"><strong><%= string42 %></strong></a></li>
		  <li class="menu1"><a onClick="bookmark_click()" href="#"><strong><%= string49 %></strong></a></li>
		  </ul>			
		  </div>
		   <div class="leftbar">
		   <ul class="fileactionlist">
		   <li><a id="downloadfiles" onClick="download_click()" href="#"><strong class="actionlabel"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_put_blue" /><%= string4 %></strong></a></li>
                  <li><a id="viewthumbnailaction" onClick="viewthumbnail_click()" href="#" ><strong class="actionlabel"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_camera_blue" /><%= string7 %></strong></a></li>       
		   </ul> 	
		  </div>
		  <div id="middlebar">
			<table cellpadding="0" cellspacing="0">
			<td class="nav"><a href="?p1=<%= URLEncoder.encode(rootPath,"utf-8") %>"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_star" /><%= string8 %></a><% if(folderPathArray.length-rootPath.split("/").length>0) for(int i=0;i<folderPathArray.length-rootPath.split("/").length;i++) { currentFolderPath=currentFolderPath+"/"+folderPathArray[i+rootPath.split("/").length];%>
                      &gt;&gt;<a href="?p1=<%= URLEncoder.encode(currentFolderPath,"utf-8") %>"><%= folderPathArray[i+rootPath.split("/").length] %></a><% } %></td></table>
		  <ul class="filelist">
		  
		  <li class="desc"><input class="checkbox" id="checkall" type="checkbox"><strong class="label1"><%= string9 %></strong><strong class="label2"><%= string10 %></strong><strong class="label3"><%= string11 %></strong></li>
		  <% if (!folderPath.equals(rootPath)) { %>
		  <li class="parentfolder"><a href="?p1=<%= URLEncoder.encode(folderPath.substring(0,folderPath.lastIndexOf("/")),"utf-8") %>"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_turn_up" /><%= string15 %></a></li><% } %>
                  </ul>
                  <div id="navdetail" >
                   <ul class="filelist">  
		  <c:forEach var="row" items="${folderrs.rows}">
		  <li class="detaillist" id="folderlist_${row.folder_name}"><input class="checkbox" name="foldercheckbox" type="checkbox" value="${row.folder_name}"><a href="<c:url value='/public/publicshare.do'><c:param name='p1' value='${param.p1}/${row.folder_name}'/></c:url>" ><strong class="label1"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" />${row.folder_name}</strong></a>
		  </li>
		 
		  </c:forEach>
		  <c:forEach var="row" items="${filers.rows}" >
                      <li class="detaillist" id="filelist_${row.file_name}"><input class="checkbox" name="filecheckbox" type="checkbox" value="${row.file_name}"><% if(((String)((Map)pageContext.getAttribute("row")).get("file_name")).toLowerCase().indexOf(".jpg")!=-1) { %> <a href="<c:url value='/public/publicviewpicture.do'><c:param name='p1' value='<%= folderPath %>'/><c:param name='pic' value='${row.file_name}' /></c:url> "><% } %><strong class="label1"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" />${row.file_name}</strong><strong class="label2"><c:choose> <c:when test="${row.file_size/(1024*1024*1000)>1}"><fmt:formatNumber
     value="${row.file_size/(1024*1024*1024)}" 
     maxFractionDigits="1" minFractionDigits="1"/>&nbsp;GB</c:when><c:when test="${row.file_size/(1024*1000)>1}"><fmt:formatNumber value="${row.file_size/(1024*1024)}" maxFractionDigits="1" minFractionDigits="1"/>&nbsp;MB</c:when><c:when test="${row.file_size/(1000)>1}"><fmt:formatNumber value="${row.file_size/(1024)}" maxFractionDigits="1" minFractionDigits="1"/>&nbsp;KB</c:when><c:otherwise>${row.file_size}&nbsp;bytes</c:otherwise></c:choose></strong><strong class="label3"><fmt:formatDate value="${row.modify_date}" pattern="yyyy/MM/dd HH:mm a"/></strong><% if(((String)((Map)pageContext.getAttribute("row")).get("file_name")).toLowerCase().indexOf(".jpg")!=-1) { %></a><% } %></li>
	      
		  </c:forEach>
		  </ul>
                  </div>
		  </div>
          
          </div>
</body>
	</html>