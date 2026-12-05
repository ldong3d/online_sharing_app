package mypackage.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/** Home page / file manager (AngularJS, see js/index.js); its data comes from FileController. */
@Controller
public class IndexController {

	@RequestMapping(value = "/index", method = RequestMethod.GET)
	public String getIndexPage(HttpServletRequest request) {
		Language.remember(request);
		return "index";
	}

}
