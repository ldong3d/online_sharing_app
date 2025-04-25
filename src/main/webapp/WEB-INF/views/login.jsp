<%@ page import="mypackage.WeatherInfo" %>
<%@ page import="java.text.*" %>
<%@ page import="java.util.*" %>
<% WeatherInfo wi = new WeatherInfo("http://www.weather.com/weather/today/Raleigh+NC+27603"); %>
<html>
	<head>
               <link rel="SHORTCUT ICON" href="/favicon.ico" />
		<title>Alice's Home Page</title>
		<script type="text/javascript" src="/js/slideshow.js"></script>
		<script type="text/javascript" src="/js/jquery-1.4.4.min.js"></script>
	    <script type="text/javascript" src="/js/jquery-impromptu.3.1.min.js"></script>
		<script type="text/javascript">
		var register_click=function(){
		//	var embededflex="<object classid='clsid:d27cdb6e-ae6d-11cf-96b8-444553540000' width='650' height='750'>"+
		//	"<param name='movie' value='/flex/Register.swf'>"+"<!--[if !IE]>--><object type='application/x-shockwave-flash' data='/flex/Register.swf'"+
		//    	"width='650' height='750' /><!--<![endif]--></object>";
		//	$.prompt(embededflex,{buttons:{},top:0});
		window.location="/flex/Register.html";
			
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

	<style type="text/css">
<!--
body {
	margin-left: 10px;
	margin-right: 10px;
	position:relative;
	z-index:1;
}


#page {
	width:1000px;
	margin: 0 auto;
	background-color: #006699;
	color:white;
	border-top-width: 3px;
	border-right-width: 3px;
	border-bottom-width: 3px;
	border-left-width: 3px;
	border-top-style: none;
	border-right-style: solid;
	border-bottom-style: solid;
	border-left-style: solid;
	border-top-color: #999999;
	border-right-color: #999999;
	border-bottom-color: #999999;
	border-left-color: #999999;
}
#header{
	text-align:center;
	vertical-align: middle;
	padding: 5px;
	margin: 0px;
}

#slideshow{
	width: 455px;
	height: 390px;
	margin-left: 0px;
	top: 20px;
	position: relative;
	vertical-align: middle;
	float: right;
	padding-right: 5px;
}
#leftbar{
	color: white;
	height: 400px;
	width: 250px;
	float: none;
	line-height: normal;
	position: relative;
	top: 10px;
	clear: left;
}
#rightbar{
	left: 0px;
	top: 10px;
	height: 400px;
	width: 270px;
	float: right;
	line-height: normal;
	position: relative;
}
a.weathera {
	text-decoration: none;
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: none;
	border-left-style: none;
}
a.weathera:hover{
cursor:pointer;
color:#FFFF00;
}
a.weathera img{
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: none;
	border-left-style: none;
}
#weathertable{
	color: #000000;
	word-spacing: 1px;
	line-height: normal;
	text-align: right;
	padding: 0px;
	border-top-width: thin;
	border-right-width: thin;
	border-bottom-width: thin;
	border-left-width: thin;
	border-top-style: inset;
	border-right-style: inset;
	border-bottom-style: inset;
	border-left-style: inset;
	margin-top: 10px;
	margin-right: 10px;
	margin-bottom: 0px;
	margin-left: 0px;
	float: right;
	font-size: 11px;
	font-weight: normal;
	background-color: #eeeeee;
}

.loginform {
	font-size: 11px;
	border-top-width: thin;
	border-right-width: thin;
	border-bottom-width: thin;
	border-left-width: thin;
	border-top-style: outset;
	border-right-style: outset;
	border-bottom-style: outset;
	border-left-style: outset;
	padding: 10px;
	width: 190px;
	background-color: #eeeeee;
	color: #333333;
	font-weight: bold;
	text-align: left;
	line-height: 130%;
	display: block;
	font-family: "Courier New", Courier, monospace;
	margin-top: 10px;
	margin-right: 0px;
	margin-bottom: 0px;
	margin-left: 10px;
}
.loginform input {
	font-family: "Courier New", Courier, monospace;
	/* specify font type to help text and password input field line up in IE */
}
.loginlist{
	list-style:none;
	text-align: left;
	margin: 0px;
	padding: 0px;
}
.register {
	text-decoration: none;
	list-style-type: none;
	font-size: 12px;
	font-weight: normal;
	line-height: 20px;
	padding: 10px;
	color: #333333;
	position: relative;
	clear: none;
	border-top-width: 1px;
	border-right-width: 1px;
	border-bottom-width: 1px;
	border-left-width: 1px;
	border-top-style: solid;
	border-right-style: solid;
	border-bottom-style: solid;
	border-left-style: solid;
	width: 190px;
	margin-top: 10px;
	margin-right: 10px;
	margin-bottom: 10px;
	margin-left: 10px;
	background-color: #dddddd;
}
.register a {
	text-decoration: underline;
	color: #000000;
	font-weight: bold;
	font-size: 14px;
}
 .register a:hover{
color:#FF9900;
cursor:pointer;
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
	width: 124px;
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

<!-- begin style setting for jquery impromptu -->
.jqifade{
	position: absolute;
	background-color: #aaaaaa;
}
div.jqi{
    
	width: 400px;
	font-family: Verdana, Geneva, Arial, Helvetica, sans-serif;
	position: absolute;
	background-color:#eeeeee;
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
	padding:1px;
}
div.jqi .jqiclose{
	position: absolute;
	top: 3px; right: 15px;
	width: 20px;
	cursor: default;
	color: red;
	font-weight: bold;
	font-size:15px;
	text-align:center;
}
div.jqi .jqimessage{
    text-align:center;
	padding-left: 10px;
	padding-right:10px;
	padding-bottom:20px;
	line-height: 20px;
	font-size: 13px;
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


-->
    </style>
	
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
		  <a class="weathera" href="http://www.weather.com/weather/today/Raleigh+NC+27603" target="_blank">
                      <table id="weathertable">
                          <tr><th height="20" valign="middle" > <%= DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date())+" Raleigh, NC " %></th>
                              <th rowspan="3"><%= wi.getImage2() %></th></tr>
			<tr><th><%= wi.getWeather1() %></th></tr>
			<tr><th><%= wi.getWeather2() %></th></tr>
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
		 <ul class="register" >
		<li> NOT A MEMBER? </li>
		<li> PLEASE REGISTER <a href="#" onclick="register_click()">HERE</a> </li>
		  </ul>
		
		  </div>
</div>
</body>
	</html>