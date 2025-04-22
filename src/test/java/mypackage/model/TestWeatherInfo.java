package mypackage.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Map;

import org.junit.Test;

import mypackage.model.WeatherInfo;

public class TestWeatherInfo {
	
	private WeatherInfo weatherInfo = new WeatherInfo("https://api.open-meteo.com/v1/forecast?latitude=35.7721&longitude=-78.6386&current=temperature_2m,is_day,weather_code&temperature_unit=fahrenheit");
	
	@Test
	public void testJsonConvert() {
		
		assertEquals(weatherInfo.getWeathercodes().get("1").getDay().getDescription(),"Mainly Sunny");
		assertEquals(weatherInfo.getWeathercodes().get("1").getDay().getImage(),"http://openweathermap.org/img/wn/01d@2x.png");
		
		assertTrue(weatherInfo.getResponseMessage()!=null);
		assertTrue(weatherInfo.getWeatherResponse().get("current")!=null);
		assertTrue(((Map)weatherInfo.getWeatherResponse().get("current")).get("is_day")!=null);
		assertTrue(((Map)weatherInfo.getWeatherResponse().get("current")).get("temperature_2m")!=null);
		assertTrue(((Map)weatherInfo.getWeatherResponse().get("current")).get("weather_code")!=null);
		assertTrue(weatherInfo.getDescription()!= null);
		assertTrue(weatherInfo.getTemp()!=null);
		assertTrue(weatherInfo.getImage()!=null);
		
		
		
	}
	
	

}
