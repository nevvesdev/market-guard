package br.com.nevvesdev.marketguard.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Clock;

@Configuration
@EnableConfigurationProperties({BinanceProperties.class, BrapiProperties.class, HttpProperties.class, CollectorProperties.class})
public class ClientConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    RestClient binanceRestClient(RestClient.Builder builder, BinanceProperties properties, HttpProperties http) {
        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory(http))
                .build();
    }

    @Bean
    RestClient brapiRestClient(RestClient.Builder builder, BrapiProperties properties, HttpProperties http) {
        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory(http))
                .build();
    }

    private static ClientHttpRequestFactory requestFactory(HttpProperties http) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(http.connectTimeout())
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(http.readTimeout());
        return factory;
    }
}