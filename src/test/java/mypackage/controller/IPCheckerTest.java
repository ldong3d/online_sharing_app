package mypackage.controller;

import static org.mockito.Mockito.mockStatic;

import org.junit.Test;
import org.mockito.MockedStatic;

public class IPCheckerTest {

	@Test
	public void runSendsTheIpCheckerEmail() {
		try (MockedStatic<SimpleMail> mail = mockStatic(SimpleMail.class)) {
			new IPChecker().run();

			mail.verify(() -> SimpleMail.sendSimpleMail("mail.earthlink.net", "recipient@example.com",
					"sender@example.com", "IPChecker_email", "Please find IP information at email source!"));
		}
	}
}
