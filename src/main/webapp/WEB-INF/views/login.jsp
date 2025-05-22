<%@ page isELIgnored="false" %>
<%@ page import="java.text.*" %>
<%@ page import="java.util.*" %>
<html>
	<head>
               <link rel="SHORTCUT ICON" href="/favicon.ico" />
		<title>Alice's Home Page</title>
		<script type="text/javascript" src="/oldwebapp/js/slideshow.js"></script>
		<script type="text/javascript" src="/oldwebapp/js/jquery-1.4.4.min.js"></script>
	    <script type="text/javascript" src="/oldwebapp/js/jquery-impromptu.3.1.min.js"></script>
		<script type="text/javascript">
		var register_click=function(){
		//	var embededflex="<object classid='clsid:d27cdb6e-ae6d-11cf-96b8-444553540000' width='650' height='750'>"+
		//	"<param name='movie' value='/flex/Register.swf'>"+"<!--[if !IE]>--><object type='application/x-shockwave-flash' data='/flex/Register.swf'"+
		//    	"width='650' height='750' /><!--<![endif]--></object>";
		//	$.prompt(embededflex,{buttons:{},top:0});
		window.location="/oldwebapp/flex/Register.html";
			
		}
		var No_Login_click=function(){
			var prompt_text="Please Log Into Your Account First !";
			$.prompt(prompt_text);
		}
		</script>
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
    <link rel="stylesheet" href="/oldwebapp/css/login.css"  type="text/css"/>
	
	
        </head>
		<body>
		<div id="page">
		  <div id="header">
		     <h3> Welcome to Carol Smith's Web Site!</h3>
                     <h4> You can backup files, create photo albums,
                         share them with friends, and write your blog here.
                         Its fun and its free!</h4>
		  </div>
		  
		  <div class="menu">
			<ul class="menu1list">
		  <li class="menu1"><a href="#" onclick="No_Login_click()"><strong>Home</strong></a></li>
		  
		  <li class="menu1"><a href="#" onclick="No_Login_click()"><strong>Upload Files</strong></a>
		 <!-- <ul class="menu2list">
		  <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>New Folder</strong></a>
		       <ul class="menu3list">
		       <li class="menu3"><a href=""><strong>Create New Folder</strong></a></li>
			   <li class="menu3"><a href=""><strong>Remove A Folder</strong></a></li>
		       </ul> 
		  </li>
		  
		  <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Upload Files</strong></a>
		      <ul class="menu3list">
		       <li class="menu3"><a href=""><strong>Upload Files</strong></a></li>
		       <li class="menu3"><a href=""><strong>Remove Files</strong></a></li>
		       </ul> 
		  </li>
                  <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Download Files</strong></a></li>
                  <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Rename / Edit</strong></a></li>
                  <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Remove / Delete</strong></a></li>

		  
		  </ul> -->
		  </li>
		  <li class="menu1"><a href="#" onclick="No_Login_click()"><strong>Create Albums</strong></a>
		     <!--  <ul class="menu2list">
		      <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>List Albums</strong></a></li>
		      <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Create New Album</strong></a></li>
                      <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Download Albums</strong></a></li>
                      <li class="menu2"><a href=""><strong>Rename Album</strong></a></li>
			  <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Delete An Album</strong></a></li> 
		      </ul>  -->
		  </li>
		  <li class="menu1"><a href="#" onclick="No_Login_click()"><strong>My Friends</strong></a>
		     <!--  <ul class="menu2list">
		      <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>List Friends</strong></a></li>
		      <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Search Friends</strong></a></li>
			  <li class="menu2"><a href="#" onclick="No_Login_click()"><strong>Remove A Friend</strong></a></li>
		      </ul>  -->
		  </li>
		  <li class="menu1"><a href="#" onclick="No_Login_click()"><strong>Share Files</strong></a>
		       
		  </li>
		  <li class="menu1"><a href="#" onclick="No_Login_click()"><strong>Share Albums</strong></a></li>
		   <li class="menu1"><a href="#" onclick="No_Login_click()"><strong>Manage Account</strong></a></li>
		  <li class="menu1"><a href="#" onclick="No_Login_click()"><strong>My Blog</strong></a></li>	
		  </ul>			
		  </div>
			
		  <div id="rightbar">
		  		  <a class="weathera" href="http://www.weather.com/weather/today/Raleigh+NC+27603" target="_blank"> <table id="weathertable" style="background-color:#FFFFFF;"><tr><th><%= DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date())+" Raleigh, NC"%></th></tr>
		  			<tr><th>Temperature ${wi.temp}&deg;F</th><th rowspan="3"><img src="${wi.image}" width="30" height="30" align = "left"></th></tr>
		  			<tr><th>Weather ${wi.description}</th></tr>
		  			</table></a>	
		  		  
		  	  	  </div>
		
		   <div id="slideshow">
<script type="text/javascript">
//new fadeshow(IMAGES_ARRAY_NAME, slideshow_width, slideshow_height, borderwidth, delay, pause (0=no, 1=yes), optionalRandomOrder)
new fadeshow(family_slides, 450, 300, 2, 5000, 0, "R")
</script>
</div>
<div id="leftbar">
			 <form class="loginform" method="POST" action="j_security_check">
			 <ul class="loginlist"><!-- input field enclosed by list to help label and input line up on left side in IE -->
			 <li>
		 <label for="j_username"> USERNAME:</label><br />
		 <input size="18" type="text" name="j_username" ><br />
		     </li>
			  <li>
		 <label for="password"> PASSWORD:</label><br />
		 <input size="18" type="password" name="j_password"><br />
		 <input type="submit" value="LOGIN"><br />
		       </li>
		      </ul>
		  </form>
		  <ul class="register" style="background-color:#FFFFFF;">
		  	<li> NOT A MEMBER? </li>
		  	<li> PLEASE REGISTER <a href="register">HERE</a> </li>
		  </ul>
		
		  </div>
</div>
</body>
	</html>