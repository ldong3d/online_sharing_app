package mypackage.controller;

import java.util.TimerTask;


public class IPChecker extends TimerTask {
	
	public void run(){
		SimpleMail.sendSimpleMail("mail.earthlink.net", "recipient@example.com", "sender@example.com",
				"IPChecker_email", "Please find IP information at email source!");	
	}

}
