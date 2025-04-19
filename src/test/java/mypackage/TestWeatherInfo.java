package mypackage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TestWeatherInfo {
	
	private WeatherInfo weatherInfo = new WeatherInfo("https://api.open-meteo.com/v1/forecast?latitude=35.7721&longitude=-78.6386&current=temperature_2m,is_day,weather_code&temperature_unit=fahrenheit");
	
	@Test
	public void testJsonConvert() {
		
		assertEquals(weatherInfo.getWeathercodes().get("1").getDay().getDescription(),"Mainly Sunny");
		assertEquals(weatherInfo.getWeathercodes().get("1").getDay().getImage(),"http://openweathermap.org/img/wn/01d@2x.png");
		
		assertTrue(weatherInfo.getResponseMessage()!=null);
		
		
	}
	
	

}
