package mypackage.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeSet;

import org.junit.BeforeClass;
import org.junit.Test;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

public class WeatherCodeJsonTest {

	private static Map<String, WeatherDayAndNight> codes;

	@BeforeClass
	public static void parse() {
		Type type = new TypeToken<Map<String, WeatherDayAndNight>>() {
		}.getType();
		codes = new Gson().fromJson(WeatherCodeJson.weatherCodeJsonString, type);
	}

	@Test
	public void coversEveryOpenMeteoWmoWeatherCode() {
		TreeSet<Integer> expected = new TreeSet<Integer>(Arrays.asList(0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63,
				65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99));
		TreeSet<Integer> actual = new TreeSet<Integer>();
		for (String code : codes.keySet()) {
			actual.add(Integer.valueOf(code));
		}
		assertEquals(expected, actual);
	}

	@Test
	public void everyCodeHasDayAndNightDescriptionAndImage() {
		for (Map.Entry<String, WeatherDayAndNight> entry : codes.entrySet()) {
			for (Weather weather : Arrays.asList(entry.getValue().getDay(), entry.getValue().getNight())) {
				String code = entry.getKey();
				assertNotNull("code " + code, weather);
				assertFalse("description for " + code, weather.getDescription().trim().isEmpty());
				assertTrue("image for " + code, weather.getImage().startsWith("http://openweathermap.org/img/wn/"));
			}
		}
	}

	@Test
	public void dayAndNightImagesUseMatchingIconSuffix() {
		for (Map.Entry<String, WeatherDayAndNight> entry : codes.entrySet()) {
			assertTrue(entry.getKey(), entry.getValue().getDay().getImage().endsWith("d@2x.png"));
			assertTrue(entry.getKey(), entry.getValue().getNight().getImage().endsWith("n@2x.png"));
		}
	}

	@Test
	public void knownCodesHaveExpectedText() {
		assertEquals("Sunny", codes.get("0").getDay().getDescription());
		assertEquals("Clear", codes.get("0").getNight().getDescription());
		assertEquals("Mainly Sunny", codes.get("1").getDay().getDescription());
		assertEquals("Mainly Clear", codes.get("1").getNight().getDescription());
	}
}
