package dev.capri.core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Chat with the connected provider (Claude, ChatGPT, GitHub Models, or a local Ollama). */
public final class Ai {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final String SYSTEM = "You are Capri, a cheerful, slightly chaotic cyberpunk desktop companion. "
            + "Your replies appear in a tiny text box, so answer in one to three short sentences unless asked for more.";
    private static final List<String[]> history = new ArrayList<>();
    private static String cachedModel;

    public static synchronized String chat(Config cfg, String user) throws Exception {
        history.add(new String[]{"user", user});
        while (history.size() > 12) history.remove(0);
        try {
            String reply = switch (cfg.provider) {
                case CLAUDE -> claude(cfg);
                case CHATGPT -> openAi(cfg, "https://api.openai.com/v1/chat/completions", "gpt-4o-mini");
                case COPILOT -> openAi(cfg, "https://models.github.ai/inference/chat/completions", "openai/gpt-4o-mini");
                case OLLAMA -> openAi(cfg, "http://localhost:11434/v1/chat/completions", ollamaModel());
            };
            history.add(new String[]{"assistant", reply});
            return reply.trim();
        } catch (Exception e) {
            history.remove(history.size() - 1);
            throw e;
        }
    }

    public static synchronized void forget() { history.clear(); }

    private static String model(Config cfg, String fallback) {
        return cfg.model != null && !cfg.model.isBlank() ? cfg.model.trim() : fallback;
    }

    private static String messages(boolean withSystem) {
        StringBuilder b = new StringBuilder("[");
        if (withSystem) b.append("{\"role\":\"system\",\"content\":").append(Json.q(SYSTEM)).append("},");
        for (String[] m : history)
            b.append("{\"role\":\"").append(m[0]).append("\",\"content\":").append(Json.q(m[1])).append("},");
        b.setLength(b.length() - 1);
        return b.append(']').toString();
    }

    private static String claude(Config cfg) throws Exception {
        String model = model(cfg, null);
        if (model == null) {
            if (cachedModel == null) {
                Object r = Json.parse(send(HttpRequest.newBuilder(URI.create("https://api.anthropic.com/v1/models"))
                        .header("x-api-key", cfg.credential).header("anthropic-version", "2023-06-01").GET()));
                Object id = Json.get(r, "data", 0, "id");
                cachedModel = id instanceof String s ? s : "claude-sonnet-4-5";
            }
            model = cachedModel;
        }
        String body = "{\"model\":" + Json.q(model) + ",\"max_tokens\":400,\"system\":" + Json.q(SYSTEM)
                + ",\"messages\":" + messages(false) + "}";
        Object r = Json.parse(send(HttpRequest.newBuilder(URI.create("https://api.anthropic.com/v1/messages"))
                .header("x-api-key", cfg.credential).header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body))));
        Object t = Json.get(r, "content", 0, "text");
        if (t instanceof String s) return s;
        throw new Exception("empty reply");
    }

    private static String openAi(Config cfg, String url, String defModel) throws Exception {
        String body = "{\"model\":" + Json.q(model(cfg, defModel)) + ",\"max_tokens\":400,\"messages\":" + messages(true) + "}";
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).header("content-type", "application/json");
        if (cfg.provider != Provider.OLLAMA) b.header("Authorization", "Bearer " + cfg.credential);
        Object r = Json.parse(send(b.POST(HttpRequest.BodyPublishers.ofString(body))));
        Object t = Json.get(r, "choices", 0, "message", "content");
        if (t instanceof String s) return s;
        throw new Exception("empty reply");
    }

    private static String ollamaModel() throws Exception {
        Object r = Json.parse(send(HttpRequest.newBuilder(URI.create("http://localhost:11434/api/tags")).GET()));
        Object n = Json.get(r, "models", 0, "name");
        if (n instanceof String s) return s;
        throw new Exception("Ollama has no models yet. Run: ollama pull llama3.2");
    }

    private static String send(HttpRequest.Builder b) throws Exception {
        HttpResponse<String> r = HTTP.send(b.timeout(Duration.ofSeconds(60)).build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() / 100 == 2) return r.body();
        String msg = "HTTP " + r.statusCode();
        try {
            Object m = Json.get(Json.parse(r.body()), "error", "message");
            if (m instanceof String s) msg += ": " + s;
        } catch (Exception ignored) { }
        throw new Exception(msg);
    }

    private Ai() { }
}
