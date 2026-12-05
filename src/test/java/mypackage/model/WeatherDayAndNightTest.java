package mypackage.model;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

public class WeatherDayAndNightTest {

	@Test
	public void newInstanceHasNoDayOrNight() {
		WeatherDayAndNight weather = new WeatherDayAndNight();

		assertNull(weather.getDay());
		assertNull(weather.getNight());
	}

	@Test
	public void storesDayAndNightWeather() {
		Weather day = new Weather();
		Weather night = new Weather();
		WeatherDayAndNight weather = new WeatherDayAndNight();
		weather.setDay(day);
		weather.setNight(night);

		assertSame(day, weather.getDay());
		assertSame(night, weather.getNight());
	}
}
