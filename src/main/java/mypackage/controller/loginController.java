package mypackage.controller;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import mypackage.model.WeatherInfo;

@Controller
public class loginController {
	
	@Autowired
	private WeatherInfo wi;
	
	@RequestMapping(value="/login", method=RequestMethod.GET)
	public String login(HttpSession session, Model model) {
		model.addAttribute("wi", wi);
		session.removeAttribute("firstname");
		session.removeAttribute("lastname");
		session.removeAttribute("email");
		session.removeAttribute("username");
		session.removeAttribute("password1");
		session.removeAttribute("password2");
		session.removeAttribute("errormessage");
		return "login";
	}
	
}
