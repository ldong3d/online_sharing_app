package mypackage.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import mypackage.model.WeatherInfo;

/**
 * Current weather as JSON for the AngularJS login page.
 * Lives under /weather/*, which web.xml leaves open to visitors who are not logged in.
 */
@Controller
public class WeatherController {

	@Autowired
	private WeatherInfo wi;

	@RequestMapping(value = "/weather/current", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public Map<String, String> current() {
		Map<String, String> weather = new LinkedHashMap<String, String>();
		weather.put("temp", wi.getTemp());
		weather.put("description", wi.getDescription());
		weather.put("image", wi.getImage());
		return weather;
	}
}
