package mypackage.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@Controller
public class BlogController {
	
	@RequestMapping(value="/blog.do", method=RequestMethod.GET)
	public String getBlogPage(Model model) {
		return "blog";
	}
	
	@RequestMapping(value="/blogpost.do", method={RequestMethod.GET, RequestMethod.POST})
	public String getBlogPostPage(Model model) {
		return "blogpost";
	}
	

}
