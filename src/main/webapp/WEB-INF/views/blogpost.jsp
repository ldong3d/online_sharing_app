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
 <c:redirect url="/blog.do">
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
	 <script src="/oldwebapp/js/googiespell/AJS.js" type="text/javascript"></script>
<script type="text/javascript" src="/oldwebapp/js/googiespell/googiespell.js"></script>
<script type="text/javascript" src="/oldwebapp/js/googiespell/cookiesupport.js"></script>
<script type="text/javascript" src="/oldwebapp/js/jquery-1.4.4.min.js"></script>
<script type="text/javascript" src="/oldwebapp/js/jquery-impromptu.3.1.min.js"></script>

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

 <link rel="stylesheet" href="/oldwebapp/css/blogpost.css"  type="text/css"/>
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
		  <li class="menu1"><a href="index"><strong>Home</strong></a></li>
		  <li class="menu1"><a href="blog.do"><strong>List Topics</strong></a></li>
		   <li class="menu1"><a href="<c:url value='blogpost.do'><c:param name='newpost' value='true'/></c:url>"><strong>New Topic</strong></a></li>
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
	  <form method="post" action="<c:url value='blogpost.do'><c:param name='newpost' value='true' /></c:url>">
	  <tr><td class="postlabel1">Title:&nbsp;&nbsp;</td><td class="postlabel2"><input type="text" class="inputtitle" name="title"></td></tr>
	  <tr><td align="right" colspan="2" class="posttext"><textarea id="newposttextarea" name="posttext" class="posttextarea"></textarea></td></tr>
	  <script type="text/javascript"> 
        var googie0 = new GoogieSpell("images/googiespell/", "googiespell.do?lang=");
        googie0.decorateTextarea("newposttextarea");
    </script> 
	  <tr><td colspan="2"><input type="submit" value="SUBMIT"><input type="button" onClick='window.location="<c:url value='blog.do'></c:url>"' value="CANCEL"></td></tr>
	  </form>
	  <% } else if(editPost!=null&&editPost.equals("true")){%>
	   <form method="post" action="<c:url value='blogpost.do'><c:param name='editpost' value='true'/>
	   <c:param name='posttopic' value='<%= postTopic %>'/>
	   <c:param name='postdate' value='<%= postDate%>'/></c:url>">
	  <tr><td class="postlabel1">Title:&nbsp;&nbsp;</td><td class="postlabel2"><input type="text" class="inputtitle" name="title" value="<%= postTopic %>"></td></tr>
	  <tr><td class="postlabel1">Post Date:&nbsp;&nbsp;</td><td class="postlabel2"><fmt:formatDate value="<%= Timestamp.valueOf(postDate)%>" pattern="yyyy/MM/dd HH:mm a"/></td></tr>
	  <tr><td class="postlabel1">Last Modify Date:&nbsp;&nbsp;</td><td class="postlabel2"><fmt:formatDate value="${rs.rows[0].modify_date}" pattern="yyyy/MM/dd HH:mm a"/></td></tr>
	  <tr><td align="right" colspan="2" class="posttext"><textarea id="editposttextarea" name="posttext" class="posttextarea">${rs.rows[0].post_text}</textarea></td></tr>
	  <script type="text/javascript"> 
        var googie1 = new GoogieSpell("images/googiespell/", "googiespell.do?lang=");
        googie1.decorateTextarea("editposttextarea");
    </script> 
	  <tr><td colspan="2"><input type="submit" value="SUBMIT"><input type="button" onClick='window.location="<c:url value='blogpost.do'>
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
