package com.linkpulse;
import java.net.URI;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
final class UrlPolicy {
    private UrlPolicy() {}
    static String validate(String value) {
        try {
            if(value==null || value.length()>2048 || value.chars().anyMatch(ch->Character.isISOControl(ch)||Character.isWhitespace(ch)))
                throw new IllegalArgumentException();
            URI uri=URI.create(value);
            if(uri.getScheme()==null || !(uri.getScheme().equalsIgnoreCase("http")||uri.getScheme().equalsIgnoreCase("https"))
                || uri.getHost()==null || uri.getRawUserInfo()!=null || uri.getPort()>65535)
                throw new IllegalArgumentException();
            return uri.toASCIIString();
        } catch(IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use a valid HTTP or HTTPS URL, without credentials or whitespace");
        }
    }
    static String referrerHost(String value) {
        if(value==null || value.isBlank()) return "Direct / unknown";
        try {
            URI uri=URI.create(value);
            String host=uri.getHost();
            if(host!=null && host.length()<=253 && ("https".equalsIgnoreCase(uri.getScheme())||"http".equalsIgnoreCase(uri.getScheme())))
                return host.toLowerCase(Locale.ROOT);
        } catch(IllegalArgumentException ignored) { }
        return "Direct / unknown";
    }
}
