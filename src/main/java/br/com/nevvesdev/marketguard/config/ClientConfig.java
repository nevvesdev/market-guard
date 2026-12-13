package br.com.nevvesdev.marketguard.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties({
        BinanceProperties.class,
        BrapiProperties.class,
        HttpProperties.class,
        CollectorProperties.class,
        LlmGatewayProperties.class,
        GuardrailProperties.class})
public class ClientConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    RestClient binanceRestClient(RestClient.Builder builder, BinanceProperties properties, HttpProperties http) {
        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory(http.connectTimeout(), http.readTimeout()))
                .build();
    }

    @Bean
    RestClient brapiRestClient(RestClient.Builder builder, BrapiProperties properties, HttpProperties http) {
        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory(http.connectTimeout(), http.readTimeout()))
                .build();
    }

    @Bean
    RestClient llmGatewayRestClient(RestClient.Builder builder, LlmGatewayProperties properties, HttpProperties http) {
        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory(http.connectTimeout(), properties.readTimeout()))
                .build();
    }

    private static ClientHttpRequestFactory requestFactory(Duration connectTimeout, Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(readTimeout);
        return factory;
    }
}