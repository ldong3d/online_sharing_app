package mypackage.controller;

import javax.servlet.*;
import javax.servlet.http.*;
import java.io.*;
import javax.sql.*;
import java.sql.*;
import javax.naming.*;
import java.util.Date;


/**
 *
 * @author Carol Smith
 */
public class Register extends HttpServlet {
  private InitialContext initialContext;
  private Context envContext;
  private DataSource ds;
  private Connection con;
  private Statement statement;
  private ResultSet rs;
  private String loginTime;
  
  public void doPost (HttpServletRequest request, HttpServletResponse response)
          throws IOException, ServletException {
     String firstName = "";
     String lastName ="";
     request.setCharacterEncoding("UTF-8");
     response.setCharacterEncoding("UTF-8");
     response.setContentType("text/html; charset=UTF-8");
     firstName=request.getParameter("firstname");
     lastName =request.getParameter("lastname");
     String email=request.getParameter("email");
     String user =user =request.getParameter("username");
     String pass1 = request.getParameter("password1");
     String pass2 = request.getParameter("password2");
     String phone=request.getParameter("phone");
     String phoneType=request.getParameter("phonetype");
     String address=request.getParameter("address");
     String city=request.getParameter("city");
     String state=request.getParameter("state");
     
     String country=request.getParameter("country");
    
     String zipCode=request.getParameter("zip");
     
     String errorMessage="";
     if(state.equalsIgnoreCase("Select or type in a state...")){state="";}
     if(country.equalsIgnoreCase("Select or type in a country...")){country="";}

 /*    HttpSession session = request.getSession();
     if(!session.isNew()) {
         session.invalidate();
         session=request.getSession();
     } 

     session.setAttribute("firstname", firstName);
     session.setAttribute("lastname", lastName);
     session.setAttribute("email",email);
     session.setAttribute("username", user);
     session.setAttribute("password1", pass1);
     session.setAttribute("password2", pass2);   */
     
     
 /*    if(lastName==null||lastName.equals("")){
         errorMessage = "Please Type In Your Last Name!";
     }else if(firstName==null||firstName.equals("")){
         errorMessage = "Please Type In Your First Name!";
     }
     else if(email==null||email.equals("")){
         errorMessage = "Please Type In Your Email!";
     }
     else if (user==null||user.equals("")){
         errorMessage = "Please Choose a Username!";
     } else if(pass1==null||pass1.equals("")){
         errorMessage = "Please Set Your Password!";
     }
     else if (!pass1.equals(pass2)){
         errorMessage = "Your Passwords Dont Match!";
     }
     else ;   */
      
   try {
   initialContext = new InitialContext();
   envContext = (Context)initialContext.lookup("java:/comp/env");
   ds = (DataSource)envContext.lookup("jdbc/MySQLDB");
   con = ds.getConnection();
   statement = con.createStatement();
   rs = statement.executeQuery("select * from users where user_name=\""+user+"\";");
   if(rs.absolute(1)){
       errorMessage = "Username (" +user+") Already Registered!";
  //     statement.executeUpdate("delete from users where user_name=\""+user+"\";");
  //     statement.executeUpdate("delete from user_roles where user_name=\""+user+"\";");
   } else 
   {
   rs = statement.executeQuery("select * from users where email=\""+email+"\";");
   if(rs.absolute(1)){
       errorMessage = "Email ("+email+") Already Registered!";
   }
   }
   if(errorMessage.equals("")){
       loginTime = new Timestamp(new java.util.Date().getTime()).toString();
   statement.executeUpdate("insert into users(user_name,user_pass,email,firstname," +
           "lastname,login_time,phone,phonetype,address,city,state,country,zip) values(\""+user+
           "\",\""+pass1+"\",\""+email+"\",\""+firstName+
           "\",\""+lastName+"\",\""+loginTime+"\",\""+phone+"\",\""+
           phoneType+"\",\""+address+"\",\""+city+"\",\""+state+"\",\""+country+"\",\""+zipCode+"\");");
   statement.executeUpdate("insert into user_roles(user_name,role_name) values(\""+
           user+"\",\"tomcat\");");
  // con.commit();
    errorMessage = "succeed";}
   statement.close();
   con.close();
       }
  catch(Exception e){
      errorMessage = "Registration Failed, Please Try Later!";
      }
 //    session.setAttribute("errormessage", errorMessage);
 //    response.sendRedirect("/register.jsp");
  response.getWriter().write(errorMessage);
  response.flushBuffer();
  

    }

}
