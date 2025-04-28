<%@page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="true" isELIgnored="false" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@page import="java.util.GregorianCalendar,java.util.Calendar,java.util.Date,java.sql.Timestamp" %>
<%!
public int nullIntconv(String inv)
{   
    int conv=0;
        
    try{
        conv=Integer.parseInt(inv);
    }
    catch(Exception e)
    {}
    return conv;
}
public String convertInputString(String s){
     if(s!=null)
    {return s.replaceAll("\"","&#034;").replaceAll("'","&#039;").replaceAll("<","&lt;").replaceAll(">","&gt;").replaceAll("\\\\","&#92;");}
	else {return "";}	
} 
%>
<%
 request.setCharacterEncoding("UTF-8");
 response.setContentType("text/html; charset=UTF-8");
 String user = request.getRemoteUser();
 String newTopic=convertInputString(request.getParameter("newtopic"));
 String oldTopic=convertInputString(request.getParameter("oldtopic"));
 String postDate=request.getParameter("postdate");
 String searchByTopic=convertInputString(request.getParameter("searchbytopic"));
 String[] deleteTopics=request.getParameterValues("deletetopic"); 
 
 String[] beginDate=(request.getParameter("begindate")==null)?null:request.getParameter("begindate").split("/");
 String[] endDate=(request.getParameter("enddate")==null)?null:request.getParameter("enddate").split("/");
  Integer bYear=null,bMonth=null,bDay=null,eYear=null,eMonth=null,eDay=null;
  if((beginDate!=null&&beginDate.length==3)&&(endDate!=null&&endDate.length==3)){
  bYear=nullIntconv(beginDate[0]);
  bMonth=nullIntconv(beginDate[1])-1;
  bDay=nullIntconv(beginDate[2]);
  eYear=nullIntconv(endDate[0]);
  eMonth=nullIntconv(endDate[1])-1;
  eDay=nullIntconv(endDate[2]);
  }
 if(deleteTopics!=null&&deleteTopics.length>0) 
 for(int i=0;i<deleteTopics.length;i++){%>
 <c:catch>
 <sql:update dataSource="jdbc/MyWEBDB" >
delete from user_blog  where user_name="<%= user %>" and post_topic="<%= convertInputString(deleteTopics[i]) %>"
</sql:update>
 </c:catch>
 <% }
 int iYear=nullIntconv(request.getParameter("year"));
 int iMonth=nullIntconv(request.getParameter("month"));
 int iDay=nullIntconv(request.getParameter("day"));

 Calendar ca = new GregorianCalendar();
 int iTDay=ca.get(Calendar.DATE);
 int iTYear=ca.get(Calendar.YEAR);
 int iTMonth=ca.get(Calendar.MONTH);

 if(iYear==0)
 {
      iYear=iTYear;
      iMonth=iTMonth;
      iDay=iTDay;
 }
 else if(iDay>new GregorianCalendar(iYear,iMonth,1).getActualMaximum(Calendar.DAY_OF_MONTH))
     {iDay=new GregorianCalendar(iYear,iMonth,1).getActualMaximum(Calendar.DAY_OF_MONTH);}
 
 

 GregorianCalendar cal = new GregorianCalendar (iYear, iMonth, 1); 

 int days=cal.getActualMaximum(Calendar.DAY_OF_MONTH);
 int weekStartDay=cal.get(Calendar.DAY_OF_WEEK);
 
 cal = new GregorianCalendar (iYear, iMonth, days); 
 int iTotalweeks=cal.get(Calendar.WEEK_OF_MONTH);
  
if((newTopic!=null&&!newTopic.equals(""))&&(oldTopic!=null&&!oldTopic.equals(""))&&(postDate!=null&&!postDate.equals(""))){ %>
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB" >
update user_blog set post_topic="<%= newTopic%>",modify_date="<%= new Timestamp(new Date().getTime()) %>" where user_name="<%= user %>" and post_topic="<%= oldTopic %>" and post_date="<%= postDate%>"
</sql:update>
</c:catch>
<c:redirect url="/blog.do">
<c:param name="year" value="<%= Integer.toString(iYear)%>"/>
<c:param name="month" value="<%= Integer.toString(iMonth)%>" />
<c:param name="day" value="<%= Integer.toString(iDay)%>" />
</c:redirect>
<% } if(searchByTopic!=null&&!searchByTopic.equals("")) {%>

<c:catch>
<sql:query var="rs" dataSource="jdbc/MyWEBDB" >
select user_name,post_topic,post_date,modify_date,post_text from user_blog where user_name="<%= user %>" and post_topic like '<%= "%"+searchByTopic +"%" %>' order by post_date
</sql:query>
</c:catch>

<% } else if(bYear==null||bMonth==null||bDay==null||eYear==null||eMonth==null||eDay==null){
bYear=iYear;
bMonth=iMonth;
bDay=iDay;
eYear=iYear;
eMonth=iMonth;
eDay=iDay; %>
<c:catch>
<sql:query var="rs" dataSource="jdbc/MyWEBDB" >
select user_name,post_topic,post_date,modify_date,post_text from user_blog where user_name="<%= user %>" and UNIX_TIMESTAMP(post_date) >= <%= new GregorianCalendar(bYear,bMonth,bDay,0,0,0).getTimeInMillis()/1000%> and UNIX_TIMESTAMP(post_date) < <%= new GregorianCalendar(eYear,eMonth,eDay,23,59,59).getTimeInMillis()/1000%> order by post_date
</sql:query>
</c:catch>

<% } else {%>

<c:catch>
<sql:query var="rs" dataSource="jdbc/MyWEBDB" >
select user_name,post_topic,post_date,modify_date,post_text from user_blog where user_name="<%= user %>" and UNIX_TIMESTAMP(post_date) >= <%= new GregorianCalendar(bYear,bMonth,bDay,0,0,0).getTimeInMillis()/1000%> and UNIX_TIMESTAMP(post_date) < <%= new GregorianCalendar(eYear,eMonth,eDay,23,59,59).getTimeInMillis()/1000%> order by post_date
</sql:query>
</c:catch>
<% } %>

<html>
    <head>
	<script type="text/javascript" src="/oldwebapp/js/jquery-1.4.4.min.js"></script>
	<script type="text/javascript" src="/oldwebapp/js/jquery-impromptu.3.1.min.js"></script>	
<script type="text/javascript">
var  renamerowid="";
var	  rowid="";
var	  renameinputid="";
var	  renamevalueold="";
var   postdatearray=[];
var   postdate="";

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
			 
			 var $el = function (id) {
	return document.getElementById(id);
	}
	
	var rename_click = function()  
{ 
    var inputs = document.getElementsByTagName("input"); //or document.forms[0].elements;   
    var cbs = []; //will contain all checkboxes   
    var checked = []; //will contain all checked checkboxes 
	
    for (var i = 0; i < inputs.length; i++) 
   {   
    if (inputs[i].type == "checkbox") 
	  {   
       cbs.push(inputs[i]);   
       if (inputs[i].checked&&inputs[i].name=="topic_checkbox") 
	    {  
         checked.push(inputs[i]);   
         } 
	  }   
    } 
	if(checked.length==0) 
   {
     var alerttext = "You Did Not Select Any Topic!"; 
	$.prompt(alerttext,{buttons:{OK:"true"}}); 
	// alert("You Did Not Select Any Topic!");  
	}
	else if(checked.length>1) 
	{ 
	var alerttext = "Please Just Select One Topic!"; 
	$.prompt(alerttext,{buttons:{OK:"true"}}); 
	// alert("Please Just Select One Topic!");
	 }
	 else if(checked.length==1)
	 {
	  $el("blogrowid_"+checked[0].value).style.display="none";
	 $el("rename_blogrowid_"+checked[0].value).style.display="table-row";
	  renamerowid="rename_blogrowid_"+checked[0].value;
	  rowid="blogrowid_"+checked[0].value;
	  renameinputid="inputrename_"+checked[0].value;
	  renamevalueold=$el(renameinputid).value;
	  postdate=postdatearray[checked[0].value];
	  checked[0].checked=false;
	      $el(renameinputid).focus();
          var myX = getXYpos($el(renamerowid))["x"];
          var myY = getXYpos($el(renamerowid))["y"];
         window.scrollTo(null,myY);
        //  window.loaction.hash="#"+renamelistid;     
	 }
	 }

var renamebutton_click = function(){
    $el(renamerowid).style.display="none";
	$el(rowid).style.display="table-row";
	var alerttext = "Change old topic: "+renamevalueold+"</br>to new topic: "+$el(renameinputid).value+" ?"; 
	$.prompt(alerttext,{callback:renameconfirm,buttons:{Yes:"true",No:"no"}});
	}
var renameconfirm = function(v,m,f) {
   if(v=="true"){
   var newtopicinput=$el(renameinputid).value;
   var oldtopicinput=renamevalueold;
   var renamepostdate=postdate;
    renamerowid="";
	rowid="";
	renameinputid="";
	renamevalueold="";
	postdate="";
	var renamequery="newtopic="+encodeURIComponent(newtopicinput)+"&oldtopic="+encodeURIComponent(oldtopicinput)+"&postdate="+encodeURI(renamepostdate);
	var querystring=window.location.search;
	if(querystring=="")
	     {
	     var requesturl="blog.do?"+renamequery;
	     }
	      else  
		 {
	      var requesturl="blog.do"+querystring+"&"+renamequery;
	      }
	  window.location=requesturl;
}else {
$el(renameinputid).value=renamevalueold;}} 

var renamecancel_click = function(){
    $el(renamerowid).style.display="none";
	$el(rowid).style.display="table-row";
}

var checkall_click = function()
	{
	 var inputs = document.getElementsByTagName("input");
	 if($el("checkall").checked==true)
	   { 
	     for(var i=0; i<inputs.length; i++)
		   {
		    if(inputs[i].type=="checkbox"&&inputs[i].name=="topic_checkbox")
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

	var delete_click=function(){
	 var inputs = document.getElementsByTagName("input"); //or document.forms[0].elements;   
    var cbs = []; //will contain all checkboxes   
    var checked = []; //will contain all checked checkboxes 
	
    for (var i = 0; i < inputs.length; i++) 
   {   
    if (inputs[i].type == "checkbox") 
	  {   
       cbs.push(inputs[i]);   
       if (inputs[i].checked&&inputs[i].name=="topic_checkbox") 
	    {  
         checked.push(inputs[i]);   
         } 
	  }   
    } 
	if(checked.length==0) 
   {
	var alerttext = "You Did Not Select Any Topic!"; 
	$.prompt(alerttext,{buttons:{OK:"true"}}); 
	}
	else {
	var deletetopics="";
	var deletequery="";
	for(var i=0;i<checked.length;i++){
	deletetopics = deletetopics+$el("inputrename_"+checked[i].value).value+"</br>";
	if(i==0)
	{deletequery = deletequery+"deletetopic="+encodeURIComponent($el("inputrename_"+checked[i].value).value);}
	else{
	deletequery = deletequery+"&"+"deletetopic="+encodeURIComponent($el("inputrename_"+checked[i].value).value);
	}
	}
	var alerttext = "Do You Want to Delete:</br>"+deletetopics;
//	var deleteresponse = confirm("Do You Want to Delete: \n\r"+deletetopics);
	function deleteconfirm(v,m,f){
	if(v=="true"){
	var oldquerystring="<c:url value='/blog.do'>
                   <c:param name='year' value='<%= Integer.toString((iYear)) %>'/>
                   <c:param name='month' value='<%= Integer.toString(iMonth) %>'/>
                   <c:param name='day' value='<%= Integer.toString(iDay) %>'/></c:url>";
	
    window.location=oldquerystring+"&"+deletequery;	
	}else{
	window.location="#";
	}}
	$.prompt(alerttext,{callback:deleteconfirm,buttons:{Delete:"true",Cancel:"no"}});
	}
	}
	
	var search_key = function(){
	var txt = 'Please Type in Search Key Words </br> You Can Use WildCard % For Any Key Words </br> <input type="text" name="searchkey" id="searchkey" value="%" >';
	$.prompt(txt,{callback:searchkeycallback,buttons:{Search:"true",Cancel:"cancel"}});
	
//	var answer=prompt("Please Type in Search Key Words \n\rYou Can Use WildCard \"%\" For Any Key Words","%");
//	var requesturl="blog.do?searchbytopic="+encodeURI(answer);
//	window.location=requesturl;
	}
	var searchkeycallback = function(v,m,f){
	if(v=="true"){
	var requesturl="blog.do?searchbytopic="+encodeURIComponent(f.searchkey);
	window.location=requesturl;}
	else {
	window.location="#";
	}
	}
	
	var search_date = function(){
	var txt= 'Please Type in Search Begin Date </br> For Example 2010/12/31 </br> <input type="text" name="searchbegindate" id="searchbegindate" value="2010/1/1"> </br><input type="text" name="searchenddate" id="searchenddate" value="2010/1/1" >';
	$.prompt(txt,{callback:searchdatecallback,buttons:{Search:"true",Cancel:"cancel"}});
//	var requesturl="blog.do?begindate="+encodeURI(begindate)+"&"+"enddate="+encodeURI(enddate);
//	window.location=requesturl;
	}
	var searchdatecallback = function(v,m,f){
	if(v=="true"){
	var requesturl="blog.do?begindate="+encodeURI(f.searchbegindate)+"&"+"enddate="+encodeURI(f.searchenddate);
	window.location=requesturl;}
	else {
	window.location="#";
	}
	}
	window.onload = function() {
	var pagerealheight=$el("blogtable").clientHeight+150;
	
	$el("page").style.height=(pagerealheight>400)?pagerealheight:400+"px";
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
#calendar {
	position: relative;
	top: 10px;
	margin: 0px;
	padding: 0px;
	width: 200px;
	height: 250px;
}

#calendar_table .empty_day
{
 background-color:#EEEEEE;
}

#day_<%= iDay %> {
    background-color:#AAAAAA;
    font-weight:bold;
    font-size:13px;
}
#calendar_head {
     width:75px;
    text-align:center;
    border:none;
}
#calendar_head strong{
   font-weight:bold;
    font-size:12px;
    white-space:nowrap;
    width:75px;
    text-align:center;
}
.calendar_nav{
   font-weight:bold;
    font-size:14px;
    border:none;
}
.calendar_days td,.calendar_days th {  font-size:11px;}
#calendar_table th,#calendar_table td {
  width:25px;
  height: 25px;
  text-align: center;
  padding:0px;

}

#calendar_table a {
    text-decoration: none;
    color: #000066;
}
#calendar_table a:hover,#calendar_table a:hover strong{
    text-decoration: underline;
    color: #CC6600;
    cursor: pointer;
    font-weight: bold;
}
#blog{
	width: 770px;
	float: right;
	height: auto;
	color: #333333;
	clear: right;
	position: relative;
	top: 10px;
	margin: 0px;
	padding: 0px;
}
#blogtable{
	width: 770px;
	margin: 0px;
	height: auto;
	padding: 0px;
	border: 1px solid #999999;
}

#blogtable a{
	text-decoration: none;
	color: #333333;
}
#blogtable a:hover{
	font-weight: bold;
	color: #CC6600;
	text-decoration: underline;	
	cursor:pointer;
}

#blogtable tr{
	height:25px;
	margin: 0px;
	padding: 0px;
}
#blogtablehead {
	background-color: #bbbbbb;
}
#blogtablehead td{
	border-top-width: 1px;
	border-right-width: 1px;
	border-bottom-width: 1px;
	border-left-width: 1px;
	border-bottom-style: solid;
	border-top-color: #999999;
	border-right-color: #999999;
	border-bottom-color: #999999;
	border-left-color: #999999;
}
#blogtablehead td.label1,#blogtablehead td.label2,
#blogtablehead td.label3,#blogtablehead td.label4,#blogtablehead td.label5{
	font-size: 12px;
}
.blogrow_0{
background-color: #eeeeee;
}
.blogrow_1{
background-color:#dddddd;
}
.blogrow_0 td, .blogrow_1 td{
	border-top-width: 1px;
	border-right-width: 1px;
	border-bottom-width: 1px;
	border-left-width: 1px;
	border-bottom-style: solid;
	border-top-color: #999999;
	border-right-color: #999999;
	border-bottom-color: #999999;
	border-left-color: #999999;
}
#blogtable td.label0{
width:15px;
height:25px;
}

#blogtable td.label1{
	height:25px;
	width:25px;
	margin: 0px;
	
}
#blogtable td.label2{
	height:25px;
	width:400px;
	margin: 0px;
	
}
#blogtable td.label3{
	height:25px;
	width:70px;
	margin: 0px;
	
}
#blogtable td.label4{
	height:25px;
	width:120px;
	margin: 0px;
	
}
#blogtable td.label5{
	height:25px;
	width:120px;
	margin: 0px;
	
}
.blogrow_0 td.label1,.blogrow_0 td.label2,
.blogrow_1 td.label1,.blogrow_1 td.label2{
font-size: 12px;
	font-weight: normal;}

.blogrow_0 td.label3,.blogrow_0 td.label4,.blogrow_0 td.label5,
.blogrow_1 td.label3,.blogrow_1 td.label4,.blogrow_1 td.label5{
	font-size: 10px;
	font-weight: normal;
}
#blogtable .inputrename {
width:250px;
font-size:11px;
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
        <title>My Blog</title>
    </head>
    <body>
	<div id="page">	
    <div id="header">
	<div id="lang">
		  <a onClick="lang_click_en()" href="#"><strong>English</strong></a><strong> / </strong>
		  <a onClick="lang_click_ch()" href="#"><strong>中文</strong></a>
	  </div>
		  <p>&nbsp;</p>
	 </div>
	  <div class="menu">
			<ul class="menu1list">
		  <li class="menu1"><a href="index"><strong>Home</strong></a></li>
		  <li class="menu1"><a href="blog.do"><strong>List Topics</strong></a></li>
		   <li class="menu1"><a href="<c:url value='blogpost.do'><c:param name='newpost' value='true'/></c:url>"><strong>New Topic</strong></a></li>
		  <li class="menu1"><a onClick="rename_click()" href="#"><strong>Edit / Rename</strong></a></li>
		  <li class="menu1"><a onClick="delete_click()" href="#"><strong>Remove / Delete</strong></a></li>
		  <li class="menu1"><a onClick="search_key()" href="#"><strong>Search Topics</strong></a></li>
		  <li class="menu1"><a onClick="search_date()" href="#"><strong>Search By Date</strong></a></li>
		  </ul>			
	  </div>
	  <div id="blog">
	  <table id="blogtable" cellpadding="0" cellspacing="0" border="0">
	  <tr id="blogtablehead">
	  <td class="label0"><input class="checkbox" onClick="checkall_click()" id="checkall" type="checkbox"></td>
	  <td class="label1"><strong>&nbsp;#</strong></td>
	  <td class="label2"><strong >Topic</strong></td>
	  <td class="label3"><strong >Author</strong></td>
	  <td class="label4"><strong >Post Date</strong></td>
	  <td class="label5"><strong >Last Edit</strong></td>
	  </tr>
	  <c:forEach var="row" items="${rs.rows}" varStatus="counter">
	  <tr id="blogrowid_${counter.count}" class="blogrow_${counter.count%2}">
	  <td class="label0"><input class="checkbox" name="topic_checkbox" type="checkbox" value="${counter.count}"></td>
	  <td class="label1" >&nbsp;${counter.count}.</td>
	  <td class="label2"><a href="<c:url value='blogpost.do'><c:param name='posttopic' value='${row.post_topic}'/><c:param name='postdate' value='${row.post_date}'/></c:url>">&bull;&nbsp;${row.post_topic}</a></td>
	  <td class="label3">${row.user_name}</td>
	  <td class="label4"><fmt:formatDate value="${row.post_date}" pattern="yyyy/MM/dd HH:mm a"/></td>
	  <td class="label5"><fmt:formatDate value="${row.modify_date}" pattern="yyyy/MM/dd HH:mm a"/></td>
	  </tr>
	   <tr style="display:none;" id="rename_blogrowid_${counter.count}" class="blogrow_${counter.count%2}">
	  <td class="label0"><input class="checkbox" name="rename_topic_checkbox" type="checkbox" value="${counter.count}"></td> 
	  <td class="label1" >&nbsp;${counter.count}.</td>
	  <td class="label2">&bull;&nbsp;<input id="inputrename_${counter.count}" class="inputrename" type="text" value="${row.post_topic}"><input type="button" value="Rename" onClick="renamebutton_click()"><input type="button" value="Cancel" onClick="renamecancel_click()"></td>
	  <td class="label3">${row.user_name}</td>
	  <td class="label4"><fmt:formatDate value="${row.post_date}" pattern="yyyy/MM/dd HH:mm a"/><script type="text/javascript">postdatearray[${counter.count}]="${row.post_date}";</script></td>
	  <td class="label5"><fmt:formatDate value="${row.modify_date}" pattern="yyyy/MM/dd HH:mm a"/></td>
	  </tr>
	  
	  </c:forEach>
	  </table>
	  </div>
	
    
    <div id="calendar">
        <table id="calendar_table" cellpadding="0" cellspacing="0" border="1">
            <tr>
                 <td  class="calendar_nav">
                     <a href='<c:url value="/blog.do">
                            <c:param name="year" value='<%= Integer.toString((iYear-1)) %>' />
                            <c:param name="month" value='<%= Integer.toString(iMonth) %>' />
                            <c:param name="day" value='<%= Integer.toString(iDay) %>' />
                        </c:url>' ><strong>&lt;&lt;</strong></a> </td>
                 <td class="calendar_nav"><a href='<c:url value="/blog.do">
                  <c:param name="year" value='<%= Integer.toString(((iMonth-1==-1)?iYear-1:iYear)) %>' />
                  <c:param name="month" value='<%= Integer.toString(((iMonth-1==-1)?11:(iMonth-1))) %>' />
                   <c:param name="day" value='<%= Integer.toString(iDay) %>'/></c:url>' ><strong>&lt;</strong></a></td>
                 <td colspan="3" align="center" id="calendar_head"><strong><fmt:formatDate value="<%= new GregorianCalendar(iYear,iMonth,1).getTime() %>" pattern="yyyy / MM" /></strong></</td>
                  <td class="calendar_nav"><a href='<c:url value="/blog.do">
                 <c:param name="year" value='<%= Integer.toString(((iMonth+1==12)?iYear+1:iYear)) %>' />
                 <c:param name="month" value='<%= Integer.toString(((iMonth+1==12)?0:(iMonth+1))) %>' />
                  <c:param name="day" value='<%= Integer.toString(iDay) %>' /></c:url>' ><strong>&gt;</strong></a></td>
                  <td  class="calendar_nav"><a href='<c:url value="/blog.do">
                   <c:param name="year" value='<%= Integer.toString((iYear+1)) %>' />
                   <c:param name="month" value='<%= Integer.toString(iMonth) %>' />
                   <c:param name="day" value='<%= Integer.toString(iDay) %>' /></c:url>' ><strong>&gt;&gt;</strong></a> </td>
                </tr>
        
     
        <tr class="calendar_days" >
          <th>Sun</th>
          <th>Mon</th>
          <th>Tue</th>
          <th>Wed</th>
          <th>Thu</th>
          <th>Fri</th>
          <th>Sat</th>
        </tr>
        <%
        int cnt =1;
        for(int i=1;i<=iTotalweeks;i++)
        {
        %>
        <tr class="calendar_days">
          <% 
            for(int j=1;j<=7;j++)
            {
                if(cnt<weekStartDay || (cnt-weekStartDay+1)>days)
                {
                 %>
                <td align="center" class="empty_day">&nbsp;</td>
               <% 
                }
                else
                {
                 %>
                 <td align="center" id="day_<%=(cnt-weekStartDay+1)%>"><a href='<c:url value="/blog.do">
                <c:param name="year" value='<%= Integer.toString(iYear) %>'/>
                <c:param name="month" value='<%= Integer.toString(iMonth) %>'/>
                <c:param name="day" value='<%=(cnt-weekStartDay+1)+""%>'/></c:url>'><%=(cnt-weekStartDay+1)%></a></td>
               <% 
                }
                cnt++;
              }
            %>
        </tr>
        <% 
        }
        %>
    </table>
    </div>
	
	</div>
       
    </body>
</html>
