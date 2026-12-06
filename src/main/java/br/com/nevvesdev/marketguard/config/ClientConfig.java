package br.com.nevvesdev.marketguard.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(BinanceProperties.class)
public class ClientConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}