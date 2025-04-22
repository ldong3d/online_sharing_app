
package mypackage.controller;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.*;

/**
 *
 * @author Carol Smith
 */
public class Logout extends HttpServlet{

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException,IOException {
        HttpSession session = request.getSession();
        session.invalidate();
        response.sendRedirect("/index.jsp");

    }

}
