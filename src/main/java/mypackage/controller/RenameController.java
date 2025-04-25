package mypackage.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
public class RenameController {
	
	@RequestMapping(value="/rename.do", method=RequestMethod.GET)
	public String getRenamePage(Model model) {
		return "rename";
	}


}
