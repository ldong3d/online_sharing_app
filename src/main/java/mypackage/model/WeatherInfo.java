package mypackage.model;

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
	
	private Map<String,?> weatherResponse;
	
	private String weatherCode;
			

	

	private String responseMessage = "";

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public WeatherInfo(String urlString) {
		try {
			GsonBuilder gson = new GsonBuilder();
		    Type collectionType = new TypeToken<Map<String,WeatherDayAndNight>>() {}.getType();
		    weathercodes = gson.create().fromJson(WeatherCodeJson.weatherCodeJsonString, collectionType);
			
			responseMessage = request(urlString);
			weatherResponse = new Gson().fromJson(responseMessage, Map.class);
			temp = (String)((Map)weatherResponse.get("current")).get("temperature_2m").toString();
			weatherCode = String.valueOf(((Double)((Map)weatherResponse.get("current")).get("weather_code")).intValue());
			if(((Map)weatherResponse.get("current")).get("is_day").equals(Double.valueOf("1.0"))){
				description = weathercodes.get(weatherCode).getDay().getDescription();
				image = weathercodes.get(weatherCode).getDay().getImage();
				
			} else {
				description = weathercodes.get(weatherCode).getNight().getDescription();
				image = weathercodes.get(weatherCode).getNight().getImage();
			}
		} catch (Exception e) {
		}
	}

	public Map<String, ?> getWeatherResponse() {
		return weatherResponse;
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
