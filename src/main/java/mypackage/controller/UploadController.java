package mypackage.controller;


import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
public class UploadController {

	@RequestMapping(value = "/upload", method = RequestMethod.GET)
	public String getUploadPage(Model model) {
		return "upload";
	}
	
	@RequestMapping(value = "/upload", method = RequestMethod.POST)
	public String uploadPost(Model model) {
		return "upload";
	}
}
