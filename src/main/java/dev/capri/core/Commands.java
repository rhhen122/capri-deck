package dev.capri.core;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;
import java.util.function.Consumer;

/** Built-in commands that need no AI. Shared by the text shell, the console and voice. */
public final class Commands {
    public static final String UNKNOWN = "> Hmm, I don't know that one. Say help to see what I can do.";
    /** Called when a timer fires (the mascot shows it). */
    public static volatile Consumer<String> notifier = s -> System.out.println("> " + s);

    public static final String HELP = """
            Things I can do without any AI:
              time, date, day                 clock and calendar
              calc <maths>                    e.g. calc 12*(3+4)   or   what is 5 plus 7
              flip a coin, roll a die, roll d20, random number 1 to 50
              timer <n> seconds|minutes       e.g. timer 5 minutes   (I'll tell you when it's up)
              note <text>, notes, clear notes your private notes (saved on this computer)
              todo <text>, todos, done <n>    a simple to-do list
              open <app or website>           e.g. open calculator, open github.com
              search <text>, youtube <text>, wiki <text>, maps <place>
              weather <city>                  needs internet
              volume up|down|mute|<0-100>     system volume
              screenshot                      saves to your Desktop
              lock                            lock the screen
              battery, system, ip             info about this computer
              joke, sing, hello               small talk
              about, help, quit
            With an AI connected, anything else goes to the AI. Start a line with 'ask' to force it.
            """;

    private static final Random R = new Random();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final boolean WIN = System.getProperty("os.name", "").toLowerCase().contains("win");
    private static final boolean MAC = System.getProperty("os.name", "").toLowerCase().contains("mac");

    /** Backwards-compatible: always answers (unknown input gets the "don't know" message). */
    public static String run(String input) {
        String r = tryRun(input, true);
        return r != null ? r : UNKNOWN;
    }

    /** Returns null when the input isn't a built-in command (so an AI can take it). */
    public static String tryRun(String input, boolean smallTalk) {
        String in = input.trim().toLowerCase(Locale.ROOT).replaceAll("[.!?]+$", "");
        if (in.isEmpty()) return "";
        in = in.replaceFirst("^(please|capri|hey capri|can you|could you)[ ,]+", "").trim();
        String[] parts = in.split("\\s+", 2);
        String cmd = parts[0];
        String arg = parts.length > 1 ? parts[1].trim() : "";

        if (in.matches("^what('s| is) (the )?time.*") || in.equals("time") || in.equals("what time is it")) return "> " + LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"));
        if (in.matches("^what('s| is) (the |today'?s )?date.*") || in.equals("date")) return "> " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"));
        if (in.matches("^(what )?day( is it)?( today)?$")) return "> " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE"));
        if (in.matches(".*\\b(flip|toss)\\b.*\\bcoin\\b.*")) return "> " + (R.nextBoolean() ? "Heads!" : "Tails!");
        if (in.matches("^(roll (a )?)?(die|dice)$")) return "> You rolled a " + (R.nextInt(6) + 1);
        if (in.matches("^roll (a )?d\\d{1,4}$")) return "> You rolled a " + (R.nextInt(Math.max(1, Integer.parseInt(in.replaceAll("\\D", "")))) + 1);
        if (in.matches("^(random number|pick a number).*")) return random(in);

        switch (cmd) {
            case "help": case "commands": return HELP;
            case "about": return dev.capri.CliSetup.ABOUT;
            case "calc": case "calculate": case "math": return arg.isEmpty() ? "> calculate what?" : calc(arg);
            case "timer": case "remind": return timer(arg);
            case "note": return arg.isEmpty() ? "> note what?" : addLine("notes.txt", arg, "Noted.");
            case "notes": return listLines("notes.txt", "You have no notes.");
            case "todo": return arg.isEmpty() ? listLines("todo.txt", "Nothing on your list!") : addLine("todo.txt", arg, "Added to your list.");
            case "todos": return listLines("todo.txt", "Nothing on your list!");
            case "done": return done(arg);
            case "open": case "launch": case "start": return arg.isEmpty() ? "> open what?" : open(arg);
            case "search": case "google": return arg.isEmpty() ? "> search for what?" : web("https://duckduckgo.com/?q=", arg);
            case "youtube": return arg.isEmpty() ? "> search YouTube for what?" : web("https://www.youtube.com/results?search_query=", arg);
            case "wiki": case "wikipedia": return arg.isEmpty() ? "> look up what?" : web("https://en.wikipedia.org/w/index.php?search=", arg);
            case "maps": case "directions": return arg.isEmpty() ? "> where to?" : web("https://www.google.com/maps/search/", arg);
            case "weather": return weather(arg);
            case "volume": return volume(arg);
            case "screenshot": return screenshot();
            case "lock": return lock();
            case "battery": return battery();
            case "system": case "sysinfo": return system();
            case "ip": return ip();
            case "clear": if (arg.equals("notes")) return clear("notes.txt", "Notes cleared."); if (arg.equals("todos") || arg.equals("todo")) return clear("todo.txt", "List cleared."); break;
            default: break;
        }
        if (in.equals("what time is it in utc")) return "> " + java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("h:mm a")) + " UTC";
        if (in.matches("^what('s| is) [\\d(.].*")) return calc(in.replaceFirst("^what('s| is) ", ""));
        if (in.matches("^\\d[\\d\\s+\\-*/x().%^]*$")) return calc(in);
        if (in.contains("joke") || in.matches(".*\\b(sing|song)\\b.*")) { String c = Persona.chat(in); if (c != null && smallTalk) return "> " + c; }
        if (smallTalk) {
            String chat = Persona.chat(in);
            if (chat != null) return "> " + chat;
        }
        return null;
    }

    // ---------- helpers ----------

    private static String random(String in) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\D+(\\d+)").matcher(in);
        int lo = 1, hi = 100;
        if (m.find()) { lo = Integer.parseInt(m.group(1)); hi = Integer.parseInt(m.group(2)); }
        if (hi < lo) { int t = lo; lo = hi; hi = t; }
        return "> " + (lo + R.nextInt(hi - lo + 1));
    }

    private static String calc(String expr) {
        try {
            String e = expr.toLowerCase(Locale.ROOT).replace("plus", "+").replace("minus", "-").replace("times", "*")
                    .replace("multiplied by", "*").replace("divided by", "/").replace("over", "/").replace("x", "*")
                    .replace("^", "^").replace("percent of", "*0.01*").replaceAll("[=?]", "");
            double v = new Object() {
                int p = -1, c; final String s = e;
                void next() { do { c = ++p < s.length() ? s.charAt(p) : -1; } while (c == ' '); }
                boolean eat(int ch) { if (c == ch) { next(); return true; } return false; }
                double parse() { next(); double x = expr(); if (p < s.length()) throw new RuntimeException("?"); return x; }
                double expr() { double x = term(); for (;;) { if (eat('+')) x += term(); else if (eat('-')) x -= term(); else return x; } }
                double term() { double x = pow(); for (;;) { if (eat('*')) x *= pow(); else if (eat('/')) x /= pow(); else if (eat('%')) x %= pow(); else return x; } }
                double pow() { double x = unary(); if (eat('^')) x = Math.pow(x, pow()); return x; }
                double unary() {
                    if (eat('-')) return -unary();
                    if (eat('+')) return unary();
                    double x; int st = p;
                    if (eat('(')) { x = expr(); eat(')'); }
                    else if ((c >= '0' && c <= '9') || c == '.') { while ((c >= '0' && c <= '9') || c == '.') next(); x = Double.parseDouble(s.substring(st, p).trim()); }
                    else if (c >= 'a' && c <= 'z') {
                        while (c >= 'a' && c <= 'z') next();
                        String f = s.substring(st, p).trim();
                        if (f.equals("pi")) return Math.PI;
                        x = unary();
                        switch (f) { case "sqrt": return Math.sqrt(x); case "sin": return Math.sin(Math.toRadians(x)); case "cos": return Math.cos(Math.toRadians(x)); case "tan": return Math.tan(Math.toRadians(x)); case "log": return Math.log10(x); case "ln": return Math.log(x); case "abs": return Math.abs(x); default: throw new RuntimeException("?"); }
                    } else throw new RuntimeException("?");
                    return x;
                }
            }.parse();
            if (Double.isNaN(v) || Double.isInfinite(v)) return "> That doesn't compute.";
            return "> " + (v == Math.rint(v) && Math.abs(v) < 1e15 ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.6f", v).replaceAll("0+$", "").replaceAll("\\.$", ""));
        } catch (RuntimeException ex) {
            return "> I couldn't work that out. Try: calc 12*(3+4)";
        }
    }

    private static String timer(String arg) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:for |in )?(\\d+)\\s*(s|sec|secs|second|seconds|m|min|mins|minute|minutes|h|hr|hour|hours)\\b(.*)").matcher(arg);
        if (!m.find()) return "> Try: timer 5 minutes";
        long n = Long.parseLong(m.group(1));
        String u = m.group(2);
        long secs = u.startsWith("h") ? n * 3600 : u.startsWith("m") ? n * 60 : n;
        String what = m.group(3).trim().replaceFirst("^(to|that|about)\\s+", "");
        Thread t = new Thread(() -> {
            try { Thread.sleep(secs * 1000); } catch (InterruptedException e) { return; }
            notifier.accept(what.isEmpty() ? "Time's up! (" + m.group(1) + " " + u + ")" : "Reminder: " + what);
        }, "capri-timer");
        t.setDaemon(true);
        t.start();
        return "> Timer set for " + n + " " + u + (what.isEmpty() ? "." : " (" + what + ").");
    }

    private static Path file(String name) { return Config.dir().resolve(name); }

    private static String addLine(String name, String text, String ok) {
        try {
            Files.createDirectories(Config.dir());
            Files.writeString(file(name), text + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return "> " + ok;
        } catch (Exception e) { return "> Couldn't save: " + e.getMessage(); }
    }

    private static List<String> lines(String name) {
        try { return Files.isRegularFile(file(name)) ? Files.readAllLines(file(name)) : new ArrayList<>(); }
        catch (Exception e) { return new ArrayList<>(); }
    }

    private static String listLines(String name, String empty) {
        List<String> l = lines(name);
        if (l.isEmpty()) return "> " + empty;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.size(); i++) b.append(i + 1).append(". ").append(l.get(i)).append('\n');
        return b.toString().trim();
    }

    private static String done(String arg) {
        try {
            int n = Integer.parseInt(arg.trim());
            List<String> l = lines("todo.txt");
            if (n < 1 || n > l.size()) return "> There's no item " + n + ".";
            String gone = l.remove(n - 1);
            Files.write(file("todo.txt"), l);
            return "> Done: " + gone;
        } catch (Exception e) { return "> Say 'done 2' to tick off item 2."; }
    }

    private static String clear(String name, String ok) {
        try { Files.deleteIfExists(file(name)); return "> " + ok; } catch (Exception e) { return "> " + e.getMessage(); }
    }

    private static String web(String base, String q) {
        return open(base + URLEncoder.encode(q, StandardCharsets.UTF_8).replace("+", base.contains("maps") ? "%20" : "+"));
    }

    private static String weather(String city) {
        try {
            String u = "https://wttr.in/" + URLEncoder.encode(city, StandardCharsets.UTF_8).replace("+", "%20") + "?format=3";
            HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(u)).timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "curl/8").build(), HttpResponse.BodyHandlers.ofString());
            return r.statusCode() == 200 ? "> " + r.body().trim() : "> Couldn't get the weather (" + r.statusCode() + ").";
        } catch (Exception e) { return "> I couldn't reach the weather service. Are you online?"; }
    }

    private static String sh(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            p.waitFor();
            return out;
        } catch (Exception e) { return null; }
    }

    private static String volume(String arg) {
        try {
            if (MAC) {
                if (arg.equals("mute")) sh("osascript", "-e", "set volume with output muted");
                else if (arg.equals("unmute")) sh("osascript", "-e", "set volume without output muted");
                else if (arg.equals("up") || arg.equals("down")) {
                    int cur = Integer.parseInt(sh("osascript", "-e", "output volume of (get volume settings)").trim());
                    int nv = Math.max(0, Math.min(100, cur + (arg.equals("up") ? 15 : -15)));
                    sh("osascript", "-e", "set volume output volume " + nv);
                    return "> Volume " + nv + "%";
                } else if (arg.matches("\\d{1,3}")) {
                    int v = Math.min(100, Integer.parseInt(arg));
                    sh("osascript", "-e", "set volume output volume " + v);
                    return "> Volume " + v + "%";
                } else return "> Try: volume up, volume down, volume mute, or volume 40";
                return "> Done.";
            }
            if (WIN) return "> Volume control isn't supported on Windows yet.";
        } catch (Exception ignored) { }
        return "> Volume control isn't available here.";
    }

    private static String screenshot() {
        Path out = Path.of(System.getProperty("user.home"), "Desktop", "Capri-" + System.currentTimeMillis() / 1000 + ".png");
        try {
            if (MAC) { sh("screencapture", "-x", out.toString()); }
            else {
                java.awt.image.BufferedImage im = new java.awt.Robot().createScreenCapture(
                        new java.awt.Rectangle(java.awt.Toolkit.getDefaultToolkit().getScreenSize()));
                javax.imageio.ImageIO.write(im, "png", out.toFile());
            }
            return Files.exists(out) ? "> Saved " + out.getFileName() + " to your Desktop." : "> Couldn't take a screenshot (check screen-recording permission).";
        } catch (Exception e) { return "> Couldn't take a screenshot: " + e.getMessage(); }
    }

    private static String lock() {
        if (MAC) { sh("pmset", "displaysleepnow"); return "> Locking."; }
        if (WIN) { sh("rundll32.exe", "user32.dll,LockWorkStation"); return "> Locking."; }
        return "> Lock isn't supported here.";
    }

    private static String battery() {
        if (MAC) {
            String o = sh("pmset", "-g", "batt");
            if (o != null) { java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)%;\\s*([\\w ]+)").matcher(o); if (m.find()) return "> Battery " + m.group(1) + "% (" + m.group(2).trim() + ")"; }
            return "> No battery found.";
        }
        if (WIN) {
            String o = sh("powershell", "-NoProfile", "-Command", "(Get-CimInstance Win32_Battery).EstimatedChargeRemaining");
            return o != null && o.matches("\\d+") ? "> Battery " + o + "%" : "> No battery found.";
        }
        return "> Battery info isn't available here.";
    }

    private static String system() {
        Runtime rt = Runtime.getRuntime();
        return "> " + System.getProperty("os.name") + " " + System.getProperty("os.version") + ", " + System.getProperty("os.arch")
                + ", " + rt.availableProcessors() + " cores, Java " + System.getProperty("java.version");
    }

    private static String ip() {
        try {
            HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create("https://api.ipify.org")).timeout(Duration.ofSeconds(8)).build(), HttpResponse.BodyHandlers.ofString());
            return "> Public IP: " + r.body().trim();
        } catch (Exception e) { return "> Couldn't reach the internet."; }
    }

    private static String open(String target) {
        try {
            if (target.matches("^(https?://)?[\\w.-]+\\.[a-z]{2,}(/.*)?$") || target.startsWith("http")) {
                String url = target.startsWith("http") ? target : "https://" + target;
                Desktop.getDesktop().browse(URI.create(url));
                return "> opening " + (url.length() > 60 ? url.substring(0, 57) + "..." : url);
            }
            ProcessBuilder pb = WIN ? new ProcessBuilder("cmd", "/c", "start", "", target) : new ProcessBuilder("open", "-a", target);
            Process p = pb.redirectErrorStream(true).start();
            return p.waitFor() == 0 ? "> launched " + target : "> couldn't find an app called '" + target + "'";
        } catch (Exception e) {
            return "> failed: " + e.getMessage();
        }
    }

    public static void shell() {
        System.out.println("== CAPRI DECK // SHELL == type 'help', 'quit' to exit");
        Config c = Config.load();
        Brain.init(c);
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("capri> ");
            if (!sc.hasNextLine()) return;
            String line = sc.nextLine().trim();
            if (line.equalsIgnoreCase("quit") || line.equalsIgnoreCase("exit")) return;
            String out = Brain.reply(line);
            if (!out.isEmpty()) System.out.println(out);
        }
    }

    private Commands() { }
}
