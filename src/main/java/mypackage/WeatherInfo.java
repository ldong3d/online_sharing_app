package mypackage;

/**
 *
 * @author Carol Smith
 */
import java.io.*;
import java.lang.reflect.Type;
import java.net.*;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

public class WeatherInfo {
	private String temp;
	private String description;
	private String image;
	
	private Map<String, WeatherDayAndNight> weathercodes;
			

	

	private String responseMessage = "";

	@SuppressWarnings("unchecked")
	public WeatherInfo(String urlString) {
		try {
			GsonBuilder gson = new GsonBuilder();
		    Type collectionType = new TypeToken<Map<String,WeatherDayAndNight>>() {}.getType();
		    weathercodes = gson.create().fromJson(WeatherCodeJson.weatherCodeJsonString, collectionType);
			
			responseMessage = request(urlString);
		} catch (Exception e) {
		}
	}

	public String getTemp() {
		return temp;
	}

	public String getDescription() {
		return description;
	}

	public String getResponseMessage() {
		return responseMessage;
	}

	public String getImage() {
		return image;
	}
	
	public Map<String, WeatherDayAndNight> getWeathercodes() {
		return weathercodes;
	}

	private String request(String urlString) throws Exception {
		URL url = new URL(urlString);
		HttpURLConnection con = (HttpURLConnection) url.openConnection();
		con.setRequestMethod("GET");
		con.setDoInput(true);

		StringBuffer sb = new StringBuffer();
		String inString;

		InputStream ins = con.getInputStream();
		InputStreamReader reader = new InputStreamReader(ins);
		BufferedReader br = new BufferedReader(reader);

		while ((inString = br.readLine()) != null)
			sb.append(inString);
		br.close();

		return sb.toString();
	}

}
