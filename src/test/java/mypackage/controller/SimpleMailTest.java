package mypackage.controller;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

import java.util.concurrent.atomic.AtomicReference;

import javax.mail.Address;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

public class SimpleMailTest {

	private String originalSmtpHost;

	@Before
	public void rememberSmtpHost() {
		// SimpleMail writes mail.smtp.host into the JVM-wide system properties.
		originalSmtpHost = System.getProperty("mail.smtp.host");
	}

	@After
	public void restoreSmtpHost() {
		if (originalSmtpHost == null) {
			System.clearProperty("mail.smtp.host");
		} else {
			System.setProperty("mail.smtp.host", originalSmtpHost);
		}
	}

	@Test
	public void buildsAndSendsTheMessage() throws Exception {
		AtomicReference<Message> sent = new AtomicReference<Message>();
		try (MockedStatic<Transport> transport = mockStatic(Transport.class)) {
			transport.when(() -> Transport.send(any(Message.class)))
					.thenAnswer(invocation -> {
						sent.set(invocation.getArgument(0));
						return null;
					});

			SimpleMail.sendSimpleMail("smtp.example.com", "a@example.com, b@example.com", "from@example.com",
					"Subject line", "Body text");
		}

		Message message = sent.get();
		assertEquals("smtp.example.com", System.getProperty("mail.smtp.host"));
		assertArrayEquals(new Address[] { new InternetAddress("from@example.com") }, message.getFrom());
		assertArrayEquals(
				new Address[] { new InternetAddress("a@example.com"), new InternetAddress("b@example.com") },
				message.getRecipients(Message.RecipientType.TO));
		assertEquals("Subject line", message.getSubject());
		assertEquals("Body text", message.getContent());
		assertArrayEquals(new String[] { "example.com" }, message.getHeader("X-Mailer"));
	}

	@Test
	public void swallowsSendFailures() {
		try (MockedStatic<Transport> transport = mockStatic(Transport.class)) {
			transport.when(() -> Transport.send(any(Message.class))).thenThrow(new MessagingException("down"));

			SimpleMail.sendSimpleMail("smtp.example.com", "a@example.com", "from@example.com", "s", "b");
		}
		// no exception reaches the caller
	}

	@Test
	public void swallowsInvalidAddresses() {
		try (MockedStatic<Transport> transport = mockStatic(Transport.class)) {
			SimpleMail.sendSimpleMail("smtp.example.com", "not an address <<", "from@example.com", "s", "b");
			transport.verifyNoInteractions();
		}
	}
}
