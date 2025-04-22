package mypackage.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import mypackage.model.WeatherInfo;

@Controller
public class loginController {
	
	@Autowired
	private WeatherInfo wi;
	
	@GetMapping("/oldwebapp/login")
	public String login(Model model) {
		model.addAttribute("wi", wi);
		return "login";
	}

}
