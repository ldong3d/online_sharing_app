package mypackage.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;

import org.junit.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;

import mypackage.model.WeatherInfo;

public class LoginControllerTest {

	@Test
	public void loginShowsLoginPageWithWeatherAndClearsRegistrationLeftovers() {
		loginController controller = new loginController();
		WeatherInfo weather = mock(WeatherInfo.class);
		ReflectionTestUtils.setField(controller, "wi", weather);

		MockHttpSession session = new MockHttpSession();
		String[] keys = { "firstname", "lastname", "email", "username", "password1", "password2", "errormessage" };
		for (String key : keys) {
			session.setAttribute(key, "value");
		}
		session.setAttribute("lang", "ch");
		ExtendedModelMap model = new ExtendedModelMap();

		assertEquals("login", controller.login(session, model));

		assertSame(weather, model.get("wi"));
		for (String key : keys) {
			assertNull(key + " should be removed", session.getAttribute(key));
		}
		assertEquals("unrelated attributes are kept", "ch", session.getAttribute("lang"));
	}
}
