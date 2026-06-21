package com.reckless.bank.recklessbank;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RecklessbankApplication {
	private static final Logger LOG = LoggerFactory.getLogger(RecklessbankApplication.class);

	public static void main(String[] args) {
		LOG.info("Starting Reckless Bank Application");
		SpringApplication.run(RecklessbankApplication.class, args);
	}

}
