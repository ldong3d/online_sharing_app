
package mypackage.controller;
import javax.servlet.*;
import javax.servlet.http.*;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.io.*;

/**
 *
 * @author Carol Smith
 */

@Controller
public class LogoutController {

    
	@RequestMapping(value="/logout", method=RequestMethod.GET)
    public void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException,IOException {
        HttpSession session = request.getSession();
        session.invalidate();
        response.sendRedirect("index");

    }

}
