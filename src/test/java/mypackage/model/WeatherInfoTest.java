package mypackage.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.Timeout;

import com.sun.net.httpserver.HttpServer;

/**
 * Serves canned open-meteo responses from a local HTTP server, so the test
 * runs offline and gives the same result every time.
 */
public class WeatherInfoTest {

	/** WeatherInfo has no network timeouts, so stop any test that hangs instead of blocking the build. */
	@Rule
	public final Timeout timeout = Timeout.seconds(10);

	private HttpServer server;
	private volatile int status = 200;
	private volatile String body;
	private volatile String lastQuery;

	@Before
	public void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/v1/forecast", exchange -> {
			lastQuery = exchange.getRequestURI().getQuery();
			byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(status, bytes.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(bytes);
			}
		});
		server.start();
	}

	@After
	public void stopServer() {
		server.stop(0);
	}

	private String url() {
		return "http://127.0.0.1:" + server.getAddress().getPort()
				+ "/v1/forecast?latitude=35.7721&longitude=-78.6386&current=temperature_2m,is_day,weather_code";
	}

	private static String current(String temperature, int isDay, int weatherCode) {
		return "{\"latitude\":35.77,\"current\":{\"time\":\"2026-12-05T10:00\",\"temperature_2m\":" + temperature
				+ ",\"is_day\":" + isDay + ",\"weather_code\":" + weatherCode + "}}";
	}

	@Test
	public void daytimeWeatherUsesDayDescriptionAndImage() {
		body = current("72.5", 1, 1);

		WeatherInfo info = new WeatherInfo(url());

		assertEquals("72.5", info.getTemp());
		assertEquals("Mainly Sunny", info.getDescription());
		assertEquals("http://openweathermap.org/img/wn/01d@2x.png", info.getImage());
		assertEquals(body, info.getResponseMessage());
		assertNotNull(info.getWeatherResponse().get("current"));
		assertEquals("latitude=35.7721&longitude=-78.6386&current=temperature_2m,is_day,weather_code", lastQuery);
	}

	@Test
	public void nighttimeWeatherUsesNightDescriptionAndImage() {
		body = current("40.1", 0, 1);

		WeatherInfo info = new WeatherInfo(url());

		assertEquals("40.1", info.getTemp());
		assertEquals("Mainly Clear", info.getDescription());
		assertEquals("http://openweathermap.org/img/wn/01n@2x.png", info.getImage());
	}

	@Test
	public void wholeNumberTemperatureIsFormattedAsDouble() {
		body = current("70", 1, 0);

		WeatherInfo info = new WeatherInfo(url());

		assertEquals("70.0", info.getTemp());
		assertEquals("Sunny", info.getDescription());
	}

	@Test
	public void weatherCodeTableIsLoadedRegardlessOfResponse() {
		body = current("70", 1, 0);

		WeatherInfo info = new WeatherInfo(url());

		assertEquals(28, info.getWeathercodes().size());
		assertEquals("Mainly Sunny", info.getWeathercodes().get("1").getDay().getDescription());
	}

	@Test
	public void unknownWeatherCodeLeavesDescriptionEmptyButKeepsTemperature() {
		body = current("65", 1, 4);

		WeatherInfo info = new WeatherInfo(url());

		assertEquals("65.0", info.getTemp());
		assertNull(info.getDescription());
		assertNull(info.getImage());
	}

	@Test
	public void serviceErrorLeavesWeatherEmptyWithoutThrowing() {
		// an error status, rather than a stopped server, so no other program can grab the port
		status = 503;
		body = "{\"error\":true,\"reason\":\"Service unavailable\"}";

		WeatherInfo info = new WeatherInfo(url());

		assertEquals("", info.getResponseMessage());
		assertNull(info.getTemp());
		assertNull(info.getDescription());
		assertNotNull(info.getWeathercodes());
	}

	@Test
	public void malformedResponseLeavesWeatherEmptyWithoutThrowing() {
		body = "not json";

		WeatherInfo info = new WeatherInfo(url());

		assertNull(info.getTemp());
		assertNull(info.getDescription());
	}
}
