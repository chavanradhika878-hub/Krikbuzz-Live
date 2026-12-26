package com.krikbuzz.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class KrikbuzzBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(KrikbuzzBackendApplication.class, args);
	}

}
