package mypackage.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
public class RemoveController {
	
	@RequestMapping(value="/remove.do", method=RequestMethod.GET)
	public String getRemovePage(Model model) {
		return "remove";
	}


}
