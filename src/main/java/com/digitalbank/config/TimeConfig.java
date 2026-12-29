package com.digitalbank.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

    /** Horloge injectable : les échéances et expirations deviennent testables. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
