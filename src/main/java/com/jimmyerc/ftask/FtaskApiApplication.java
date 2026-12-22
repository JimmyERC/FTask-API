package com.jimmyerc.ftask;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FtaskApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(FtaskApiApplication.class, args);
	}

}
