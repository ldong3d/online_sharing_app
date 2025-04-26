<%@ page session="true" isELIgnored="false" pageEncoding="UTF-8"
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
System.out.println(folderPath + ":" + newFolder);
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
String string58="";

if(lang.equals("ch")){
string1="主页";
string2=" 上传文件";
string3=" 新建文件夹";
string4=" 下载文件";
string5=" 修改文件名";
string6=" 删除文档";
string7=" 浏览图片";
string8="我的家";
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
string58="管理帐户";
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
string52="Back To Main Menu";
string53="Pic";
string54=",Of Total";
string55="Pics";
string56="PREVIOUS";
string57="NEXT";
string58="Manage Account";
}
%>
<%! String folderList = ""; 
   public void createFolderList(String fp, String fn, ArrayList<Map<String,String>> rs,String folderPath){
	   ArrayList<Map<String,String>> childFolders = new ArrayList<Map<String,String>>();
	   childFolders=getChildFolders(fp,fn,rs);
       if(childFolders!=null&&childFolders.size()>0)
	   for(int i=0;i<childFolders.size();i++){
	   String folder_path = childFolders.get(i).get("folder_path");
	   String folder_name = childFolders.get(i).get("folder_name");
	   folderList=folderList+"<ul><li "+((folderPath.indexOf(folder_path+"/"+folder_name)==0)?"":"class='closed'")+"><span class='folder'><a onclick='selectfolder(\\\""+folder_path+"/"+folder_name+"\\\")' id='foldertree_"+folder_path+"/"+folder_name+"'>"+folder_name+"</a></span>";
	   createFolderList(folder_path,folder_name,rs,folderPath);
	   }
	   else{
	   folderList=folderList+"</li>";
	   }
	   folderList=folderList+"</ul>";

}
public ArrayList<Map<String,String>> getChildFolders(String fp,String fn, ArrayList<Map<String,String>> rs){
ArrayList<Map<String,String>> childFolders = new ArrayList<Map<String,String>>();
if(rs!=null&&rs.size()>0)
for(int i=0;i<rs.size();i++){ 
if(((Map<String,String>)rs.get(i)).get("folder_path").equals((fp=="")?fn:(fp+"/"+fn))){
childFolders.add((Map<String,String>)rs.get(i));
}
}

System.out.println(childFolders.toString());
return childFolders;
}
%>
<c:catch>
<sql:query var="folderlistresult" dataSource="jdbc/MyWEBDB" >
select folder_path,folder_name from user_folder where user_name="<%= user %>"
</sql:query>

<% Map<String,String>[] resultMap=((javax.servlet.jsp.jstl.sql.Result)pageContext.getAttribute("folderlistresult")).getRows();
   ArrayList<Map<String,String>> resultArrayList=new ArrayList<Map<String,String>>();
   if(resultMap!=null&&resultMap.length>0)
   for(int i=0;i<resultMap.length;i++){
   resultArrayList.add(resultMap[i]);
   }
   folderList="<ul class='filetree' id='home'><li><span class='folder'><a onClick='selectfolder(\\\"home\\\")' id='foldertree_home'>Home</a></span>";
   createFolderList("","home",resultArrayList,folderPath);
   System.out.println(folderList);
   %>
</c:catch>
<c:if test='<%= !newFolder.equals("")%>' >
<c:catch>
<sql:update dataSource="jdbc/MyWEBDB">
insert into user_folder(user_name,folder_path,folder_name,modify_date) values("<%= user %>","<%= folderPath %>","<%= newFolder%>","<%= new Timestamp(new Date().getTime()) %>")
</sql:update>
</c:catch>
<c:redirect url="/index" >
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
<c:catch>
<sql:query var="folderrs" dataSource="jdbc/MyWEBDB" >
select folder_name,folder_share,modify_date from user_folder where user_name="<%= user %>" and folder_path="<%= folderPath %>" order by folder_name
</sql:query>

<sql:query var="filers" dataSource="jdbc/MyWEBDB" >
select file_name,file_size,modify_date,file_share from user_file where user_name="<%= user %>" and folder_path="<%= folderPath %>" order by file_name
</sql:query>
</c:catch>

<html>
	<head>
	<script type="text/javascript" src="/oldwebapp/js/jquery-1.4.4.min.js"></script>
	<script type="text/javascript" src="/oldwebapp/js/jquery-impromptu.3.1.min.js"></script>
	<script type="text/javascript" src="/oldwebapp/js/jquery.treeview.js"></script>
	<script type='text/javascript'>
	
	var renamelistid="";
	var listid="";
	var renameinputid="";
	var renamevalueold="";
	var renametype="";
	var treeviewfolderoldid="";
	var treeviewfoldernewid="";
	var movequerystring="";
	var movedestfolder="";
    var copyquerystring="";
    var sharequerystring="";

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
            window.location="<c:url value='/index'><c:param name='folderpath' value='<%= folderPath %>'/><c:param name='lang' value='en'/></c:url>";
        }

        var lang_click_ch=function() {
            window.location="<c:url value='/index'><c:param name='folderpath' value='<%= folderPath %>'/><c:param name='lang' value='ch'/></c:url>";
        }

      	
	var $el = function (id) {
	return document.getElementById(id);
	}
	var newfoldercreate_click=function(){
	var folderinput=$el("newfolderinput");
	var folderinputtext=encodeURI(folderinput.value);
	//folderinputtext=folderinputtext.replace("+","%2B");
	//folderinputtext=folderinputtext.replace("/", "%2F");
	var querystring=window.location.search;
	if(querystring==""){
	var requesturl="index?newfolder="+folderinputtext;
	}
	else {
	var requesturl=querystring+"&newfolder="+folderinputtext;
	}
	$el("newfolderli").style.display="none";
	window.location=requesturl;
	}
	
	var newfolderaction_click = function(){
	$el("newfolderli").style.display="block";   
            }
	
	var newfoldercancel_click = function(){
	$el("newfolderli").style.display="none";
	}
	
	var removeaction_click = function() 
{
	var inputs = document.getElementsByTagName("input"); //or document.forms[0].elements;   
    var cbs = []; //will contain all checkboxes   
    var folderchecked = []; //will contain all checked folder checkboxes 
	var filechecked = []; //will contain all checked file checkboxes
        var deletefolders="";
        var deletefiles="";
	
    for (var i = 0; i < inputs.length; i++) 
   {   
    if (inputs[i].type == "checkbox") 
	  {   
       cbs.push(inputs[i]);   
       if (inputs[i].checked&&inputs[i].name=="foldercheckbox") 
	    {  
         folderchecked.push(inputs[i]);
         deletefolders=deletefolders+"</br>"+"<%= string36 %>"+": "+inputs[i].value;
         } 
	   else if(inputs[i].checked&&inputs[i].name=="filecheckbox") 
	    {
	   filechecked.push(inputs[i]);
           deletefiles=deletefiles+"</br>"+"<%= string37 %>"+": "+inputs[i].value;
	     } 
	  }   
    } 
	if(folderchecked.length==0&&filechecked.length==0) 
   {
     var alerttext = "<%= string23 %>";
	 $.prompt(alerttext);
	// alert("You Did Not Select Any Folder or File!");  
	}
	else 
	{  
//	var removeresponse=confirm("Do You Want to Delete Selected?");
   
	
	 
	 function removeconfirm(v,m,f){
	if(v=="true")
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
	      var requesturl="/remove.do?folderpath="+encodeURIComponent("<%= folderPath %>");
	      }
	  window.location=requesturl+removefolders+removefiles;
	   } 
	  }
           var alerttext = "<%= string24 %>"+deletefolders+deletefiles;
	   $.prompt(alerttext,{callback:removeconfirm,buttons:{<%= string31 %>:"true",<%= string30 %>:"no"}});
	  }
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
   var alerttext = "<%= string23 %>";
   $.prompt(alerttext);
//	alert("You Did Not Select Any Folder or File!");  
	}
	else if((folderchecked.length+filechecked.length)>1) 
	{ 
	alerttext = "<%= string32 %>";
	$.prompt(alerttext);
//	 alert("Please Just Select One!");
	 }
	 else if(folderchecked.length==1)
	 {
	  $el("folderlist_"+folderchecked[0].value).style.display="none";
	 $el("folderlistrename_"+folderchecked[0].value).style.display="block";
	  renamelistid="folderlistrename_"+folderchecked[0].value;
	  listid="folderlist_"+folderchecked[0].value;
	  renameinputid="folderinputrename_"+folderchecked[0].value;
	  renamevalueold=folderchecked[0].value;
	  folderchecked[0].checked=false;
	  renametype="folder";
          $el(renameinputid).focus();
          var myX = getXYpos($el(renamelistid))["x"];
          var myY = getXYpos($el(renamelistid))["y"];
         window.scrollTo(null,myY);
        //  window.loaction.hash="#"+renamelistid;
          
	 }
	 else if(filechecked.length==1)
	 {
	   $el("filelist_"+filechecked[0].value).style.display="none";
	   $el("filelistrename_"+filechecked[0].value).style.display="block";
	   renamelistid="filelistrename_"+filechecked[0].value;
	  listid="filelist_"+filechecked[0].value;
	  renameinputid="fileinputrename_"+filechecked[0].value;
	  renamevalueold=filechecked[0].value;
	   filechecked[0].checked=false;
	   renametype="file";
           $el(renameinputid).focus();
          var myX = getXYpos($el(renamelistid))["x"];
          var myY = getXYpos($el(renamelistid))["y"];
         window.scrollTo(null,myY);
        //  window.loaction.hash="#"+renamelistid;
          
	 }

}

  var renamebutton_click = function()
 {
   $el(renamelistid).style.display="none";
   $el(listid).style.display="block";
   var alerttext = "<%= string26 %>"+ renamevalueold +"<%= string27 %>"+$el(renameinputid).value +" ?";
   
 //  alert("new name is: "+$el(renameinputid).value+"\n\rold name is: "+renamevalueold);
   function renameconfirmed(v,m,f){
   if(v=="true") {
   var newnameinput=$el(renameinputid).value;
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
  else{$el(renameinputid).value= renamevalueold;}
  }
  $.prompt(alerttext,{callback:renameconfirmed,buttons:{<%= string33 %>:"true",<%= string30 %>:"no"}});
  }
  
   var renamecancel_click = function()
   {
     $el(renamelistid).style.display="none";
   $el(listid).style.display="block";
    renamelistid="";
	listid="";
	renameinputid="";
	renamevalueold="";
   }
   
   var upload_click = function()
   { 
	//   window.open("<c:url value='/upload.do'><c:param name='folderpath' value='${requestScope.folderpath}'/></c:url>","UploadFiles","width=800,height=800,resizeable=0,menubar=0,directories=0,scrollbars=0,location=0,toolbar=0,status=0");  
	  window.open("<c:url value='/flex/Upload.html'></c:url>","UploadFiles","width=800,height=800,resizeable=0,menubar=0,directories=0,scrollbars=0,location=0,toolbar=0,status=0"); 
	/*   var embededflex_upload="<object classid='clsid:d27cdb6e-ae6d-11cf-96b8-444553540000' width='610' height='680'>"+
		"<param name='movie' value='/flex/Upload.swf'>"+"<!--[if !IE]>--><object type='application/x-shockwave-flash' data='/flex/Upload.swf'"+
	    	"width='610' height='680' /><!--<![endif]--></object>";
		$.prompt(embededflex_upload,{buttons:{},top:0}); */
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
   var requesturl="<c:url value='/download.do'><c:param name='folderpath' value='${requestScope.folderpath}'/></c:url>";
    for(var i=0;i<filechecked.length;i++)
	{ requesturl=requesturl+"&file="+encodeURI(filechecked[i].value);}
        for(var i=0;i<folderchecked.length;i++)
	{ requesturl=requesturl+"&folder="+encodeURI(folderchecked[i].value);}
   window.location=requesturl; //window.open(requesturl,"Download_Files","width=500,height=500,resizeable=0,menubar=0,directories=0,scrollbars=0,location=0,toolbar=0,status=0");  
    
    }
   }
   var viewthumbnail_click = function(){
   window.location="<c:url value='viewthumbnail.do'><c:param name='folderpath' value='<%=folderPath %>'/></c:url>";
   }
	
	window.onload = function() {
	$el("newfoldercreate").onclick=newfoldercreate_click;
	$el("newfolderaction").onclick=newfolderaction_click;
	$el("newfoldercancel").onclick=newfoldercancel_click;
	// $el("removeaction").onclick=removeaction_click;
	$el("checkall").onclick=checkall_click;
	//$el("renameaction").onclick=rename_click;
	var pagerealheight=$el("middlebar").clientHeight+250;
	$el("page").style.height=pagerealheight+"px";
	}
	
	function selectfolder(folderselected){
	movedestfolder=folderselected;
	treeviewfoldernewid="foldertree_"+folderselected;
	if(treeviewfolderoldid!="")
	{$el(treeviewfolderoldid).style.border="none";
	 $el(treeviewfolderoldid).style.backgroundColor = "white";
	}
	$el(treeviewfoldernewid).style.border="1px solid #999999";
	$el(treeviewfoldernewid).style.backgroundColor="#dddddd";
	treeviewfolderoldid=treeviewfoldernewid;
	}
	
	var move_click = function(){
	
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
   var alerttext = "<%= string23 %>";
   $.prompt(alerttext);
//	alert("You Did Not Select Any Folder or File!");  
	}
	else if((folderchecked.length+filechecked.length)>0) 
	{ 
	  movequerystring="http://"+window.location.host+"/move.do?folderpath="+encodeURIComponent("<%= folderPath %>");
	  for(var i=0;i<folderchecked.length;i++){
	   movequerystring=movequerystring+"&movefolder="+encodeURIComponent(folderchecked[i].value);
	                                        }
	  for(var i=0;i<filechecked.length;i++){
	  movequerystring=movequerystring+"&movefile="+encodeURIComponent(filechecked[i].value);
	                                        }
	var navfolder = "<div id='treeviewheader'><table cellpadding='1' cellspacing='1' border='0'><tr><td><img src='/oldwebapp/images/icon/icon_spacer.gif' alt='' border='0' class='icons s_folder_go_blue' />&nbsp;"+"<%= string21 %>"+":</td></tr><tr><td>"+"<%= string35 %>"+"</td></tr></table></div><div id='treeviewfolderlist'>"+"<%= folderList %>"+"</div>";
	
	function showtreeview(){
	 $("#home").treeview();
	 }
	 
	 function moveconfirm(v,m,f){
	 if(v=="true") { if(movedestfolder==""){
	                     var alerttext="<%= string35 %>";
						 $.prompt(alerttext,{submit:move_click});
	                                            }
					 else {movequerystring=movequerystring+"&destfolder="+encodeURIComponent(movedestfolder);
					       movedestfolder="";
					       var moverequest = new XMLHttpRequest();
						   function moveresponse(){
						   if (moverequest.readyState == 4) {
                           var textout = moverequest.responseText;
						   function refreshpage(){window.location.reload(true);}
						   $.prompt(textout,{submit:refreshpage});
						                                    }
						                          }
						   moverequest.open("GET",movequerystring,true);
						   moverequest.setRequestHeader("Content-Type", "text/plain;charset=UTF-8");
						   moverequest.onreadystatechange = moveresponse;
						   moverequest.send(null);
					      }
	                }
	 else {
	       movedestfolder="";
	      }
	                            }
	 $.prompt(navfolder,{loaded:showtreeview,callback:moveconfirm,buttons:{<%= string34 %>:"true",<%= string30 %>:"no"}});
	}}

        var copy_click = function(){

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
   var alerttext = "<%= string23 %>";
   $.prompt(alerttext);
//	alert("You Did Not Select Any Folder or File!");
	}
	else if((folderchecked.length+filechecked.length)>0)
	{
	  copyquerystring="http://"+window.location.host+"/copy.do?folderpath="+encodeURIComponent("<%= folderPath %>");
	  for(var i=0;i<folderchecked.length;i++){
	  copyquerystring=copyquerystring+"&copyfolder="+encodeURIComponent(folderchecked[i].value);
	                                        }
	  for(var i=0;i<filechecked.length;i++){
	  copyquerystring=copyquerystring+"&copyfile="+encodeURIComponent(filechecked[i].value);
	                                        }
	var navfolder = "<div id='treeviewheader'><table cellpadding='1' cellspacing='1' border='0'><tr><td><img src='/oldwebapp/images/icon/icon_spacer.gif' alt='' border='0' class='icons s_folder_page_blue' />&nbsp;"+"<%= string22 %>"+":</td></tr><tr><td>"+"<%= string35 %>"+"</td></tr></table></div><div id='treeviewfolderlist'>"+"<%= folderList %>"+"</div>";

	function showtreeview(){
	 $("#home").treeview();
	 }

	 function copyconfirm(v,m,f){
	 if(v=="true") { if(movedestfolder==""){
	                     var alerttext="<%= string35 %>";
						 $.prompt(alerttext,{submit:copy_click});
	                                            }
					 else {copyquerystring=copyquerystring+"&destfolder="+encodeURIComponent(movedestfolder);
					       movedestfolder="";
					       var copyrequest = new XMLHttpRequest();
						   function copyresponse(){
						   if (copyrequest.readyState == 4) {
                           var textout = copyrequest.responseText;
						   function refreshpage(){window.location.reload(true);}
						   $.prompt(textout,{submit:refreshpage});
						                                    }
						                          }
						   copyrequest.open("GET",copyquerystring,true);
						   copyrequest.setRequestHeader("Content-Type", "text/plain;charset=UTF-8");
						   copyrequest.onreadystatechange = copyresponse;
						   copyrequest.send(null);
					      }
	                }
	 else {
	       movedestfolder="";
	      }
	                            }
	 $.prompt(navfolder,{loaded:showtreeview,callback:copyconfirm,buttons:{<%= string38 %>:"true",<%= string30 %>:"no"}});
	}}
	
	function share_click(m){
	if(m=="Public"||m=="Friend"||m=="No"){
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
   var alerttext = "<%= string23 %>";
   $.prompt(alerttext);
//	alert("You Did Not Select Any Folder or File!");
	}
	else if((folderchecked.length+filechecked.length)>0)
	      {
	  sharequerystring="http://"+window.location.host+"/share.do?folderpath="+encodeURIComponent("<%= folderPath %>")+"&sharetype="+m;
	  for(var i=0;i<folderchecked.length;i++){
	  sharequerystring=sharequerystring+"&sharefolder="+encodeURIComponent(folderchecked[i].value);
	                                        }
	  for(var i=0;i<filechecked.length;i++){
	  sharequerystring=sharequerystring+"&sharefile="+encodeURIComponent(filechecked[i].value);
	                                        }
			 var sharerequest = new XMLHttpRequest();
			  function shareresponse(){
						   if (sharerequest.readyState == 4) {
                           var textout = sharerequest.responseText;
						   if(textout=="succeed"){window.location.reload(true);}
						   else{sharequerystring="";}
						                                      }
						               }
						   sharerequest.open("GET",sharequerystring,true);
						   sharerequest.setRequestHeader("Content-Type", "text/plain;charset=UTF-8");
						   sharerequest.onreadystatechange = shareresponse;
						   sharerequest.send(null);
	      }
	}
	else if(m=="Link"){
        var sharelink="http://"+window.location.host+"/public/publicshare.do?p1="
	  +encodeURIComponent("<%= folderPath %>")+"&p2="+encodeURIComponent("<%= user %>");
	  var prompttext="<%= string50 %>"+":</br><textarea id='sharelinktextarea'>" +sharelink+"</textarea>";
	  $.prompt(prompttext);
	}
	}
	</script>
        <link rel="shortcut icon" href="/favicon.ico"/>
	<link href="/oldwebapp/css/icons.css" rel="stylesheet" type="text/css"/>
	<link rel="stylesheet" href="/oldwebapp/css/jquery.treeview.css" type="text/css" />
		<title>Alice's Home Page</title>
	<meta http-equiv="Content-Type" content="text/html; charset=utf-8">
	<!--[if IE]>
<style type="text/css" media="screen">
body {
behavior: url(/oldwebapp/css/csshover3.htc);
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
	width:1100px;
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
.header p {
	width: 600px;
	margin: 0px;
	padding: 0px;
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
	background-color: #f7ffff;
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
   border-top-width: 0px;
	border-right-width: 0px;
	border-bottom-width: 0px;
	border-left-width: 1px;
	border-right-style: none;
	border-left-style: solid;
	border-top-style: none;
	border-bottom-style: none;
	margin: 0px;
	padding: 0px;
}

.menu ul ul ul, .menu ul ul{position:absolute;}
.menu1list .menu1{
    float:left;
	width: 136px;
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
width:138px;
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
	height: 500px;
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
	width: 345px;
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
	width: 345px;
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
	padding-top: 25px;
}
div.jqi .jqicontainer{
	font-weight: bold;

}
div.jqi .jqiclose{
	position: absolute;
	top: 4px; right: 5px;
	width: 20px;
	cursor: default;
	color: red;
	font-weight: bold;
	font-size:15px;
}
div.jqi .jqimessage{
	padding-left: 10px;
	padding-right:10px;
	padding-bottom:5px;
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
/* end style sheet for prompt function */
/* begin treeview div style */
 #treeviewfolderlist{
	height: 300px;
	width: 480px;
	overflow: auto;
	border: 1px solid #999999;
  }
  #treeviewheader {
  	margin-top: 10px;
	margin-bottom: 5px;
  }
  #treeviewheader table td{
	font-family: "Times New Roman", Times, serif;
	font-size: 14px;
	font-weight: bold;
	color: #333333;
	text-align: left;
	padding: 0px;

  }
  #sharelinktextarea{
	width: 450px;
	height:100px;
	overflow: auto;
}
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
		  <li class="menu1"><a href="/"><strong><%= string1 %></strong></a></li>
		  <li class="menu1"><a href="#"><strong><%= string2 %></strong></a>
		  <ul class="menu2list">
		  <li class="menu2"><a onClick="newfolderaction_click()" href="#newfolderli"><strong><%= string3 %></strong></a>
		     <!--  <ul class="menu3list">
		       <li class="menu3"><a href=""><strong>Create New Folder</strong></a></li>
			   <li class="menu3"><a href=""><strong>Remove A Folder</strong></a></li>
		       </ul> -->
		  </li>

		  <li class="menu2"><a onClick="upload_click()" href="#"><strong><%= string2 %></strong></a>
		   <!--    <ul class="menu3list">
		       <li class="menu3"><a href=""><strong>Upload Files</strong></a></li>
		       <li class="menu3"><a href=""><strong>Remove Files</strong></a></li>
		       </ul> -->
		  </li>
                  <li class="menu2"><a onClick="download_click()" href="#"><strong><%= string4 %></strong></a></li>
                  <li class="menu2"><a onClick="rename_click()" href="#"><strong><%= string5 %></strong></a></li>
                  <li class="menu2"><a onClick="removeaction_click()" href="#"><strong><%= string6 %></strong></a></li>
		  </ul>
		  </li>
		   <li class="menu1"><a href=""><strong><%= string16 %></strong></a>
		      <ul class="menu2list">
		      <li class="menu2"><a href=""><strong>List Albums</strong></a></li>
		      <li class="menu2"><a href=""><strong>New Album</strong></a></li>
                      <li class="menu2"><a href=""><strong>Download Albums</strong></a></li>
                      <li class="menu2"><a href=""><strong>Rename Album</strong></a></li>
			  <li class="menu2"><a href=""><strong>Delete An Album</strong></a></li>
		      </ul>
		  </li>
		  <li class="menu1"><a href=""><strong><%= string17 %></strong></a>
		      <ul class="menu2list">
		      <li class="menu2"><a href=""><strong>List Friends</strong></a></li>
		      <li class="menu2"><a href=""><strong>Search Friends</strong></a></li>
			  <li class="menu2"><a href=""><strong>Remove A Friend</strong></a></li>
		      </ul>
		  </li>
		  <li class="menu1"><a href=""><strong><%= string18 %></strong></a>
		   <ul class="menu2list">
		      <li class="menu2"><a onClick='share_click("Public")' href="#"><strong><%= string39 %></strong></a></li>
		      <li class="menu2"><a onClick='share_click("Friend")' href="#"><strong><%= string40 %></strong></a></li>
              <li class="menu2"><a onClick='share_click("No")' href="#"><strong><%= string41 %></strong></a></li>
              <li class="menu2"><a onClick='share_click("Link")' href="#"><strong><%= string42 %></strong></a></li>
		      </ul>
		  </li>
		  <li class="menu1"><a href=""><strong><%= string19 %></strong></a>
		 <!--    <ul class="menu2list">
		      <li class="menu2"><a href="thumbnail.do?dir=/photo/old/"><strong>OLD MEMORY</strong></a></li>
		      <li class="menu2"><a href="thumbnail.do?dir=/photo/family/"><strong>FAMILY ALBUM</strong></a></li>
		      <li class="menu2"><a href="thumbnail.do?dir=/photo/alice/"><strong>ALICE'S PIC</strong></a></li>
		      <li class="menu2"><a href="thumbnail.do?dir=/photo/bob/"><strong>BOB'S PIC</strong></a></li>	
			  <li class="menu2"><a href="thumbnail.do?dir=/photo/carol/"><strong>CAROL'S PIC</strong></a></li>
		      </ul>   -->
		  </li>
		  <li class="menu1"><a href="/manageaccount.do"><strong><%= string58 %></strong></a></li>
		  <li class="menu1"><a href="/blog.do"><strong><%= string20 %></strong></a></li>
		  </ul>			
		  </div>
		  <div class="rightbar">
		   <ul class="logout">
		    <li><%= string12 %></li>
			<li class="name">${lastname}&nbsp;&nbsp;${firstname}</li>
			<li><%= string13 %></li>
			<li class="time"><fmt:formatDate value="${time}" pattern="yyyy/MM/dd HH:mm a" /></li>
			<li><input type="button" onClick="window.location='/logout.do'" value="<%= string14 %>"></li>
			</ul>
	  	    </div>	
			<div id="middlebar">
			<table cellpadding="0" cellspacing="0">
			<tr><td class="nav"><a href="/oldwebapp/"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_star" /><%= string8 %></a><% if(folderPathArray.length>1) for(int i=1;i<folderPathArray.length;i++) { currentFolderPath=currentFolderPath+"/"+folderPathArray[i];%>
                      &gt;&gt;<a href="?folderpath=<%= URLEncoder.encode(currentFolderPath,"utf-8") %>"><%= folderPathArray[i] %></a><% } %></td></tr></table>
		  <ul class="filelist">
		  
		  <li class="desc"><input class="checkbox" id="checkall" type="checkbox"><strong class="label1"><%= string9 %></strong><strong class="label2"><%= string10 %></strong><strong class="label3"><%= string11 %></strong><strong class="label4"><%= string43 %></strong></li>
		  <% if (!folderPath.equals("home")) { %>
		  <li class="parentfolder"><a href="?folderpath=<%= URLEncoder.encode(folderPath.substring(0,folderPath.lastIndexOf("/")),"utf-8") %>"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_arrow_turn_up" /><%= string15 %></a></li><% } %>
                  </ul>
                  <div id="navdetail" >
                   <ul class="filelist">
		  <li id="newfolderli" style="display:none;"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" /><a name="newfolderli"><input id="newfolderinput" type="text" name="newfolder" value="<%= string28 %>"></a><input type="button" value="<%= string29 %>" id="newfoldercreate"><input type="button" value="<%= string30 %>" id="newfoldercancel"></strong></li>
		  
		  <c:forEach var="row" items="${folderrs.rows}">
		  <li class="detaillist" id="folderlist_${row.folder_name}"><input class="checkbox" name="foldercheckbox" type="checkbox" value="${row.folder_name}"><a href="<c:url value='/index'><c:param name='folderpath' value='${requestScope.folderpath}/${row.folder_name}'/></c:url>" ><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" />${row.folder_name}</strong><strong class="label4"><%=((String)((Map<String,String>)pageContext.getAttribute("row")).get("folder_share")).replaceAll("Public",string44).replaceAll("Friend",string45).replaceAll("No",string46)%></strong></a>
		  </li>
		  <li class="detaillistrename" id="folderlistrename_${row.folder_name}" style="display:none;"><input class="checkbox" name="foldercheckboxrename" type="checkbox" value="${row.folder_name}"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder" /><input id="folderinputrename_${row.folder_name}" class="folderinputrename" type="text" value="${row.folder_name}"><input type="button" value="<%= string33 %>" onClick="renamebutton_click()"><input type="button" value="<%= string30 %>" onClick="renamecancel_click()"></strong><strong class="label4"><%=((String)((Map)pageContext.getAttribute("row")).get("folder_share")).replaceAll("Public",string44).replaceAll("Friend",string45).replaceAll("No",string46)%></strong></li>
		  </c:forEach>
		  <c:forEach var="row" items="${filers.rows}" >
                      <li class="detaillist" id="filelist_${row.file_name}"><input class="checkbox" name="filecheckbox" type="checkbox" value="${row.file_name}"><% if(((String)((Map)pageContext.getAttribute("row")).get("file_name")).toLowerCase().indexOf(".jpg")!=-1) { %> <a href="<c:url value='/viewpicture.do'><c:param name='folderpath' value='<%= folderPath %>'/><c:param name='pic' value='${row.file_name}' /></c:url> "><% } %><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" />${row.file_name}</strong><strong class="label2"><c:choose> <c:when test="${row.file_size/(1024*1024*1000)>1}"><fmt:formatNumber
     value="${row.file_size/(1024*1024*1024)}" 
     maxFractionDigits="1" minFractionDigits="1"/>&nbsp;GB</c:when><c:when test="${row.file_size/(1024*1000)>1}"><fmt:formatNumber value="${row.file_size/(1024*1024)}" maxFractionDigits="1" minFractionDigits="1"/>&nbsp;MB</c:when><c:when test="${row.file_size/(1000)>1}"><fmt:formatNumber value="${row.file_size/(1024)}" maxFractionDigits="1" minFractionDigits="1"/>&nbsp;KB</c:when><c:otherwise>${row.file_size}&nbsp;bytes</c:otherwise></c:choose></strong><strong class="label3"><fmt:formatDate value="${row.modify_date}" pattern="yyyy/MM/dd HH:mm a"/></strong><strong class="label4"><%=((String)((Map)pageContext.getAttribute("row")).get("file_share")).replaceAll("Public",string44).replaceAll("Friend",string45).replaceAll("No",string46)%></strong><% if(((String)((Map)pageContext.getAttribute("row")).get("file_name")).toLowerCase().indexOf(".jpg")!=-1) { %></a><% } %></li>
	      
		  <li class="detaillistrename" id="filelistrename_${row.file_name}" style="display:none;"><input class="checkbox" name="filecheckboxrename" type="checkbox" value="${row.file_name}"><strong class="label1"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_blue" /><input id="fileinputrename_${row.file_name}" class="fileinputrename" type="text" value="${row.file_name}"><input type="button" value="<%= string33 %>" onClick="renamebutton_click()"><input type="button" value="<%= string30 %>" onClick="renamecancel_click()"></strong><strong class="label2"><c:choose> <c:when test="${row.file_size/(1024*1024*1000)>1}"><fmt:formatNumber
     value="${row.file_size/(1024*1024*1024)}" 
     maxFractionDigits="1" minFractionDigits="1"/>&nbsp;GB</c:when><c:when test="${row.file_size/(1024*1000)>1}"><fmt:formatNumber value="${row.file_size/(1024*1024)}" maxFractionDigits="1" minFractionDigits="1"/>&nbsp;MB</c:when><c:when test="${row.file_size/(1000)>1}"><fmt:formatNumber value="${row.file_size/(1024)}" maxFractionDigits="1" minFractionDigits="1"/>&nbsp;KB</c:when><c:otherwise>${row.file_size}&nbsp;bytes</c:otherwise></c:choose></strong><strong class="label3"><fmt:formatDate value="${row.modify_date}" pattern="yyyy/MM/dd HH:mm a"/></strong><strong class="label4"><%=((String)((Map)pageContext.getAttribute("row")).get("file_share")).replaceAll("Public",string44).replaceAll("Friend",string45).replaceAll("No",string46)%></strong></li>
		  </c:forEach>
		  </ul>
                  </div>
		  </div>
           <div class="leftbar">
		   <ul class="fileactionlist">
		   <li><a id="newfolderaction" href="#newfolderli"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_add" /><%= string3 %></strong></a></li>
                   <li><a id="uploadfiles" onClick="upload_click()" href="#"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_get_blue" /><%= string2 %></strong></a></li>
		  <li><a id="downloadfiles" onClick="download_click()" href="#"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_page_white_put_blue" /><%= string4 %></strong></a></li>
                  <li><a id="viewthumbnailaction" onClick="viewthumbnail_click()" href="#" ><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_camera_blue" /><%= string7 %></strong></a></li>
                  <li><a id="renameaction"  onclick="rename_click()" ><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_edit_blue" /><%= string5 %></strong></a></li>
		 <li><a id="copyaction"  onclick="copy_click()" ><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_page_blue" /><%= string22 %></strong></a></li>
                  <li><a id="moveaction"  onclick="move_click()" ><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_folder_go_blue" /><%= string21 %></strong></a></li>
                  <li><a id="removeaction" onClick="removeaction_click()" href="#"><strong class="actionlabel"><img src="/oldwebapp/images/icon/icon_spacer.gif" alt="" border="0" class="icons s_cross" /><%= string6 %></strong></a></li>
		   </ul> 	
		  </div>
          </div>
</body>
	</html>