package com.wastewise.util;

/** Reads configuration from environment variables (12-factor style) with local defaults. */
public final class Config {
    private Config() {}
    public static String get(String key, String def) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? def : v.trim();
    }
}
