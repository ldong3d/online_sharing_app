<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN" "http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd">
<%@page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="true" isELIgnored="false" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@page import="java.util.GregorianCalendar,java.util.Calendar,java.util.Date,java.sql.Timestamp" %>
<%! public String convertInputString(String s){
     if(s!=null)
    {return s.replaceAll("\"","&#034;").replaceAll("'","&#039;").replaceAll("<","&lt;").replaceAll(">","&gt;").replaceAll("\\\\", "&#92;");}
	else {return "";}
	
} %>
<%
 request.setCharacterEncoding("UTF-8");
 response.setContentType("text/html; charset=UTF-8");
 String user = request.getRemoteUser();
 String newPost=request.getParameter("newpost");
 String postTopic=convertInputString(request.getParameter("posttopic"));
 String postDate=request.getParameter("postdate");
 String editPost=request.getParameter("editpost");
 String deletePost=request.getParameter("deletepost");
 String postText="";
 if(deletePost!=null&&deletePost.equals("true")){%>
 <c:catch>
 <sql:update dataSource="jdbc/MyWEBDB" >
delete from user_blog where user_name="<%= user %>" and post_topic="<%= postTopic%>" and post_date="<%= postDate%>"
</sql:update>
 </c:catch>
 <c:redirect url="/blog.do">
 </c:redirect>
 
 <% }else if(newPost!=null&&newPost.equals("true")&&request.getMethod().equals("POST")) {
 postDate=new Timestamp(new Date().getTime()).toString();
 postTopic=convertInputString(request.getParameter("title"));
 postText = convertInputString(request.getParameter("posttext")); 
 %>
 <c:catch>
 <sql:update dataSource="jdbc/MyWEBDB" >
insert into user_blog(user_name,post_topic,post_date,modify_date,post_text) values("<%= user %>","<%= postTopic %>","<%= postDate%>","<%= postDate%>","<%= postText %>")
</sql:update>
 </c:catch>
 <c:redirect url="/blogpost.do">
 <c:param name="posttopic" value="<%= postTopic %>" />
 <c:param name="postdate" value="<%= postDate %>" />
 </c:redirect>
 
<% } else if(editPost!=null&&editPost.equals("true")&&request.getMethod().equals("POST")){
String modifyDate = new Timestamp(new Date().getTime()).toString();
String oldTopic = postTopic;
postTopic = convertInputString(request.getParameter("title"));
postText = convertInputString(request.getParameter("posttext"));%>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
update user_blog set post_topic="<%=postTopic %>", modify_date="<%= modifyDate%>",post_text="<%= postText %>" where user_name="<%= user %>" and post_topic="<%= oldTopic%>" and post_date="<%= postDate%>"
</sql:update>
</c:catch>
<c:redirect url="/blogpost.do">
 <c:param name="posttopic" value="<%= postTopic%>" />
 <c:param name="postdate" value="<%= postDate %>" />
</c:redirect>

<% } else if(newPost==null||!newPost.equals("true")) {%>
<c:catch>
<sql:query var="rs" dataSource="jdbc/MyWEBDB" >
select modify_date,post_text from user_blog where user_name="<%= user %>" and post_topic="<%= postTopic%>" and post_date="<%= postDate%>"
</sql:query>
</c:catch>
<% } %>

 <html>
    <head>
	 <script src="js/googiespell/AJS.js" type="text/javascript"></script>
<script type="text/javascript" src="js/googiespell/googiespell.js"></script>
<script type="text/javascript" src="js/googiespell/cookiesupport.js"></script>
<script type="text/javascript" src="/js/jquery-1.4.4.min.js"></script>
<script type="text/javascript" src="/js/jquery-impromptu.3.1.min.js"></script>

	<script type="text/javascript">
	var delete_click = function(){
	var alerttext= "Do You Want to Delete This Post?";
	//var deleteresponse=confirm("Do You Want to Delete This Post?");
	function deleteconfirm(v,m,f){
	if(v=="true"){
	window.location="<c:url value='/blogpost.do'><c:param name='deletepost' value='true'/><c:param name='posttopic' value='<%= postTopic%>'/><c:param name='postdate' value='<%= postDate %>'/></c:url>";
	}
	else {
	window.location="#";
	}
	}
	$.prompt(alerttext,{callback:deleteconfirm,buttons:{Delete:"true",Cancel:"no"}});
	}
</script>

	<style type="text/css">
body
{
    margin-left: 10px;
	margin-right: 10px;
	position:relative;
	z-index:1;
	background-color: #ffffff;
 font-family:"Times New Roman", Times, serif;
 font-size:12px;
}

#page {
	width:1000px;
	margin: 0 auto;
	background-color: #f8ffff;
	color:white;
	border: 2px solid #999999;
	display: block;
}
#header{
	text-align:center;
	vertical-align: middle;
	padding: 0px;
	margin: 0px;
	height: 30px;
	border: 1px none #666666;
}
#header p {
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
#post{
	
	color: #333333;
	font-weight: normal;
	height: auto;
	width: 800px;
	padding: 0px;
	margin-top: 0px;
	margin-right: 100px;
	margin-bottom: 0px;
	margin-left: 100px;
}
#posttable{
	
	height: auto;
	width: 800px;
	margin-top: 20px;
	margin-right: 0px;
	margin-bottom: 0px;
	margin-left: 0px;
	border: 1px solid #CCCCCC;
}
#posttable td{
	border-top-width: 1px;
	border-top-style: solid;
	border-top-color: #CCCCCC;
	border-right-color: #CCCCCC;
	border-bottom-color: #CCCCCC;
	border-left-color: #CCCCCC;
	
}
#posttable .postlabel1{
	height: 25px;
	width: 150px;
	text-align: right;
	font-weight: bold;
}
#posttable .postlabel2{
	height: 25px;
	width: 650px;
}
#posttable .inputtitle{
	width: 650px;
	font-size: 12px;
	font-weight: normal;
	font-family:"Times New Roman", Times, serif;
}
#posttable .posttext{
	margin: 0px;
	line-height: 13px;
    font-size: 13px;
    padding: 2px;
    font-family: sans-serif;
	height: 500px;
	width: 800px;
	vertical-align: top;
}
#posttable .posttextarea{
	height: 500px;
	width: 800px;
	margin: 0px;
	line-height: 13px;
    font-size: 13px;
    padding: 2px;
    font-family: sans-serif;
	background-color: #ffffff;
}
#posttable .posttextareareadonly{
	height: 500px;
	width: 800px;
	margin: 0px;
        line-height: 13px;
    font-size: 13px;
    padding: 2px;
    font-family: sans-serif;
	background-color: #f8ffff;
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: none;
	border-left-style: none;
}
/* begin style setting for googiespell */
.googie_window {
  font-size: 0.9em;
  font-family: sans-serif;
  text-align: left;
  border: 1px solid #555;
  background-color: #ecefff;
  margin: 0;
  position: absolute;
  visibility: hidden;
  z-index: 300;
  padding: 1px;
  width: 175px;
}

.googie_list {
  margin: 0;
  padding: 0;
}

.googie_list td {
  padding: 1px 0 1px 0;
  cursor: pointer;
  list-style-type: none;
  color: #000;
}

.googie_list_onhover {
  background-color: #FBEC72;
}

.googie_list_onout {
  background-color: #ecefff;
}

.googie_list_selected {
  background-color: #ccc;
}

.googie_list_revert {
  color: #b91479;
}

.googie_list_close {
  color: #b91414;
}

.googie_link {
  color: #b91414;
  text-decoration: underline;
  cursor: pointer;
}

.googie_check_spelling_link {
  color: #0049B7;
  text-decoration: underline;
  cursor: pointer;
}

.googie_no_style {
  text-decoration: none;
}

.googie_resume_editing {
  color: green;
  text-decoration: underline;
  cursor: pointer;
}

.googie_check_spelling_ok {
  color: white;
  background-color: green;
  padding-left: 2px;
  padding-right: 2px;
  cursor: pointer;
}

.googie_lang_3d_click img {
  vertical-align: middle;
  border-top: 1px solid #555;
  border-left: 1px solid #555;
  border-right: 1px solid #b1b1b1;
  border-bottom: 1px solid #b1b1b1;
}

.googie_lang_3d_on img {
  vertical-align: middle;
  border-top: 1px solid #b1b1b1;
  border-left: 1px solid #b1b1b1;
  border-right: 1px solid #555;
  border-bottom: 1px solid #555;
}
/* begin style setting for jquery prompt */
.jqifade{
	position: absolute;
	background-color: #aaaaaa;
}
div.jqi{
	width: 400px;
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
    </style>

        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <title>My Blog Post</title>
		
    </head>
    <body>
	<div id="page">	
    <div id="header">
	<div id="lang">
		  <a onclick="lang_click_en()" href="#"><strong>English</strong></a><strong> / </strong>
		  <a onclick="lang_click_ch()" href="#"><strong>中文</strong></a>
	  </div>
		  <p>&nbsp;</p>
	 </div>
	  <div class="menu">
			<ul class="menu1list">
		  <li class="menu1"><a href="/"><strong>Home</strong></a></li>
		  <li class="menu1"><a href="/blog.do"><strong>List Topics</strong></a></li>
		   <li class="menu1"><a href="<c:url value='/blogpost.do'><c:param name='newpost' value='true'/></c:url>"><strong>New Topic</strong></a></li>
		  <li class="menu1"><a <% if(newPost==null||!newPost.equals("true")){%>href="<c:url value='/blogpost.do'><c:param name='editpost' value='true'/>
		  <c:param name='posttopic' value='<%= postTopic%>'/>
		  <c:param name='postdate' value='<%= postDate%>'/>
		  </c:url>"<%}else {%> href="#" <%}%>><strong>Edit / Rename</strong></a></li>
		  <li class="menu1"><a onclick="delete_click()" href="#"><strong>Remove / Delete</strong></a></li>
		  <li class="menu1"><a onclick="search_key()" href="#"><strong>Search Topics</strong></a></li>
		  <li class="menu1"><a onclick="search_date()" href="#"><strong>Search By Date</strong></a></li>
		  </ul>			
	  </div>
	  <div id="post">
	  <table id="posttable" cellpadding="0" cellspacing="0">
	  <tr><td class="postlabel1">Author:&nbsp;&nbsp;</td><td class="postlabel2"><%=user%></td></tr>
	  <% if(newPost!=null&&newPost.equals("true")){ %>
	  <form method="post" action="<c:url value='/blogpost.do'><c:param name='newpost' value='true' /></c:url>">
	  <tr><td class="postlabel1">Title:&nbsp;&nbsp;</td><td class="postlabel2"><input type="text" class="inputtitle" name="title"></td></tr>
	  <tr><td align="right" colspan="2" class="posttext"><textarea id="newposttextarea" name="posttext" class="posttextarea"></textarea></td></tr>
	  <script type="text/javascript"> 
        var googie0 = new GoogieSpell("images/googiespell/", "http://"+window.location.hostname+"/googiespell.do?lang=");
        googie0.decorateTextarea("newposttextarea");
    </script> 
	  <tr><td colspan="2"><input type="submit" value="SUBMIT"><input type="button" onClick="window.location='/blog.do'" value="CANCEL"></td></tr>
	  </form>
	  <% } else if(editPost!=null&&editPost.equals("true")){%>
	   <form method="post" action="<c:url value='/blogpost.do'><c:param name='editpost' value='true'/>
	   <c:param name='posttopic' value='<%= postTopic %>'/>
	   <c:param name='postdate' value='<%= postDate%>'/></c:url>">
	  <tr><td class="postlabel1">Title:&nbsp;&nbsp;</td><td class="postlabel2"><input type="text" class="inputtitle" name="title" value="<%= postTopic %>"></td></tr>
	  <tr><td class="postlabel1">Post Date:&nbsp;&nbsp;</td><td class="postlabel2"><fmt:formatDate value="<%= Timestamp.valueOf(postDate)%>" pattern="yyyy/MM/dd HH:mm a"/></td></tr>
	  <tr><td class="postlabel1">Last Modify Date:&nbsp;&nbsp;</td><td class="postlabel2"><fmt:formatDate value="${rs.rows[0].modify_date}" pattern="yyyy/MM/dd HH:mm a"/></td></tr>
	  <tr><td align="right" colspan="2" class="posttext"><textarea id="editposttextarea" name="posttext" class="posttextarea">${rs.rows[0].post_text}</textarea></td></tr>
	  <script type="text/javascript"> 
        var googie1 = new GoogieSpell("images/googiespell/", "http://"+window.location.hostname+"/googiespell.do?lang=");
        googie1.decorateTextarea("editposttextarea");
    </script> 
	  <tr><td colspan="2"><input type="submit" value="SUBMIT"><input type="button" onClick='window.location="<c:url value='/blogpost.do'>
	   <c:param name='posttopic' value='<%= postTopic %>'/>
	   <c:param name='postdate' value='<%= postDate%>'/></c:url>"' value="CANCEL"></td></tr>
	  </form>
	  <% } else { %>
	  <tr><td class="postlabel1">Title:&nbsp;&nbsp;</td><td class="postlabel2"><%= postTopic %></td></tr>
	   <tr><td class="postlabel1">Post Date:&nbsp;&nbsp;</td><td class="postlabel2"><fmt:formatDate value="<%= Timestamp.valueOf(postDate)%>" pattern="yyyy/MM/dd HH:mm a"/></td></tr>
	  <tr><td class="postlabel1">Last Modify Date:&nbsp;&nbsp;</td><td class="postlabel2"><fmt:formatDate value="${rs.rows[0].modify_date}" pattern="yyyy/MM/dd HH:mm a"/></td></tr>
	  <tr><td colspan="2" class="posttext"><textarea class="posttextareareadonly" readonly="readonly">${rs.rows[0].post_text}</textarea></td></tr>
	  <% } %>
	  </table>
	  </div>
      </div>
     </body>
</html>
