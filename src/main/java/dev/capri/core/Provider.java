package dev.capri.core;

/** Supported AI backends. */
public enum Provider {
    CLAUDE("Claude", "Anthropic", "API key (sk-ant-...)", "https://console.anthropic.com/settings/keys"),
    CHATGPT("ChatGPT", "OpenAI", "API key (sk-...)", "https://platform.openai.com/api-keys"),
    COPILOT("GitHub Copilot", "GitHub", "GitHub token (gho_/ghp_...)", "https://github.com/settings/tokens");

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
}
