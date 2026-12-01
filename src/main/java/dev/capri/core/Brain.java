package dev.capri.core;

/** Routes input: built-in commands first, then the connected AI (or a polite "don't know" in basic mode). */
public final class Brain {
    private static Config cfg;

    public static void init(Config c) { cfg = c; }

    public static String reply(String input) {
        String in = input == null ? "" : input.trim();
        if (in.isEmpty()) return "";
        boolean ai = cfg != null && cfg.hasAi();
        boolean forced = in.toLowerCase().startsWith("ask ");
        if (forced) in = in.substring(4).trim();
        else {
            String local = Commands.tryRun(in, !ai);
            if (local != null) return local;
        }
        if (ai) {
            try { return "> " + Ai.chat(cfg, in); }
            catch (Exception e) { return "> AI error: " + e.getMessage(); }
        }
        return forced ? "> I'm in basic mode, so I can't answer that. Connect an AI in setup (--setup) and ask again."
                : Commands.UNKNOWN;
    }

    private Brain() { }
}
