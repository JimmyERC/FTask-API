package com.jimmyerc.ftask.shared.infrastructure.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ClockConfig {

	/** Single source of "now", so tests can replace it. */
	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

}
