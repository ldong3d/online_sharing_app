<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ page import="mypackage.WeatherInfo" session="true" isELIgnored="false" pageEncoding="UTF-8"
contentType="text/html;charset=UTF-8"%>
<%@ page import="java.text.*" %>
<%@ page import="java.util.*" %>
<%@ page import="java.sql.Timestamp" %>
<%@ page import="java.net.URLEncoder" %>
<% request.setCharacterEncoding("UTF-8");
response.setContentType("text/html; charset=UTF-8");
String user="";
String folderPath = "";
String newFolder="";
user=request.getRemoteUser();
folderPath=request.getParameter("folderpath");
newFolder=request.getParameter("newfolder");
if(newFolder==null||newFolder.equals("")) newFolder="";
if(folderPath==null||folderPath.equals("")) folderPath="home";
String[] folderPathArray=folderPath.split("/");
String currentFolderPath = "home";
request.setAttribute("folderpath",folderPath);
%>
<c:if test='<%= !newFolder.equals("")%>' >
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
insert into user_folder(user_name,folder_path,folder_name,modify_date) values("<%= user %>","<%= folderPath %>","<%= newFolder%>","<%= new Timestamp(new Date().getTime()) %>")
</sql:update>
</c:catch>
<c:redirect url="/index.jsp" >
<c:param name="folderpath" value="<%= folderPath %>" />
</c:redirect>
</c:if>

<c:if test="${empty time}">
<sql:query var="rs" dataSource="jdbc/MySQLDB" >
select login_time,firstname,lastname from users where user_name="<%= user %>"
</sql:query>
<c:set var="time" value="${rs.rows[0].login_time}" scope="session" />
<c:set var="firstname" value="${rs.rows[0].firstname}" scope="session" />
<c:set var="lastname" value="${rs.rows[0].lastname}" scope="session" />
<sql:update dataSource="jdbc/MySQLDB" >
update users set login_time="<%= new Timestamp(new Date().getTime()) %>" where user_name="<%= user %>"
</sql:update>
</c:if>
<sql:query var="folderrs" dataSource="jdbc/MyWEBDB" >
select folder_name,modify_date from user_folder where user_name="<%= user %>" and folder_path="<%= folderPath %>" order by folder_name
</sql:query>

<sql:query var="filers" dataSource="jdbc/MyWEBDB" >
select file_name,file_size,modify_date from user_file where user_name="<%= user %>" and folder_path="<%= folderPath %>" order by file_name
</sql:query>

<html>
	<head>
	<script type='text/javascript'>
	
	var renamelistid="";
	var listid="";
	var renameinputid="";
	var renamevalueold="";
	var renametype="";
	
	var $ = function (id) {
	return document.getElementById(id);
	}
	var newfoldercreate_click=function(){
	var folderinput=$("newfolderinput");
	var folderinputtext=encodeURI(folderinput.value);
	//folderinputtext=folderinputtext.replace("+","%2B");
	//folderinputtext=folderinputtext.replace("/", "%2F");
	var querystring=window.location.search;
	if(querystring==""){
	var requesturl="?newfolder="+folderinputtext;
	}
	else {
	var requesturl=querystring+"&newfolder="+folderinputtext;
	}
	$("newfolderli").style.display="none";
	window.location=requesturl;
	}
	
	var newfolderaction_click = function(){
	$("newfolderli").style.display="block";
	}
	
	var newfoldercancel_click = function(){
	$("newfolderli").style.display="none";
	}
	
	var removeaction_click = function() 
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
	if(folderchecked.length==0&&filechecked.length==0) 
   {
	alert("You Did Not Select Any Folder or File!");  
	}
	else 
	{  
	var removeresponse=confirm("Do You Want to Delete Selected?");
	if(removeresponse)
	  {
       var removefolders=""; 
       var removefiles="";
       for(var i=0;i<folderchecked.length;i++)
	     {
         removefolders=removefolders+"&removefolder="+encodeURI(folderchecked[i].value);
         }
	   for(var i=0;i<filechecked.length;i++)
	    {
        removefiles=removefiles+"&removefile="+encodeURI(filechecked[i].value);
         }
	// alert("remove folder query is: "+removefolders+"\n\rremove file query is: "+removefiles);
	  if(window.location.search=="")
	     {
	     var requesturl="/remove.do?folderpath=home";
	     }
	     else
		 {
	      var requesturl="remove.do"+window.location.search;
	      }
	  window.location=requesturl+removefolders+removefiles;
	   } 
	  }
	}
	
	var checkall_click = function()
	{
	 var inputs = document.getElementsByTagName("input");
	 if($("checkall").checked==true)
	   { 
	     for(var i=0; i<inputs.length; i++)
		   {
		    if(inputs[i].type=="checkbox")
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
	
	var rename_click = function()  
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
	if(folderchecked.length==0&&filechecked.length==0) 
   {
	alert("You Did Not Select Any Folder or File!");  
	}
	else if((folderchecked.length+filechecked.length)>1) 
	{ 
	 alert("Please Just Select One!");
	 }
	 else if(folderchecked.length==1)
	 {
	  $("folderlist_"+folderchecked[0].value).style.display="none";
	 $("folderlistrename_"+folderchecked[0].value).style.display="block";
	  renamelistid="folderlistrename_"+folderchecked[0].value;
	  listid="folderlist_"+folderchecked[0].value;
	  renameinputid="folderinputrename_"+folderchecked[0].value;
	  renamevalueold=folderchecked[0].value;
	  folderchecked[0].checked=false;
	  renametype="folder";
	 }
	 else if(filechecked.length==1)
	 {
	   $("filelist_"+filechecked[0].value).style.display="none";
	   $("filelistrename_"+filechecked[0].value).style.display="block";
	   renamelistid="filelistrename_"+filechecked[0].value;
	  listid="filelist_"+filechecked[0].value;
	  renameinputid="fileinputrename_"+filechecked[0].value;
	  renamevalueold=filechecked[0].value;
	   filechecked[0].checked=false;
	   renametype="file";
	 }

}

  var renamebutton_click = function()
 {
   $(renamelistid).style.display="none";
   $(listid).style.display="block";
   alert("new name is: "+$(renameinputid).value+"\n\rold name is: "+renamevalueold);
   var newnameinput=$(renameinputid).value;
   var oldnameinput=renamevalueold;
    renamelistid="";
	listid="";
	renameinputid="";
	renamevalueold="";
	var renamequery="&newname="+encodeURI(newnameinput)+"&oldname="+encodeURI(oldnameinput)+"&renametype="+renametype;
	var querystring=window.location.search;
	if(querystring=="")
	     {
	     var requesturl="/rename.do?folderpath=home";
	     }
	      else  
		 {
	      var requesturl="/rename.do"+querystring;
	      }
	  window.location=requesturl+renamequery;
  }
  
   var renamecancel_click = function()
   {
     $(renamelistid).style.display="none";
   $(listid).style.display="block";
    renamelistid="";
	listid="";
	renameinputid="";
	renamevalueold="";
   }
   
   var upload_click = function()
   { window.open("<c:url value='/upload.do'><c:param name='folderpath' value='${requestScope.folderpath}'/></c:url>","UploadFiles","width=500,height=500,resizeable=0,menubar=0,directories=0,scrollbars=0,location=0,toolbar=0,status=0");  
   }
	
	window.onload = function() {
	$("newfoldercreate").onclick=newfoldercreate_click;
	$("newfolderaction").onclick=newfolderaction_click;
	$("newfoldercancel").onclick=newfoldercancel_click;
	$("removeaction").onclick=removeaction_click;
	$("checkall").onclick=checkall_click;
	$("renameaction").onclick=rename_click;
	var pagerealheight=$("middlebar").clientHeight+250;
	$("page").style.height=pagerealheight+"px";
	}
	</script>
	<link href="/css/icons.css" rel="stylesheet" type="text/css"/>
		<title>Alice's Home Page</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<!--[if IE]>
<style type="text/css" media="screen">
body {
behavior: url(/css/csshover3.htc);
font-size: 100%;
}

.menu ul li {float: left; width: 100%;}
.menu ul li a {height: 1%;} 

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
	width:1000px;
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
	border-bottom-width: thin;
	border-left-width: thin;
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: none;
	border-left-style: none;
	height: 30px;
}
.leftbar{
	color: #000066;
	height: 400px;
	width: 160px;
	float: none;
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
	background-color: f7ffff;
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
.leftbar ul li a:hover strong{
	font-size: 12px;
	font-weight: bold;
	color: #CC6600;
	text-decoration: underline;
}

.rightbar{
	height: 400px;
	width: 200px;
	float: right;
	line-height: normal;
	clear: none;
	padding: 0px;
	margin: 0px;
}

.rightbar ul.logout {
	list-style-type: none;
	float: right;
	border: 1px solid #999999;
	margin-top: 20px;
	margin-right: 10px;
	margin-bottom: 0px;
	margin-left: 10px;
	text-align: right;
	color: #000066;
	font-family: Arial, Helvetica, sans-serif;
	background-color: f7ffff;
	padding: 10px;
}
.rightbar .logout li{
	font-size: 12px;
	line-height: 25px;
}
.rightbar .logout li.name{
	font-size: 13px;
	font-weight: bold;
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
}

.menu ul ul ul, .menu ul ul{position:absolute;}
.menu1list .menu1{
    float:left;
	width: 132px;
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
width:150px;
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
width:150px;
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
#middlebar{
	width: 600px;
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
#middlebar ul{
	margin-top: 10px;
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
	width:590px;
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
	width: 380px;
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
#newfolderli img{
	position: relative;
	top: 1px;
}
#newfolderinput{
	width: 200px;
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
	width: 380px;
	float: left;
	clear: none;
	border: 1px none #999999;
}
#middlebar li strong.label2{
	width: 50px;
	float: left;
	border: 1px none #999999;
	padding-top: 4px;
}
#middlebar li strong.label3{
	width: 120px;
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



-->
    </style>
	
	<head>
		<body>
		<div id="page" >
		  <div class="header">
		  <p>&nbsp;</p>
		  </div> 
		  <div class="menu">
			<ul class="menu1list">
		  <li class="menu1"><a href="/"><strong>Home</strong></a></li>
		  <li class="menu1"><a href=""><strong>Upload Files</strong></a>
		  <ul class="menu2list">
		  <li class="menu2"><a href=""><strong>Folders</strong></a>
		       <ul class="menu3list">
		       <li class="menu3"><a href=""><strong>Create New Folder</strong></a></li>
			   <li class="menu3"><a href=""><strong>Rename A Folder</strong></a></li>
			   <li class="menu3"><a href=""><strong>Remove A Folder</strong></a></li>
		       </ul></li>
		  <li class="menu2"><a href=""><strong>Files</strong></a>
		       <ul class="menu3list">
		       <li class="menu3"><a href=""><strong>Upload Files</strong></a></li>
			   <li class="menu3"><a href=""><strong>Rename A File</strong></a></li>
		       <li class="menu3"><a href=""><strong>Remove A File</strong></a></li>
		       </ul></li>
		  </ul></li>
		  <li class="menu1"><a href=""><strong>Create Albums</strong></a>
		      <ul class="menu2list">
		      <li class="menu2"><a href=""><strong>List Albums</strong></a></li>
		      <li class="menu2"><a href=""><strong>Create New Album</strong></a></li>
			  <li class="menu2"><a href=""><strong>Delete An Album</strong></a></li> 
		      </ul>
		  </li>
		  <li class="menu1"><a href=""><strong>My Friends</strong></a>
		      <ul class="menu2list">
		      <li class="menu2"><a href=""><strong>List Friends</strong></a></li>
		      <li class="menu2"><a href=""><strong>Search Friends</strong></a></li>
			  <li class="menu2"><a href=""><strong>Remove A Friend</strong></a></li>
		      </ul>
		  </li>
		  <li class="menu1"><a href="/photo/"><strong>My Share</strong></a></li>
		  <li class="menu1"><a href=""><strong>Friends' Share</strong></a>
		     <ul class="menu2list">
		      <li class="menu2"><a href="thumbnail.do?dir=/photo/old/"><strong>OLD MEMORY</strong></a></li>
		      <li class="menu2"><a href="thumbnail.do?dir=/photo/family/"><strong>FAMILY ALBUM</strong></a></li>
		      <li class="menu2"><a href="thumbnail.do?dir=/photo/alice/"><strong>ALICE'S PIC</strong></a></li>
		      <li class="menu2"><a href="thumbnail.do?dir=/photo/bob/"><strong>BOB'S PIC</strong></a></li>	
			  <li class="menu2"><a href="thumbnail.do?dir=/photo/carol/"><strong>CAROL'S PIC</strong></a></li>
		      </ul>    
		  </li>
		  <li class="menu1"><a href=""><strong>My Blog</strong></a></li>	
		  </ul>			
		  </div>
		  <div class="rightbar">
		   <ul class="logout">
		    <li> You Signed In As:</li>
			<li class="name">${firstname}&nbsp;&nbsp;${lastname}</li> 
			<li> You Last Login On: </li>
			<li class="time"><fmt:formatDate value="${time}" pattern="yyyy/mm/dd hh:mm a" /></li>
			<li><input type="button" onClick="window.location='/logout.do'" value="Log Out"></input></li>
			</ul>
	  	    </div>	
			<div id="middlebar">
		  <ul class="filelist">
		  <li class="nav"><a href="/"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_star" />My Home</a><% if(folderPathArray.length>1) for(int i=1;i<folderPathArray.length;i++) { currentFolderPath=currentFolderPath+"/"+folderPathArray[i];%>
		  &gt;&gt;<a href="?folderpath=<%= URLEncoder.encode(currentFolderPath) %>"><%= folderPathArray[i] %></a><% } %></li>
		  <li class="desc"><input class="checkbox" id="checkall" type="checkbox"><strong class="label1">Name</strong><strong class="label2">Size</strong><strong class="label3">Modified</strong></li>
		  <% if (!folderPath.equals("home")) { %>
		  <li class="parentfolder"><a href="?folderpath=<%= URLEncoder.encode(folderPath.substring(0,folderPath.lastIndexOf("/"))) %>"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_turn_up" />Parent Folder</a></li><% } %>
		 
		  <li id="newfolderli" style="display:none;"><strong class="label1"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" /><a name="newfolderli"><input id="newfolderinput" type="text" name="newfolder" value="New Folder"></a><input type="button" value="Create" id="newfoldercreate"><input type="button" value="cancel" id="newfoldercancel"></strong></li> 
		  
		  <c:forEach var="row" items="${folderrs.rows}">
		  <li class="detaillist" id="folderlist_${row.folder_name}"><input class="checkbox" name="foldercheckbox" type="checkbox" value="${row.folder_name}"><a href="<c:url value='/index.jsp'><c:param name='folderpath' value='${requestScope.folderpath}/${row.folder_name}'/></c:url>" ><strong class="label1"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" />${row.folder_name}</strong></a>
		  </li>
		  <li class="detaillistrename" id="folderlistrename_${row.folder_name}" style="display:none"><input class="checkbox" name="foldercheckbox" type="checkbox" value="${row.folder_name}"><strong class="label1"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" /><input id="folderinputrename_${row.folder_name}" class="folderinputrename" type="text" value="${row.folder_name}"><input type="button" value="Rename" onClick="renamebutton_click()"><input type="button" value="Cancel" onClick="renamecancel_click()"></strong></a>
		  </li>
		  </c:forEach>
		  <c:forEach var="row" items="${filers.rows}" >
		  <li class="detaillist" id="filelist_${row.file_name}"><input class="checkbox" name="filecheckbox" type="checkbox" value="${row.file_name}"><strong class="label1"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" />${row.file_name}</strong><strong class="label2"><c:choose> <c:when test="${row.file_size/(1024*1024*1024)>1}"><fmt:formatNumber 
     value="${row.file_size/(1024*1024*1024)}" 
     maxFractionDigits="2"/>&nbsp;GB</c:when><c:when test="${row.file_size/(1024*1024)>1}"><fmt:formatNumber value="${row.file_size/(1024*1024)}" maxFractionDigits="2"/>&nbsp;MB</c:when><c:when test="${row.file_size/(1024)>1}"><fmt:formatNumber value="${row.file_size/(1024)}" maxFractionDigits="2"/>&nbsp;KB</c:when><c:otherwise>${row.file_size}&nbsp;bytes</c:otherwise></c:choose></strong><strong class="label3"><fmt:formatDate value="${row.modify_date}" pattern="yyyy/mm/dd hh:mm a"/></strong></li>
	      
		  <li class="detaillistrename" id="filelistrename_${row.file_name}" style="display:none"><input class="checkbox" name="filecheckbox" type="checkbox" value="${row.file_name}"><strong class="label1"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" /><input id="fileinputrename_${row.file_name}" class="fileinputrename" type="text" value="${row.file_name}"><input type="button" value="Rename" onClick="renamebutton_click()"><input type="button" value="Cancel" onClick="renamecancel_click()"></strong><strong class="label2"><c:choose> <c:when test="${row.file_size/(1024*1024*1024)>1}"><fmt:formatNumber 
     value="${row.file_size/(1024*1024*1024)}" 
     maxFractionDigits="2"/>&nbsp;GB</c:when><c:when test="${row.file_size/(1024*1024)>1}"><fmt:formatNumber value="${row.file_size/(1024*1024)}" maxFractionDigits="2"/>&nbsp;MB</c:when><c:when test="${row.file_size/(1024)>1}"><fmt:formatNumber value="${row.file_size/(1024)}" maxFractionDigits="2"/>&nbsp;KB</c:when><c:otherwise>${row.file_size}&nbsp;bytes</c:otherwise></c:choose></strong><strong class="label3"><fmt:formatDate value="${row.modify_date}" pattern="yyyy/mm/dd hh:mm a"/></strong></li>
		  </c:forEach>
		  </ul>
		  </div>
           <div class="leftbar">
		   <ul class="fileactionlist">
		   <li><a id="newfolderaction" href="#newfolderli"><strong class="actionlabel"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_add" />New Folder</strong></a></li>
		  <li><a id="uploadfiles" onClick="upload_click()" href="#"><strong class="actionlabel"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_get_blue" />Upload Files</strong></a></li>
		  <li><a id="uploadfiles" onClick="download_click()" href="#"><strong class="actionlabel"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_put_blue" />Download Files</strong></a></li>
		   <li><a id="renameaction" href="#"><strong class="actionlabel"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_edit_blue" />Rename / Edit</strong></a></li>
		   <li><a id="removeaction" href="#"><strong class="actionlabel"><img src="/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_cross" />Remove / Delete</strong></a></li>
		   </ul> 	
		  </div>
          </div>
</body>
	</html>