package mypackage.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import javax.servlet.*;
import javax.servlet.http.*;
import java.io.*;
import javax.sql.*;
import java.sql.*;
import javax.naming.*;

@Controller
public class RegisterController {
	
	  private InitialContext initialContext;
	  private Context envContext;
	  private DataSource ds;
	  private Connection con;
	  private Statement statement;
	  private ResultSet rs;
	  private String loginTime;
	
	@RequestMapping(value="/register", method=RequestMethod.GET)
	public String getRegistrationPage(Model model) {
		return "register";
	}
	
	 @RequestMapping(value="/register", method=RequestMethod.POST)
	 public void doPost (HttpServletRequest request, HttpServletResponse response)
	          throws IOException, ServletException {
	     String firstName = request.getParameter("firstname");
	     String lastName = request.getParameter("lastname");
	     String email=request.getParameter("email");
	     String user = request.getParameter("username");
	     String pass1 = request.getParameter("password1");
	     String pass2 = request.getParameter("password2");
	     String errorMessage="";

	     HttpSession session = request.getSession();
	     if(!session.isNew()) {
	         session.invalidate();
	         session=request.getSession();
	     }

	     session.setAttribute("firstname", firstName);
	     session.setAttribute("lastname", lastName);
	     session.setAttribute("email",email);
	     session.setAttribute("username", user);
	     session.setAttribute("password1", pass1);
	     session.setAttribute("password2", pass2);
	     
	     session.setAttribute("errormessage", "none");
	     
	     
			if (firstName == null || firstName.equals("")) {
				errorMessage = "Please Type In Your First Name!";
			}
			if (lastName == null || lastName.equals("")) {
				errorMessage += "Please Type In Your Last Name!";
			}
			if (email == null || email.equals("")) {
				errorMessage += "Please Type In Your Email!";
			}
			if (user == null || user.equals("")) {
				errorMessage += "Please Choose a Username!";
			}
			if (pass1 == null || pass1.equals("")) {
				errorMessage += "Please Set Your Password!";
			}
			if (!pass1.equals(pass2)) {
				errorMessage += "Your Passwords Dont Match!";
			}
	     
			if (!errorMessage.equals("")) {
				
				session.setAttribute("errormessage", errorMessage);
				response.sendRedirect("register");
			} else {

				try {
					initialContext = new InitialContext();
					envContext = (Context) initialContext.lookup("java:/comp/env");
					ds = (DataSource) envContext.lookup("jdbc/MySQLDB");
					con = ds.getConnection();
					statement = con.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE,ResultSet.CONCUR_UPDATABLE);
					rs = statement.executeQuery("select * from users where user_name=\"" + user + "\";");
					if (rs.absolute(1)) {
						errorMessage = "Username (" + user + ") Already Registered!";
						// statement.executeUpdate("delete from users where user_name=\""+user+"\";");
						// statement.executeUpdate("delete from user_roles where
						// user_name=\""+user+"\";");
					} else {
						rs = statement.executeQuery("select * from users where email=\"" + email + "\";");
						if (rs.absolute(1)) {
							errorMessage = "Email (" + email + ") Already Registered!";
						}
					}
					if (errorMessage.equals("")) {
						loginTime = new Timestamp(new java.util.Date().getTime()).toString();
						statement.executeUpdate("insert into users(user_name,user_pass,email,firstname,"
								+ "lastname,login_time) values(\"" + user + "\",\"" + pass1 + "\",\"" + email + "\",\""
								+ firstName + "\",\"" + lastName + "\",\"" + loginTime + "\");");
						statement.executeUpdate(
								"insert into user_roles(user_name,role_name) values(\"" + user + "\",\"tomcat\");");
						// con.commit();
						errorMessage = "none";
					}
					con.close();
				} catch (Exception e) {
					errorMessage = "Registration Failed, Please Try Later!";
				}
				session.setAttribute("errormessage", errorMessage);
				response.sendRedirect("register");

			}
		}

}
