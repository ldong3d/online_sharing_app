package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.google.gson.Gson;

import mypackage.model.WeatherInfo;

public class WeatherControllerTest {

	private WeatherInfo weather;
	private MockMvc mvc;

	@Before
	public void setUp() {
		WeatherController controller = new WeatherController();
		weather = mock(WeatherInfo.class);
		ReflectionTestUtils.setField(controller, "wi", weather);
		// Gson, as the app uses (spring.http.converters.preferred-json-mapper=gson)
		mvc = MockMvcBuilders.standaloneSetup(controller)
				.setMessageConverters(new org.springframework.http.converter.json.GsonHttpMessageConverter()).build();
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> getJson() throws Exception {
		MvcResult result = mvc.perform(get("/weather/current")).andReturn();
		assertEquals(200, result.getResponse().getStatus());
		assertTrue(result.getResponse().getContentType().startsWith("application/json"));
		return new Gson().fromJson(result.getResponse().getContentAsString(), Map.class);
	}

	@Test
	public void returnsTemperatureDescriptionAndImage() throws Exception {
		when(weather.getTemp()).thenReturn("72.5");
		when(weather.getDescription()).thenReturn("Mainly Sunny");
		when(weather.getImage()).thenReturn("http://openweathermap.org/img/wn/01d@2x.png");

		Map<String, Object> json = getJson();

		assertEquals("72.5", json.get("temp"));
		assertEquals("Mainly Sunny", json.get("description"));
		assertEquals("http://openweathermap.org/img/wn/01d@2x.png", json.get("image"));
		assertEquals(3, json.size());
	}

	@Test
	public void unavailableWeatherLeavesFieldsOut() throws Exception {
		// WeatherInfo leaves its fields null when the weather service could not be reached
		Map<String, Object> json = getJson();

		assertFalse(json.containsKey("temp"));
	}
}
