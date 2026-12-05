package mypackage.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.google.gson.Gson;

public class RegistrationFormTest {

	@Test
	public void bindsTheJsonKeysThePageSends() {
		RegistrationForm form = new Gson().fromJson("{\"firstname\":\"Alice\",\"lastname\":\"Smith\","
				+ "\"email\":\"alice@example.com\",\"username\":\"alice\",\"password1\":\"p1\",\"password2\":\"p2\"}",
				RegistrationForm.class);

		assertEquals("Alice", form.getFirstname());
		assertEquals("Smith", form.getLastname());
		assertEquals("alice@example.com", form.getEmail());
		assertEquals("alice", form.getUsername());
		assertEquals("p1", form.getPassword1());
		assertEquals("p2", form.getPassword2());
	}

	@Test
	public void missingKeysStayNull() {
		RegistrationForm form = new Gson().fromJson("{}", RegistrationForm.class);

		assertNull(form.getFirstname());
		assertNull(form.getPassword1());
	}

	@Test
	public void settersAndGettersRoundTrip() {
		RegistrationForm form = new RegistrationForm();
		form.setFirstname("A");
		form.setLastname("B");
		form.setEmail("c@d.e");
		form.setUsername("f");
		form.setPassword1("g");
		form.setPassword2("h");

		assertEquals("A", form.getFirstname());
		assertEquals("B", form.getLastname());
		assertEquals("c@d.e", form.getEmail());
		assertEquals("f", form.getUsername());
		assertEquals("g", form.getPassword1());
		assertEquals("h", form.getPassword2());
	}
}
