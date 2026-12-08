package com.mira.core.service;

import com.mira.core.api.DiagnosticReport;
import com.mira.core.api.ModuleHealth;
import com.mira.core.api.ModuleRegistry;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;
import java.util.logging.*;
import java.util.regex.Pattern;

/** Temporary, plugin-local filtering; never changes the root logger or runtime logging. */
public final class CoreStartupReport implements AutoCloseable {
    private static final Pattern ROUTINE = Pattern.compile(
        "^(?:Enabling Valkyria[^\\s]* v[^\\s]+|(?:Valkyria|Mira)[A-Za-z0-9_ -]+(?: v[^\\s]+)? (?:enabled|online|ready|started|loaded)(?:[.!]| with | \\(|:|$).*)$",
        Pattern.CASE_INSENSITIVE);
    private final JavaPlugin core;
    private final Map<Logger, Hook> hooks = new IdentityHashMap<>();
    private final Map<String, Integer> warnings = new LinkedHashMap<>();
    private int warningOverflow;
    private boolean collecting = true;
    private record Hook(Filter previous, Filter installed) {}

    public CoreStartupReport(JavaPlugin core) { this.core = core; }

    private boolean suite(Plugin p) {
        return p.getName().toLowerCase(Locale.ROOT).startsWith("valkyria");
    }

    public void install() {
        for (Plugin p : Bukkit.getPluginManager().getPlugins()) {
            if (!suite(p)) continue;
            Logger logger = p.getLogger();
            if (hooks.containsKey(logger)) continue;
            Filter previous = logger.getFilter();
            Filter filter = record -> {
                if (previous != null && !previous.isLoggable(record)) return false;
                synchronized (this) {
                    if (!collecting) return true;
                    String message = Objects.toString(record.getMessage(), "");
                    if (record.getLevel().intValue() >= Level.WARNING.intValue()) {
                        String key = p.getName() + ": " + message.replaceAll("[\\r\\n]+", " ");
                        if (warnings.containsKey(key) || warnings.size() < 100) warnings.merge(key, 1, Integer::sum);
                        else warningOverflow++;
                        // Warnings/errors stay visible immediately, including fatal startup failures.
                        return true;
                    }
                    return record.getLevel().intValue() != Level.INFO.intValue()
                        || record.getThrown() != null || !ROUTINE.matcher(message).matches();
                }
            };
            try {
                logger.setFilter(filter);
                hooks.put(logger, new Hook(previous, filter));
            } catch (RuntimeException ex) {
                core.getLogger().warning("Could not consolidate " + p.getName() + " startup messages: " + ex.getMessage());
            }
        }
    }

    public void finish(ModuleRegistry modules, DiagnosticReport diagnostics, String bridgeStatus) {
        close();
        var online = new ArrayList<String>();
        var failed = new ArrayList<String>();
        var degraded = new ArrayList<String>();
        for (Plugin p : Bukkit.getPluginManager().getPlugins()) {
            if (!suite(p)) continue;
            var module = modules.get(p.getName()).orElse(null);
            String name = p.getName();
            if (!p.isEnabled()) failed.add(name + " (not enabled)");
            else if (module != null && (module.health() == ModuleHealth.UNHEALTHY || module.health() == ModuleHealth.DISABLED))
                failed.add(name + " (" + module.health() + ": " + module.detail() + ")");
            else if (module != null && module.health() == ModuleHealth.DEGRADED)
                degraded.add(name + " (" + module.detail() + ")");
            else online.add(name);
        }
        online.sort(String.CASE_INSENSITIVE_ORDER);
        failed.sort(String.CASE_INSENSITIVE_ORDER);
        degraded.sort(String.CASE_INSENSITIVE_ORDER);
        var log = core.getLogger();
        log.info("========== Valkyria startup summary ==========");
        log.info("Online (" + online.size() + "): " + (online.isEmpty() ? "None" : String.join(", ", online)));
        log.log(failed.isEmpty() ? Level.INFO : Level.WARNING, "Failed / disabled (" + failed.size() + "): " + (failed.isEmpty() ? "None" : String.join("; ", failed)));
        log.log(degraded.isEmpty() ? Level.INFO : Level.WARNING, "Degraded (" + degraded.size() + "): " + (degraded.isEmpty() ? "None" : String.join("; ", degraded)));
        if (diagnostics != null) {
            log.log(diagnostics.passed() ? Level.INFO : Level.WARNING,
                "Core diagnostics: " + diagnostics.passedCount() + "/" + diagnostics.checks().size() + " passed");
            diagnostics.checks().stream().filter(c -> !c.passed()).forEach(c -> log.warning(c.toString()));
        }
        if (bridgeStatus != null) log.info("EssentialsX bridge: " + bridgeStatus);
        Map<String,Integer> captured;
        int overflow;
        synchronized (this) { captured = new LinkedHashMap<>(warnings); overflow = warningOverflow; }
        int count = captured.values().stream().mapToInt(Integer::intValue).sum() + overflow;
        log.log(count == 0 ? Level.INFO : Level.WARNING, "Startup warnings/errors (" + count + "): " + (count == 0 ? "None" : "see below; original diagnostics also retained"));
        captured.forEach((message, repeats) -> log.warning(message + (repeats > 1 ? " (x" + repeats + ")" : "")));
        if (overflow > 0) log.warning(overflow + " additional warnings/errors retained in the original log.");
        log.info("==============================================");
    }

    @Override public void close() {
        synchronized (this) { collecting = false; }
        hooks.forEach((logger, hook) -> {
            if (logger.getFilter() == hook.installed()) logger.setFilter(hook.previous());
        });
        hooks.clear();
    }
}
