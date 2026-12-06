package mypackage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starts the web app on Boot's embedded Tomcat at http://localhost:8080/kanban_project/.
 * Configuration is in application.properties; "--spring.profiles.active=dev" runs
 * it on in-memory databases with a demo user, without MySQL.
 */
@SpringBootApplication
public class OldWebApp {

	public static void main(String[] args) {
		SpringApplication.run(OldWebApp.class, args);
	}
}
