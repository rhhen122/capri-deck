package dev.capri.core;

import java.util.List;
import java.util.Random;

/** Capri's personality: short, upbeat, slightly chaotic replies for small talk. */
public final class Persona {
    private static final Random R = new Random();
    private static final List<String> JOKES = List.of(
            "Why did the netrunner cross the road? To hack the other side.",
            "I'd tell you a UDP joke, but you might not get it.",
            "My therapist says I have trust issues with chrome. I said, prove it.",
            "There are only ten kinds of people in Night City: those who read binary and those who get flatlined.");
    private static final List<String> SONG = List.of(
            "La la la, neon lights tonight, we're running through the city, everything is alright!",
            "Dum da dum, chrome and glitter, I'm a little off key but I'm still a hitter!");

    public static String chat(String in) {
        if (in.matches("^(hi|hello|hey|yo|sup)( there| capri)?$")) return pick("Hey, choom!", "Hi hi! What are we getting into?", "Yo! Ready when you are.");
        if (in.contains("how are you")) return "Running hot and feeling neon. You?";
        if (in.contains("your name") || in.contains("who are you")) return "I'm Capri, your desktop deck. Nice to meet you!";
        if (in.contains("thank")) return pick("Anytime, choom!", "You got it!", "Easy.");
        if (in.contains("joke")) return pick(JOKES);
        if (in.contains("sing") || in.contains("song")) return pick(SONG);
        if (in.contains("love you")) return "Aww. Stop it, you'll short my circuits.";
        if (in.matches("^(bye|goodbye|see you|good night)$")) return "Later, choom. Stay out of trouble.";
        return null;
    }

    private static String pick(String... a) { return a[R.nextInt(a.length)]; }
    private static String pick(List<String> a) { return a.get(R.nextInt(a.size())); }

    private Persona() { }
}
