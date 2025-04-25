<%@ page session="true" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<%if(request.getParameter("reset")!=null&&request.getParameter("reset").equals("true"))
{request.getSession().invalidate();
response.sendRedirect("/register.jsp");}
else {
request.setCharacterEncoding("UTF-8");
response.setContentType("text/html; charset=UTF-8");
response.setCharacterEncoding("UTF-8");
String errorMessage = (String)session.getAttribute("errormessage");
String firstName = "";
 String lastName = "";
 String pass1 = "";
 String pass2 = "";
 String email = "";
 String user ="";
if(errorMessage!=null&&!errorMessage.equals("none")) {
 firstName = (String)session.getAttribute("firstname");
 lastName = (String)session.getAttribute("lastname");
 pass1 = (String)session.getAttribute("password1");
 pass2 = (String)session.getAttribute("password2");
 email = (String)session.getAttribute("email");
 user = (String)session.getAttribute("username");}
 %>

<html>
<head>
<title>REGISTER</title>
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
	background-color: #006699;
	font-family: Arial, Helvetica, sans-serif;
	font-size: 12px;
	color: #FFFFFF;
	width: 800px;
	margin: 0px;
	padding: 0px;
}
.page {
	background-color: #CCCCCC;
	height: auto;
	width: 500px;
	margin: 50px;
	border: 1px solid #999999;
	padding: 0px;
}
.page p {
	font-size: 14px;
	font-weight: bold;
	height: 40px;
	width: 500px;
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: solid;
	border-left-style: none;
	border-top-width: 1px;
	border-right-width: 1px;
	border-bottom-width: 1px;
	border-left-width: 1px;
	color: #000000;
	text-align: center;
	padding-top: 10px;
	padding-right: 0px;
	padding-bottom: 0px;
	padding-left: 0px;
	margin: 0px;
}
.page p label.error {
	color: #FF0000;
}
.registerform {
	margin: 0px;
	padding: 0px;
}
.registerlist {
	list-style-type: none;
	width: 480px;
	border-top-width: 1px;
	border-right-width: 1px;
	border-bottom-width: 1px;
	border-left-width: 1px;
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: none;
	border-left-style: none;
	color: #333333;
	padding-top: 30px;
	padding-right: 10px;
	padding-bottom: 0px;
	padding-left: 5px;
	margin-top: 0px;
	margin-right: 30px;
	margin-bottom: 0px;
	margin-left: 30px;
	top: 0px;
	border-top-color: #666666;
	border-right-color: #666666;
	border-bottom-color: #666666;
	border-left-color: #666666;
}

.registerlist label{
	width: 180px;
	float: left;
	margin: 0px;
	padding: 0px;
	display: block;
	text-align: right;
	font-weight: bold;
}
.registerlist li {
	width: 450px;
	padding: 5px;
	height: 45px;
	font-size: 12px;
	border-top-style: none;
	border-right-style: none;
	border-bottom-style: none;
	border-left-style: none;
}
.registerlist input {
	float: left;
	font-family: Arial, Helvetica, sans-serif;
	margin-left: 15px;
}
-->
</style>
</head>
<body>
    <div class="page">
	<% if(errorMessage==null||!errorMessage.equals("none")) { %>
			 <p>Please fill out registration form below 
			<% if(errorMessage!=null) { %>  <br /> <label class="error">Error: <%= errorMessage %></label> <% } %>
			 </p>
             <form class="registerform" method="POST" action="register.do">
			 <ul class="registerlist"><!-- input field enclosed by list to help label and input line up on left side in IE -->
			 <li>
		 <label for="lastname"> Your Last Name:</label>
		 <input size="20" type="text" name="lastname" value="<%= lastName %>"><br />
		     </li>
                         <li>
		 <label for="firstname"> Your First Name:</label>
		 <input size="20" type="text" name="firstname" value="<%= firstName %>"><br />
		      </li>
			 <li>
		 <label for="email"> Your Email Address:</label>
		 <input size="20" type="text" name="email" value="<%= email %>"><br />
		     </li>
			 <li>
		 <label for="username"> Username For Login:</label>
		 <input size="20" type="text" name="username" value="<%= user %>" ><br />
		     </li>
			  <li>
		 <label for="password1"> Password For Login:</label>
		 <input size="20" type="password" name="password1" value="<%= pass1 %>"><br />
		      </li>
			  <li>
		 <label for="password2"> Verify Your password:</label>
		 <input size="20" type="password" name="password2" value="<%= pass2 %>"><br />
		      </li>
			  <li>
		 <label for="submit">&nbsp;</label>
		 <input type="submit" value="SUBMIT"><input type="button" onClick="window.location='/register.jsp?reset=true'" value="RESET"><br />
		       </li>
			  <li>
		 <label for="button">&nbsp;</label>
		 <input type="button" onClick="window.location='/index.jsp'" value="BACK TO HOME"><br />
		       </li>
			   </ul>
		  </form>
		  <% } if(errorMessage!=null&&errorMessage.equals("none"))  { %>
		  <p class="succeed"> Registered Successfully! Please Click <input type="button" onClick="window.location='/index.jsp'" value="HOME"> to Login </p> <% } %>
		  </div>
</body>
</html>
<% } %>