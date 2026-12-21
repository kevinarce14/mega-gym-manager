package com.megagym;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan // registra los records con @ConfigurationProperties
public class MegaGymBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(MegaGymBackendApplication.class, args);
	}

}
