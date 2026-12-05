package mypackage.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * Picture page (AngularJS, see js/viewpicture.js). The picture list comes from
 * /pictures and the image itself from /getpicture.do.
 */
@Controller
public class ViewPictureController {

	@RequestMapping(value = "/viewpicture.do", method = RequestMethod.GET)
	public String getViewPicturePage(HttpServletRequest request) {
		Language.remember(request);
		return "viewpicture";
	}

}
