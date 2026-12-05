package mypackage.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * Login page (AngularJS, see js/login.js). The page loads its weather from
 * /weather/current; the login form itself posts to Tomcat's j_security_check.
 */
@Controller
public class loginController {

	@RequestMapping(value = "/login", method = RequestMethod.GET)
	public String login() {
		return "login";
	}

}
