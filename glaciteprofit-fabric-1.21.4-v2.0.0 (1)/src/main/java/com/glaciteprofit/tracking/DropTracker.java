package com.glaciteprofit.tracking;

import com.glaciteprofit.config.ProfitConfig;
import com.glaciteprofit.data.ItemCatalog;
import com.glaciteprofit.session.SessionManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Strictly read-only drop tracker: reads incoming text lines and snapshots inventory counts.
 * NEVER sends packets, NEVER clicks slots, NEVER alters gameplay.
 */
public class DropTracker {
    private static final Pattern SACK_LINE = Pattern.compile("\\+([0-9,]+)\\s+([A-Za-z0-9'\\-\\s]+)");
    private static final Pattern RARE_DROP = Pattern.compile("RARE DROP!\\s*([^(\\n]+)");
    private static final Pattern COIN_DROP = Pattern.compile("\\+([0-9,]+)\\s*Coins");

    private final ProfitConfig config;
    private final SessionManager sessionManager;
    private final AreaDetector areaDetector;
    private final Map<String, Integer> lastInventoryCounts = new HashMap<>();
    private long lastMobKillTimestamp = 0L;

    public DropTracker(ProfitConfig config, SessionManager sessionManager, AreaDetector areaDetector) {
        this.config = config;
        this.sessionManager = sessionManager;
        this.areaDetector = areaDetector;
    }

    public void resetInventoryBaseline() {
        lastInventoryCounts.clear();
    }

    public void handleChatMessage(String raw) {
        if (raw == null || raw.isEmpty()) return;
        String lower = raw.toLowerCase(Locale.ROOT);

        // Explicitly ignore Frozen Corpses & all Powder types
        if (lower.contains("corpse") || lower.contains("vanguard") || lower.contains("powder")
            || lower.contains("heart of the mountain") || lower.contains("commission")
            || lower.contains("locket")) {
            return;
        }

        // Track Automaton part drops inside Lost Precursor City even if outside tunnels/mineshaft
        boolean isInPrecursor = areaDetector.getCurrentZone() == AreaDetector.Zone.PRECURSOR_CITY;
        if (!isInPrecursor && !areaDetector.isInTrackedZone(config.trackGlaciteTunnels, config.trackMineshafts)) {
            return;
        }

        if (lower.contains("glacite caver") || lower.contains("glacite bowman")
            || lower.contains("glacite mage") || lower.contains("glacite mutt")
            || lower.contains("glacite walker")) {
            lastMobKillTimestamp = System.currentTimeMillis();
        }

        boolean recentlyKilledMob = (System.currentTimeMillis() - lastMobKillTimestamp) < 4000L;

        if (config.trackMobDrops && recentlyKilledMob) {
            Matcher coinMatcher = COIN_DROP.matcher(raw);
            if (coinMatcher.find()) {
                int coins = parseAmount(coinMatcher.group(1));
                if (coins > 0) {
                    sessionManager.recordDrop("MOB_RAW_COINS", coins);
                }
            }
        }

        if (config.useSackMessages && raw.contains("[Sacks]")) {
            Matcher m = SACK_LINE.matcher(raw);
            while (m.find()) {
                int qty = parseAmount(m.group(1));
                String name = m.group(2).trim();
                recordByName(name, qty, recentlyKilledMob && areaDetector.getCurrentZone() == AreaDetector.Zone.MINESHAFT);
            }
        }

        Matcher rareMatcher = RARE_DROP.matcher(raw);
        if (rareMatcher.find()) {
            String itemName = rareMatcher.group(1).trim();
            recordByName(itemName, 1, recentlyKilledMob);
        }
    }

    public void pollInventoryDelta(MinecraftClient client, AreaDetector.Zone zone) {
        if (!areaDetector.isInTrackedZone(config.trackGlaciteTunnels, config.trackMineshafts)) {
            lastInventoryCounts.clear();
            return;
        }
        if (client.player == null) return;

        Map<String, Integer> currentCounts = new HashMap<>();
        int size = client.player.getInventory().size();
        for (int i = 0; i < size; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            String cleanName = Formatting.strip(stack.getName().getString());
            if (cleanName == null || cleanName.isEmpty()) continue;
            currentCounts.merge(cleanName, stack.getCount(), Integer::sum);
        }

        if (!lastInventoryCounts.isEmpty()) {
            boolean mobContext = (System.currentTimeMillis() - lastMobKillTimestamp) < 3500L;
            for (Map.Entry<String, Integer> entry : currentCounts.entrySet()) {
                int prev = lastInventoryCounts.getOrDefault(entry.getKey(), 0);
                int delta = entry.getValue() - prev;
                if (delta > 0) {
                    recordByName(entry.getKey(), delta, mobContext && zone == AreaDetector.Zone.MINESHAFT);
                }
            }
        }

        lastInventoryCounts.clear();
        lastInventoryCounts.putAll(currentCounts);
    }

    private void recordByName(String rawName, int quantity, boolean preferMob) {
        if (quantity <= 0) return;
        ItemCatalog.TrackedItem item = ItemCatalog.matchDisplayName(rawName, preferMob);
        if (item == null) return;
        if (item.source == ItemCatalog.Source.MINED && !config.trackMinedDrops) return;
        if (item.source == ItemCatalog.Source.MOB && !config.trackMobDrops) return;
        if (item.source == ItemCatalog.Source.AUTOMATON && !config.trackAutomatonDrops) return;
        sessionManager.recordDrop(item.id, quantity);
    }

    private static int parseAmount(String text) {
        try {
            return Integer.parseInt(text.replace(",", ""));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }
}
