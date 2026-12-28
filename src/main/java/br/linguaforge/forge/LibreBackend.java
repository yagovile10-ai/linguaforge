package br.linguaforge.forge;

import br.linguaforge.core.Backend;
import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

final class LibreBackend implements Backend {
    private final String url, target;
    LibreBackend(String url, String target) { this.url = url; this.target = target; }

    @Override
    public String translate(String english) throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("q", english);
        body.addProperty("source", "en");
        body.addProperty("target", target);
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(30000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        try (OutputStream o = c.getOutputStream()) {
            o.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        try (Reader r = new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(r).getAsJsonObject().get("translatedText").getAsString();
        }
    }
}
