package dev.capri;

import dev.capri.core.Config;
import dev.capri.core.ConnectionTester;
import dev.capri.core.Provider;

import java.io.Console;
import java.util.Scanner;

/** Plain-text setup for terminals / headless machines (no Swing). */
public final class CliSetup {
    public static final String HELP = """
            CAPRI DECK 0.1.0-beta

            Usage: java -jar capri-deck-0.1.0-beta.jar [option]
              (no option)   open the graphical setup (falls back to text mode if headless)
              --cli         text-only setup, no UI
              --setup       force graphical setup even if already configured
              --voice       listen for "Hey Capri" + a spoken command (offline, Vosk)
              --help        show this help

            Text setup steps:
              1. Pick a provider: 1) Claude  2) ChatGPT  3) GitHub Copilot
              2. Create a key at the URL shown and paste it when asked
              3. Capri tests the key and saves it to the config file
            """;

    public static void run(Config cfg) {
        System.out.println("== CAPRI DECK // TEXT SETUP ==");
        Provider[] ps = Provider.values();
        for (int i = 0; i < ps.length; i++)
            System.out.printf("  %d) %s (%s)%n", i + 1, ps[i].label, ps[i].vendor);
        Scanner in = new Scanner(System.in);
        Provider p = null;
        while (p == null) {
            System.out.print("Choose provider [1-" + ps.length + "]: ");
            if (!in.hasNextLine()) return;
            try {
                int n = Integer.parseInt(in.nextLine().trim());
                if (n >= 1 && n <= ps.length) p = ps[n - 1];
            } catch (NumberFormatException ignored) { }
        }
        System.out.println("Create a key here: " + p.helpUrl);
        System.out.print("Paste " + p.credentialHint + ": ");
        Console con = System.console();
        String cred = con != null ? new String(con.readPassword()) : (in.hasNextLine() ? in.nextLine() : "");
        cred = cred.trim();
        if (cred.isEmpty()) { System.err.println("No credential entered."); System.exit(1); }
        System.out.println("> Jacking in...");
        ConnectionTester.Result r = ConnectionTester.test(p, cred);
        System.out.println("> " + r.message());
        if (!r.ok()) System.exit(1);
        try {
            cfg.provider = p;
            cfg.credential = cred;
            cfg.save();
            System.out.println("> Saved to " + Config.dir());
        } catch (Exception e) {
            System.err.println("Save failed: " + e.getMessage());
            System.exit(1);
        }
    }

    private CliSetup() { }
}
