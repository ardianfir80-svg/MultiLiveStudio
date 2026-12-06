package com.multilivestudio.app;

import java.net.URI;
import java.util.Locale;

/** Validation and composition helpers for manually configured RTMP destinations. */
public final class RtmpEndpoint {
    private RtmpEndpoint() { }

    public static boolean isValidServerUrl(String value) {
        if (value == null || value.trim().isEmpty()) return false;
        String input = value.trim();
        if (containsWhitespace(input)) return false;
        try {
            URI uri = new URI(input);
            String scheme = uri.getScheme();
            if (scheme == null) return false;
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (!"rtmp".equals(scheme) && !"rtmps".equals(scheme)) return false;
            if (uri.getHost() == null || uri.getHost().isEmpty()) return false;
            if (uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null) return false;
            int port = uri.getPort();
            return port == -1 || (port >= 1 && port <= 65535);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isValidEndpoint(String value) {
        if (value == null || value.trim().isEmpty() || containsWhitespace(value)) return false;
        try {
            URI uri = new URI(value.trim());
            String scheme = uri.getScheme();
            if (scheme == null) return false;
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (!"rtmp".equals(scheme) && !"rtmps".equals(scheme)) return false;
            if (uri.getHost() == null || uri.getHost().isEmpty()) return false;
            if (uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null) return false;
            int port = uri.getPort();
            return (port == -1 || (port >= 1 && port <= 65535))
                && uri.getRawPath() != null && uri.getRawPath().length() > 1;
        } catch (Exception e) {
            return false;
        }
    }

    public static String buildEndpoint(String server, String streamKey) {
        if (!isValidServerUrl(server) || streamKey == null) return null;
        String key = streamKey.trim();
        if (key.isEmpty() || containsWhitespace(key) || key.indexOf('?') >= 0 || key.indexOf('#') >= 0) return null;
        String base = server.trim().replaceAll("/+$", "");
        while (key.startsWith("/")) key = key.substring(1);
        if (key.isEmpty()) return null;
        String endpoint = base + "/" + key;
        return isValidEndpoint(endpoint) ? endpoint : null;
    }

    private static boolean containsWhitespace(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i)) || Character.isISOControl(value.charAt(i))) return true;
        }
        return false;
    }
}
