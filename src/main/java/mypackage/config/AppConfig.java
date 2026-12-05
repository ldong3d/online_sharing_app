package mypackage.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.zaxxer.hikari.HikariDataSource;

import mypackage.model.WeatherInfo;

/**
 * The two databases and the weather bean (replaces WEB-INF/spring-servlet.xml and
 * META-INF/context.xml). Both data sources are HikariCP connection pools; their
 * settings come from app.datasource.web.* and app.datasource.auth.* in
 * application.properties. Neither pool connects until it is first used.
 */
@Configuration
public class AppConfig {

	/** mywebdb: folders, files and blog posts. */
	@Bean
	@Primary
	@ConfigurationProperties("app.datasource.web")
	public DataSource webDataSource() {
		HikariDataSource ds = new HikariDataSource();
		ds.setPoolName("web");
		return ds;
	}

	/** authority: users and their roles, used for login and registration. */
	@Bean
	@ConfigurationProperties("app.datasource.auth")
	public DataSource authDataSource() {
		HikariDataSource ds = new HikariDataSource();
		ds.setPoolName("auth");
		return ds;
	}

	@Bean
	public WeatherInfo wi(@Value("${app.weather.url}") String url) {
		return new WeatherInfo(url);
	}
}
