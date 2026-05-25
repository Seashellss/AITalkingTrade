package com.aidata.payment;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public record CallbackContext(Map<String, String> headers, byte[] rawBody, String contentType) {

    public CallbackContext {
        headers = headers == null ? Map.of() : normalizeHeaders(headers);
        rawBody = rawBody == null ? new byte[0] : rawBody;
    }

    public String header(String name) {
        return headers.get(name == null ? null : name.toLowerCase(Locale.ROOT));
    }

    private static Map<String, String> normalizeHeaders(Map<String, String> headers) {
        Map<String, String> normalized = new LinkedHashMap<>();
        headers.forEach((key, value) -> {
            if (key != null) {
                normalized.put(key.toLowerCase(Locale.ROOT), value);
            }
        });
        return Map.copyOf(normalized);
    }
}
