package dev.capri.core;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Scanner;

/** Basic built-in commands that need no AI. Shared by the text shell and voice. */
public final class Commands {
    public static final String HELP = """
            Basic commands (no AI):
              help              this list
              time / date       current time or date
              open <app|url>    launch an app (e.g. 'open calculator') or website
              search <text>     web search in your browser
              about             credits
              quit              leave the shell
            """;

    public static String run(String input) {
        String in = input.trim().toLowerCase(Locale.ROOT).replaceAll("[.!?]+$", "");
        if (in.isEmpty()) return "";
        String[] parts = in.split("\\s+", 2);
        String arg = parts.length > 1 ? parts[1].trim() : "";
        String chat = Persona.chat(in);
        if (chat != null) return "> " + chat;
        switch (parts[0]) {
            case "help": return HELP;
            case "time": case "what": 
                if (parts[0].equals("what") && !in.contains("time")) break;
                return "> " + LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"));
            case "date": return "> " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"));
            case "about": return dev.capri.CliSetup.ABOUT;
            case "open": case "launch": case "start":
                return arg.isEmpty() ? "> open what?" : open(arg);
            case "search": case "google":
                return arg.isEmpty() ? "> search for what?" : open("https://duckduckgo.com/?q="
                        + URLEncoder.encode(arg, StandardCharsets.UTF_8));
            default: break;
        }
        return "> Hmm, I don't know that one yet. Say help to see what I can do.";
    }

    private static String open(String target) {
        try {
            if (target.matches("^(https?://)?[\\w.-]+\\.[a-z]{2,}(/.*)?$")) {
                String url = target.startsWith("http") ? target : "https://" + target;
                Desktop.getDesktop().browse(URI.create(url));
                return "> opening " + url;
            }
            String os = System.getProperty("os.name", "").toLowerCase();
            ProcessBuilder pb = os.contains("win")
                    ? new ProcessBuilder("cmd", "/c", "start", "", target)
                    : new ProcessBuilder("open", "-a", target);
            Process p = pb.redirectErrorStream(true).start();
            return p.waitFor() == 0 ? "> launched " + target : "> couldn't find an app called '" + target + "'";
        } catch (Exception e) {
            return "> failed: " + e.getMessage();
        }
    }

    public static void shell() {
        System.out.println("== CAPRI DECK // BASIC SHELL (no AI) == type 'help', 'quit' to exit");
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("capri> ");
            if (!sc.hasNextLine()) return;
            String line = sc.nextLine().trim();
            if (line.equalsIgnoreCase("quit") || line.equalsIgnoreCase("exit")) return;
            String out = run(line);
            if (!out.isEmpty()) System.out.println(out);
        }
    }

    private Commands() { }
}
