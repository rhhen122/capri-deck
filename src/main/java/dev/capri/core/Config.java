package dev.capri.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Properties;

/**
 * Stores setup results in ~/.capri/config.properties (%APPDATA%\Capri on Windows).
 * Beta: credentials are stored in a user-only-readable file, not an OS keychain.
 */
public final class Config {
    public Provider provider;
    public String credential;
    /** True when the user chose basic (non-AI) commands only. */
    public boolean basicOnly;
    /** Optional model override (blank = automatic). */
    public String model = "";

    public static Path dir() {
        String os = System.getProperty("os.name", "").toLowerCase();
        String appData = System.getenv("APPDATA");
        if (os.contains("win") && appData != null) return Path.of(appData, "Capri");
        return Path.of(System.getProperty("user.home"), ".capri");
    }

    private static Path file() { return dir().resolve("config.properties"); }

    public boolean hasAi() { return provider != null && credential != null && !credential.isBlank(); }
    public boolean isConfigured() { return basicOnly || hasAi(); }

    public static Config load() {
        Config c = new Config();
        Path f = file();
        if (Files.exists(f)) {
            try (var in = Files.newInputStream(f)) {
                Properties p = new Properties();
                p.load(in);
                String prov = p.getProperty("provider");
                if (prov != null) c.provider = Provider.valueOf(prov);
                c.credential = p.getProperty("credential");
                c.basicOnly = Boolean.parseBoolean(p.getProperty("basicOnly", "false"));
                c.model = p.getProperty("model", "");
            } catch (IOException | IllegalArgumentException ignored) { }
        }
        return c;
    }

    public void save() throws IOException {
        Files.createDirectories(dir());
        Properties p = new Properties();
        if (provider != null) p.setProperty("provider", provider.name());
        if (credential != null) p.setProperty("credential", credential);
        p.setProperty("basicOnly", Boolean.toString(basicOnly));
        p.setProperty("model", model == null ? "" : model);
        Path f = file();
        try (var out = Files.newOutputStream(f)) {
            p.store(out, "Capri Deck config");
        }
        try {
            Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException | IOException ignored) { /* Windows */ }
    }
}
