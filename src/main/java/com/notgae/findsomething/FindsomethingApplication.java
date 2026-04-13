package com.notgae.findsomething;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class FindsomethingApplication {

	public static void main(String[] args) {
		SpringApplication.run(FindsomethingApplication.class, args);
	}

}
