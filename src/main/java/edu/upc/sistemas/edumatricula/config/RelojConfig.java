package edu.upc.sistemas.edumatricula.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class RelojConfig {

    @Bean
    Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
