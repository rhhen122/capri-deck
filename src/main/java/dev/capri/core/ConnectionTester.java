package dev.capri.core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Verifies a credential with a cheap authenticated read call. */
public final class ConnectionTester {
    public record Result(boolean ok, String message) { }

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    public static Result test(Provider p, String credential) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder().timeout(Duration.ofSeconds(15)).GET();
            switch (p) {
                case CLAUDE -> b.uri(URI.create("https://api.anthropic.com/v1/models"))
                        .header("x-api-key", credential)
                        .header("anthropic-version", "2023-06-01");
                case CHATGPT -> b.uri(URI.create("https://api.openai.com/v1/models"))
                        .header("Authorization", "Bearer " + credential);
                case OLLAMA -> b.uri(URI.create("http://localhost:11434/api/tags"));
                case COPILOT -> b.uri(URI.create("https://api.github.com/user"))
                        .header("Authorization", "Bearer " + credential)
                        .header("Accept", "application/vnd.github+json");
            }
            HttpResponse<Void> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.discarding());
            int s = r.statusCode();
            if (s >= 200 && s < 300) return new Result(true, "LINK ESTABLISHED // " + p.label);
            if (s == 401 || s == 403) return new Result(false, "ACCESS DENIED (" + s + ") // check your credential");
            return new Result(false, "UNEXPECTED RESPONSE (" + s + ")");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Result(false, "INTERRUPTED");
        } catch (Exception e) {
            return new Result(false, p == Provider.OLLAMA ? "OLLAMA NOT RUNNING // install it from ollama.com and start it"
                    : "NO SIGNAL // " + e.getClass().getSimpleName());
        }
    }
}
