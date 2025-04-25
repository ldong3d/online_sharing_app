<%@ page import="java.util.*" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/sql" prefix="sql" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ page import="java.net.URLEncoder" session="true" isELIgnored="false" %>

<% response.setCharacterEncoding("UTF-8");
String user=request.getRemoteUser(); %>
<%! String folderList = ""; 
   public void createFolderList(String fp, String fn, ArrayList<Map<String,String>> rs){
	   ArrayList<Map<String,String>> childFolders = new ArrayList<Map<String,String>>();
	   childFolders=getChildFolders(fp,fn,rs);
       if(childFolders!=null&&childFolders.size()>0)
	   for(int i=0;i<childFolders.size();i++){
	   String folder_path = childFolders.get(i).get("folder_path");
	   String folder_name = childFolders.get(i).get("folder_name");
	   folderList=folderList+"<folder label=\""+folder_name+"\" isBranch=\"true\" folderPath=\""+folder_path+"/"+folder_name+"\">";
	   createFolderList(folder_path,folder_name,rs);
	   folderList=folderList+"</folder>";
	   }
	   else{
	   
	   }
      
     }
public ArrayList<Map<String,String>> getChildFolders(String fp,String fn, ArrayList<Map<String,String>> rs){
ArrayList<Map<String,String>> childFolders = new ArrayList<Map<String,String>>();
if(rs!=null&&rs.size()>0)
for(int i=0;i<rs.size();i++){ 
if(((Map)rs.get(i)).get("folder_path").equals((fp=="")?fn:(fp+"/"+fn))){
childFolders.add((Map)rs.get(i));
}
}
return childFolders;
}
%>
<c:catch>
<sql:query var="result" dataSource="jdbc/MyWEBDB" >
select folder_path,folder_name from user_folder where user_name="<%= user %>"
</sql:query>
</c:catch>
<% Map[] resultMap=((javax.servlet.jsp.jstl.sql.Result)pageContext.getAttribute("result")).getRows();
   ArrayList<Map<String,String>> resultArrayList=new ArrayList<Map<String,String>>();
   if(resultMap!=null&&resultMap.length>1)
   for(int i=0;i<resultMap.length;i++){
   resultArrayList.add(resultMap[i]);
   }
   folderList="";
   createFolderList("","home",resultArrayList);
   %>

<?xml version="1.0" encoding="utf-8"?>
<mx:XML xmlns:mx="http://www.adobe.com/2006/mxml" >

   <TreeView label="RootFolder" isBranch="true" folderPath="home">
   <%= folderList %>
   </TreeView>

</mx:XML>
<% response.flushBuffer(); %>
