package br.com.nevvesdev.marketguard.model;

public record GuardrailViolation(GuardrailRule rule, String detail) {
}