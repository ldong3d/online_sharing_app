<%@ page session="true" pageEncoding="UTF-8" contentType="text/html;charset=UTF-8"%>
<% request.setCharacterEncoding("UTF-8");
response.setContentType("text/html; charset=UTF-8");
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

 <link rel="stylesheet" href="/oldwebapp/css/register.css"  type="text/css"/>
<style type="text/css">
<!--

-->
</style>
</head>
<body>
    <div class="page">
	<% if(errorMessage==null||!errorMessage.equals("none")) { %>
			 <p>Please fill out registration form below </p>
			 
			<% if(errorMessage!=null) { %>  <p> <label class="error">Error: <%= errorMessage %></label> </p><% } %>
			
             <form class="registerform" method="POST" action="register">
			 <ul class="registerlist"><!-- input field enclosed by list to help label and input line up on left side in IE -->
			 <li>
		 <label for="firstname"> Your First Name:</label>
		 <input size="20" type="text" name="firstname" value="<%= firstName %>"><br />
		     </li>
			 <li>
		 <label for="lastname"> Your Last Name:</label>
		 <input size="20" type="text" name="lastname" value="<%= lastName %>"><br />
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
		 <input type="submit" value="SUBMIT"><br />
		       </li>
			  <li>
		 <label for="button">&nbsp;</label>
		 <input type="button" onClick="window.location='index'" value="BACK TO HOME"><br />
		       </li>
			   </ul>
		  </form>
		  <% } if(errorMessage!=null&&errorMessage.equals("none"))  { %>
		  <p class="succeed"> Registered Successfully! Please Click <input type="button" onClick="window.location='index'" value="HOME"> to Login </p> <% } %>
		  </div>
</body>
</html>