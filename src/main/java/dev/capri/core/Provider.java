package dev.capri.core;

/** Supported AI backends. */
public enum Provider {
    CLAUDE("Claude", "Anthropic", "API key (sk-ant-...)", "https://console.anthropic.com/settings/keys"),
    CHATGPT("ChatGPT", "OpenAI", "API key (sk-...)", "https://platform.openai.com/api-keys"),
    COPILOT("GitHub Copilot", "GitHub Models", "GitHub token (github_pat_... or ghp_...)", "https://github.com/settings/personal-access-tokens/new"),
    OLLAMA("Ollama (local)", "runs on this computer, free", "no key needed", "https://ollama.com/download");

    public final String label;
    public final String vendor;
    public final String credentialHint;
    public final String helpUrl;

    Provider(String label, String vendor, String credentialHint, String helpUrl) {
        this.label = label;
        this.vendor = vendor;
        this.credentialHint = credentialHint;
        this.helpUrl = helpUrl;
    }

    /** Guess the provider from the look of a pasted key (null if unrecognised). */
    public static Provider detect(String key) {
        String k = key.trim();
        if (k.startsWith("sk-ant-")) return CLAUDE;
        if (k.startsWith("sk-")) return CHATGPT;
        if (k.startsWith("github_pat_") || k.startsWith("ghp_") || k.startsWith("gho_") || k.startsWith("ghu_")) return COPILOT;
        return null;
    }
}
