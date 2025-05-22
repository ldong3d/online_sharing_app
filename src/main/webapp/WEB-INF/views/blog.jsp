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

 <link rel="stylesheet" href="/oldwebapp/css/blog.css"  type="text/css"/>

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
                 <td align="center" id="day_<%=(cnt-weekStartDay+1)==iDay?"today":(cnt-weekStartDay+1)%>"><a href='<c:url value="/blog.do">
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
