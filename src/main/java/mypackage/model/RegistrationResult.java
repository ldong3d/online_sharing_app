package mypackage.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** JSON response to a registration attempt: {"success":true|false,"errors":[...]} */
public class RegistrationResult {

	private final boolean success;
	private final List<String> errors;

	private RegistrationResult(boolean success, List<String> errors) {
		this.success = success;
		this.errors = errors;
	}

	public static RegistrationResult succeeded() {
		return new RegistrationResult(true, Collections.<String>emptyList());
	}

	public static RegistrationResult failed(List<String> errors) {
		return new RegistrationResult(false, new ArrayList<String>(errors));
	}

	public static RegistrationResult failed(String error) {
		return failed(Collections.singletonList(error));
	}

	public boolean isSuccess() {
		return success;
	}

	public List<String> getErrors() {
		return Collections.unmodifiableList(errors);
	}
}
