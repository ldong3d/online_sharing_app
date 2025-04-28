package mypackage.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
public class ViewThumbnailController {
	
	@RequestMapping(value="/viewthumbnail.do", method=RequestMethod.GET)
	public String getViewThumbnailPage(Model model) {
		return "viewthumbnail";
	}

}
