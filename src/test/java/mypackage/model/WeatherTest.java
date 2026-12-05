package mypackage.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class WeatherTest {

	@Test
	public void newWeatherIsEmpty() {
		Weather weather = new Weather();

		assertNull(weather.getDescription());
		assertNull(weather.getImage());
	}

	@Test
	public void storesDescriptionAndImage() {
		Weather weather = new Weather();
		weather.setDescription("Sunny");
		weather.setImage("http://example.com/sun.png");

		assertEquals("Sunny", weather.getDescription());
		assertEquals("http://example.com/sun.png", weather.getImage());
	}
}
