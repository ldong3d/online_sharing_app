package mypackage.controller;

import javax.mail.Session;
import javax.mail.Message;
import javax.mail.Transport;

import javax.mail.internet.MimeMessage;
import javax.mail.internet.InternetAddress;

import java.util.Properties;
import java.util.Date;

public class SimpleMail {
	
	public static void sendSimpleMail(String smtp_server, String mail_to, String mail_from, String mail_subject, 
			String mail_message){
		try{
			Properties props = System.getProperties();
		      // -- Attaching to default Session, or we could start a new one --
		      props.put("mail.smtp.host", smtp_server);
		      Session session = Session.getDefaultInstance(props, null);
		      // -- Create a new message --
		      Message msg = new MimeMessage(session);
		      // -- Set the FROM and TO fields --
		      msg.setFrom(new InternetAddress(mail_from));
		      msg.setRecipients(Message.RecipientType.TO,
		        InternetAddress.parse(mail_to,true));
		      // -- We could include CC recipients too --
		      // if (cc != null)
		      // msg.setRecipients(Message.RecipientType.CC
		      // ,InternetAddress.parse(cc, false));
		      // -- Set the subject and body text --
		      msg.setSubject(mail_subject);
		      msg.setText(mail_message);
		      // -- Set some other header information --
		      msg.setHeader("X-Mailer", "example.com");
		      msg.setSentDate(new Date());
		      // -- Send the message --
		      Transport.send(msg);
		}
		catch(Exception e){}
		
	}

}
