package dev.capri.voice;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Detects "hey capri" in a transcript and extracts the command.
 * The small speech model has no word "capri", so it tends to hear things like
 * "they could pre"; we match "hey"-like words followed by 1-2 words that sound like "capri".
 */
public final class WakeWord {
    private static final Set<String> HEY = Set.of("hey", "hay", "hi", "they", "okay", "ok", "a", "hate", "he", "hey,");
    private static final Pattern NAME = Pattern.compile(
            "^(cap|kap|cop|cab|cub|cup|could|cap'n)?(r[ie]e?|pr[ie]e?|pry|pre|cry|pri|ri|rey|ray)$|^(capri|kapri|copri|caprie|capree|cabri|capris?)$");

    public static Optional<String> extract(String transcript) {
        if (transcript == null) return Optional.empty();
        String[] w = transcript.toLowerCase(Locale.ROOT).replaceAll("[^a-z' ]", " ").trim().split("\\s+");
        for (int i = 0; i < w.length; i++) {
            if (!HEY.contains(w[i])) continue;
            for (int len = 1; len <= 2 && i + 1 + len <= w.length; len++) {
                String name = String.join("", Arrays.copyOfRange(w, i + 1, i + 1 + len));
                if (len == 1 ? name.matches("capri|kapri|copri|caprie|capree|cabri|capris?")
                             : NAME.matcher(name).matches() && name.length() >= 4) {
                    return Optional.of(String.join(" ", Arrays.copyOfRange(w, i + 1 + len, w.length)).trim());
                }
            }
        }
        return Optional.empty();
    }

    private WakeWord() { }
}
