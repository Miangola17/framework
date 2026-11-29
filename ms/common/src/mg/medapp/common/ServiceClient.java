package mg.medapp.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client HTTP + JSON entre services (timeout 5 s). Ajoute automatiquement la cle de service ("key").
 * Les services repondent {"error":"..."} (et eventuellement "errors":[...]) : converti en ServiceException.
 */
public final class ServiceClient {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    private ServiceClient() {}

    public static JsonElement get(String baseUrl, String path, Map<String, String> params) throws ServiceException {
        String url = baseUrl + path + "?" + encode(withKey(params));
        return send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5)).GET().build(), baseUrl);
    }

    public static JsonElement post(String baseUrl, String path, Map<String, String> params) throws ServiceException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(encode(withKey(params)))).build();
        return send(req, baseUrl);
    }

    private static Map<String, String> withKey(Map<String, String> params) {
        Map<String, String> m = new LinkedHashMap<>();
        if (params != null) m.putAll(params);
        m.put("key", AppConfig.apiKey());
        return m;
    }

    private static String encode(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (e.getValue() == null) continue; // parametre absent
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)).append('=')
              .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static JsonElement send(HttpRequest req, String baseUrl) throws ServiceException {
        HttpResponse<String> resp;
        try {
            resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ServiceException("Service injoignable : " + baseUrl, true);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("Appel interrompu", true);
        }
        if (resp.statusCode() != 200) throw new ServiceException("Service " + baseUrl + " : HTTP " + resp.statusCode(), true);
        JsonElement root;
        try {
            root = JsonParser.parseString(resp.body());
        } catch (RuntimeException e) {
            throw new ServiceException("Reponse illisible de " + baseUrl, true);
        }
        if (root.isJsonObject() && root.getAsJsonObject().has("error")) {
            JsonObject o = root.getAsJsonObject();
            List<String> errors = new ArrayList<>();
            if (o.has("errors") && o.get("errors").isJsonArray()) {
                JsonArray a = o.getAsJsonArray("errors");
                for (JsonElement el : a) errors.add(el.getAsString());
            }
            throw new ServiceException(o.get("error").getAsString(), false, errors);
        }
        return root;
    }
}
