package br.com.nevvesdev.marketguard.client;

import br.com.nevvesdev.marketguard.exception.LlmRateLimitException;
import br.com.nevvesdev.marketguard.exception.LlmTimeoutException;
import br.com.nevvesdev.marketguard.exception.LlmUnavailableException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class LlmGatewayClient {

    private final RestClient restClient;

    public LlmGatewayClient(@Qualifier("llmGatewayRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public String ask(String message) {
        LlmChatResponse response;
        try {
            response = restClient.post()
                    .uri("/api/v1/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new LlmChatRequest(message))
                    .retrieve()
                    .body(LlmChatResponse.class);
        } catch (HttpStatusCodeException ex) {
            int status = ex.getStatusCode().value();
            if (status == 429) {
                throw new LlmRateLimitException(ProviderFailures.retryAfter(ex.getResponseHeaders()));
            }
            throw new LlmUnavailableException("O gateway de LLM respondeu com erro " + status, ex);
        } catch (ResourceAccessException ex) {
            if (ProviderFailures.isTimeout(ex)) {
                throw new LlmTimeoutException(ex);
            }
            throw new LlmUnavailableException("Falha de comunicação com o gateway de LLM", ex);
        } catch (RestClientException ex) {
            throw new LlmUnavailableException("Resposta inválida do gateway de LLM", ex);
        }
        if (response == null || response.answer() == null || response.answer().isBlank()) {
            throw new LlmUnavailableException("O gateway de LLM retornou uma resposta vazia");
        }
        return response.answer().strip();
    }
}