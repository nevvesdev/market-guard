package br.com.nevvesdev.marketguard.model;

import java.util.regex.Pattern;

public enum AssetType {

    CRYPTO("^[A-Za-z0-9]{5,20}$"),
    STOCK("^[A-Za-z]{4}[0-9]{1,2}[A-Za-z]?$");

    private final Pattern pattern;

    AssetType(String regex) {
        this.pattern = Pattern.compile(regex);
    }

    public boolean accepts(String symbol) {
        return symbol != null && pattern.matcher(symbol).matches();
    }
}