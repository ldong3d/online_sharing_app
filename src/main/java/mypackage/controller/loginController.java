package mypackage.controller;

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
	
	@RequestMapping("/login")
	public String login(Model model) {
		model.addAttribute("wi", wi);
		return "login";
	}
	
	@RequestMapping("/")
	public String loginDefault(Model model) {
		model.addAttribute("wi", wi);
		return "login";
	}

}
