package mypackage.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.google.gson.Gson;

public class RegistrationResultTest {

	@Test
	public void succeededHasNoErrors() {
		RegistrationResult result = RegistrationResult.succeeded();

		assertTrue(result.isSuccess());
		assertTrue(result.getErrors().isEmpty());
	}

	@Test
	public void failedKeepsErrorsInOrder() {
		RegistrationResult result = RegistrationResult.failed(Arrays.asList("first", "second"));

		assertFalse(result.isSuccess());
		assertEquals(Arrays.asList("first", "second"), result.getErrors());
	}

	@Test
	public void failedCopiesTheErrorList() {
		List<String> errors = new ArrayList<String>(Arrays.asList("first"));
		RegistrationResult result = RegistrationResult.failed(errors);
		errors.add("added later");

		assertEquals(Arrays.asList("first"), result.getErrors());
	}

	@Test(expected = UnsupportedOperationException.class)
	public void errorsCannotBeModified() {
		RegistrationResult.failed("only").getErrors().add("more");
	}

	@Test
	public void serializesToTheJsonThePageReads() {
		assertEquals("{\"success\":true,\"errors\":[]}", new Gson().toJson(RegistrationResult.succeeded()));
		assertEquals("{\"success\":false,\"errors\":[\"Bad\"]}", new Gson().toJson(RegistrationResult.failed("Bad")));
	}
}
