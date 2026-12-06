package br.com.nevvesdev.marketguard.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiResponse(List<BrapiQuote> results) {
}