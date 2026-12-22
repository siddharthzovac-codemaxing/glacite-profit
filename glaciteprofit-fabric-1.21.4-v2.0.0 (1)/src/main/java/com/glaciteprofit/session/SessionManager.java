package com.glaciteprofit.session;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.glaciteprofit.GlaciteProfitClient;
import com.glaciteprofit.bazaar.BazaarClient;
import com.glaciteprofit.config.ProfitConfig;
import com.glaciteprofit.data.ItemCatalog;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SessionManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type SESSION_LIST_TYPE = new TypeToken<List<SessionData>>() {}.getType();

    public record Breakdown(double totalCoins, double minedCoins, double mobCoins, double coinsPerHour) {}
    public record TopDrop(ItemCatalog.TrackedItem item, int qty, double value) {}

    private final ProfitConfig config;
    private final BazaarClient bazaar;
    private final List<SessionData> savedSessions = new ArrayList<>();
    private SessionData active;
    private boolean running = false;

    public SessionManager(ProfitConfig config, BazaarClient bazaar) {
        this.config = config;
        this.bazaar = bazaar;
        loadHistory();
        this.active = createBlank("Glacite Run", "mixed");
    }

    private SessionData createBlank(String name, String zone) {
        SessionData s = new SessionData();
        s.id = "sess_" + UUID.randomUUID().toString().substring(0, 8);
        s.name = name;
        s.zone = zone;
        s.startedAt = Instant.now().toEpochMilli();
        s.elapsedSeconds = 0L;
        s.priceMode = config.priceMode;
        return s;
    }

    public SessionData getActive() {
        return active;
    }

    public boolean isRunning() {
        return running;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    public void tickOneSecond() {
        if (running) {
            active.elapsedSeconds++;
        }
    }

    public synchronized void recordDrop(String itemId, int quantity) {
        if (quantity <= 0) return;
        active.drops.merge(itemId, quantity, Integer::sum);
        if (!running) running = true;
    }

    /**
     * Player HUD Tracker totals: strictly MINED + MOB drops (Automatons stay in Mod Menu).
     */
    public synchronized Breakdown computeLiveTotals() {
        double mined = 0.0;
        double mob = 0.0;
        for (Map.Entry<String, Integer> entry : active.drops.entrySet()) {
            ItemCatalog.TrackedItem item = ItemCatalog.getById(entry.getKey());
            if (item == null || item.source == ItemCatalog.Source.AUTOMATON) continue;
            double value = entry.getValue() * bazaar.getUnitPrice(item);
            if (item.source == ItemCatalog.Source.MOB) {
                mob += value;
            } else {
                mined += value;
            }
        }
        double total = mined + mob;
        double cph = active.elapsedSeconds >= 10 ? total / (active.elapsedSeconds / 3600.0) : 0.0;
        return new Breakdown(total, mined, mob, cph);
    }

    public synchronized List<TopDrop> getTopDrops(int limit) {
        List<TopDrop> out = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : active.drops.entrySet()) {
            if (entry.getValue() <= 0) continue;
            ItemCatalog.TrackedItem item = ItemCatalog.getById(entry.getKey());
            if (item == null || item.source == ItemCatalog.Source.AUTOMATON) continue;
            double val = entry.getValue() * bazaar.getUnitPrice(item);
            out.add(new TopDrop(item, entry.getValue(), val));
        }
        out.sort(Comparator.comparingDouble(TopDrop::value).reversed());
        return out.size() > limit ? out.subList(0, limit) : out;
    }

    public synchronized SessionData saveCurrentSession(String optionalName) {
        Breakdown b = computeLiveTotals();
        SessionData snapshot = new SessionData();
        snapshot.id = active.id;
        snapshot.name = (optionalName != null && !optionalName.isBlank()) ? optionalName.trim() : active.name;
        snapshot.zone = active.zone;
        snapshot.startedAt = active.startedAt;
        snapshot.endedAt = Instant.now().toEpochMilli();
        snapshot.elapsedSeconds = active.elapsedSeconds;
        snapshot.priceMode = config.priceMode;
        snapshot.totalCoins = b.totalCoins();
        snapshot.minedCoins = b.minedCoins();
        snapshot.mobCoins = b.mobCoins();
        snapshot.coinsPerHour = b.coinsPerHour();
        snapshot.drops = new LinkedHashMap<>(active.drops);

        double autoCoins = 0.0;
        for (Map.Entry<String, Integer> entry : active.drops.entrySet()) {
            ItemCatalog.TrackedItem item = ItemCatalog.getById(entry.getKey());
            if (item == null) continue;
            double unit = bazaar.getUnitPrice(item);
            snapshot.priceSnapshot.put(item.id, unit);
            if (item.source == ItemCatalog.Source.AUTOMATON) {
                autoCoins += entry.getValue() * unit;
            }
        }
        snapshot.automatonCoins = autoCoins;

        savedSessions.removeIf(s -> s.id.equals(snapshot.id));
        savedSessions.add(0, snapshot);
        saveHistory();
        return snapshot;
    }

    public synchronized void startNewSession(String optionalName, String zone) {
        String name = (optionalName != null && !optionalName.isBlank())
            ? optionalName.trim()
            : "Glacite Run #" + (savedSessions.size() + 1);
        this.active = createBlank(name, zone);
        this.running = true;
    }

    public synchronized List<SessionData> getSavedSessions() {
        return Collections.unmodifiableList(new ArrayList<>(savedSessions));
    }

    private Path getHistoryFile() {
        return ProfitConfig.getModConfigDir().resolve("sessions.json");
    }

    private void loadHistory() {
        Path file = getHistoryFile();
        if (!Files.exists(file)) return;
        try (Reader reader = Files.newBufferedReader(file)) {
            List<SessionData> loaded = GSON.fromJson(reader, SESSION_LIST_TYPE);
            if (loaded != null) savedSessions.addAll(loaded);
        } catch (IOException ex) {
            GlaciteProfitClient.LOGGER.warn("Failed to read sessions.json", ex);
        }
    }

    private void saveHistory() {
        try {
            Files.createDirectories(ProfitConfig.getModConfigDir());
            try (Writer writer = Files.newBufferedWriter(getHistoryFile())) {
                GSON.toJson(savedSessions, writer);
            }
        } catch (IOException ex) {
            GlaciteProfitClient.LOGGER.warn("Failed to save sessions.json", ex);
        }
    }
}
