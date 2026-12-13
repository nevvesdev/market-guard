package br.com.nevvesdev.marketguard.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LlmChatResponse(String answer) {
}