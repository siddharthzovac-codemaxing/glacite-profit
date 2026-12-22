package com.glaciteprofit.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ItemCatalog {
    public enum Source { MINED, MOB, AUTOMATON }

    public static final class TrackedItem {
        public final String id;
        public final String bazaarId;
        public final String displayName;
        public final Source source;
        public final double fallbackPrice;
        public final boolean fixedValue;

        public TrackedItem(String id, String bazaarId, String displayName, Source source, double fallbackPrice, boolean fixedValue) {
            this.id = id;
            this.bazaarId = bazaarId;
            this.displayName = displayName;
            this.source = source;
            this.fallbackPrice = fallbackPrice;
            this.fixedValue = fixedValue;
        }
    }

    private static final Map<String, TrackedItem> BY_ID = new LinkedHashMap<>();
    private static final Map<String, TrackedItem> BY_BAZAAR_ID = new LinkedHashMap<>();
    private static final List<TrackedItem> ALL = new ArrayList<>();

    static {
        register("UMBER", "UMBER", "Umber", Source.MINED, 68.0, false);
        register("ENCHANTED_UMBER", "ENCHANTED_UMBER", "Enchanted Umber", Source.MINED, 10900.0, false);
        register("TUNGSTEN", "TUNGSTEN", "Tungsten", Source.MINED, 82.0, false);
        register("ENCHANTED_TUNGSTEN", "ENCHANTED_TUNGSTEN", "Enchanted Tungsten", Source.MINED, 13200.0, false);
        register("GLACITE", "GLACITE", "Glacite", Source.MINED, 112.0, false);
        register("ENCHANTED_GLACITE", "ENCHANTED_GLACITE", "Enchanted Glacite", Source.MINED, 18100.0, false);
        register("ENCHANTED_MITHRIL", "ENCHANTED_MITHRIL", "Enchanted Mithril", Source.MINED, 1680.0, false);
        register("ENCHANTED_TITANIUM", "ENCHANTED_TITANIUM", "Enchanted Titanium", Source.MINED, 42500.0, false);
        register("ENCHANTED_HARD_STONE", "ENCHANTED_HARD_STONE", "Enchanted Hard Stone", Source.MINED, 710.0, false);
        register("FLAWED_PERIDOT_GEM", "FLAWED_PERIDOT_GEM", "Flawed Peridot Gemstone", Source.MINED, 360.0, false);
        register("FINE_PERIDOT_GEM", "FINE_PERIDOT_GEM", "Fine Peridot Gemstone", Source.MINED, 28900.0, false);
        register("FLAWED_AQUAMARINE_GEM", "FLAWED_AQUAMARINE_GEM", "Flawed Aquamarine Gemstone", Source.MINED, 390.0, false);
        register("FINE_AQUAMARINE_GEM", "FINE_AQUAMARINE_GEM", "Fine Aquamarine Gemstone", Source.MINED, 31200.0, false);
        register("FLAWED_CITRINE_GEM", "FLAWED_CITRINE_GEM", "Flawed Citrine Gemstone", Source.MINED, 340.0, false);
        register("FINE_CITRINE_GEM", "FINE_CITRINE_GEM", "Fine Citrine Gemstone", Source.MINED, 27400.0, false);
        register("FLAWED_ONYX_GEM", "FLAWED_ONYX_GEM", "Flawed Onyx Gemstone", Source.MINED, 410.0, false);
        register("FINE_ONYX_GEM", "FINE_ONYX_GEM", "Fine Onyx Gemstone", Source.MINED, 32800.0, false);
        register("FLAWED_JASPER_GEM", "FLAWED_JASPER_GEM", "Flawed Jasper Gemstone", Source.MINED, 1280.0, false);
        register("FINE_JASPER_GEM", "FINE_JASPER_GEM", "Fine Jasper Gemstone", Source.MINED, 102000.0, false);
        register("SUSPICIOUS_SCRAP", "SUSPICIOUS_SCRAP", "Suspicious Scrap", Source.MINED, 165000.0, false);
        register("REFINED_UMBER", "REFINED_UMBER", "Refined Umber", Source.MINED, 1850000.0, false);
        register("MOB_GLACITE_JEWEL", "GLACITE_JEWEL", "Glacite Jewel", Source.MOB, 92000.0, false);
        register("MOB_ENCHANTED_GLACITE", "ENCHANTED_GLACITE", "Enchanted Glacite (Mob)", Source.MOB, 18100.0, false);
        register("MOB_FINE_PERIDOT", "FINE_PERIDOT_GEM", "Fine Peridot (Mob)", Source.MOB, 28900.0, false);
        register("MOB_GLACITE_CHUNK", "GLACITE_SHARD", "Glacite Chunk / Shard", Source.MOB, 410000.0, false);
        register("MOB_GLACITE_AMALGAMATION", "GLACITE_AMALGAMATION", "Glacite Amalgamation", Source.MOB, 5250000.0, false);
        register("MOB_GLACITE_ARMOR", null, "Glacite Armor Piece", Source.MOB, 120000.0, true);
        register("MOB_RAW_COINS", null, "Direct Mob Coins", Source.MOB, 1.0, true);
        register("CONTROL_SWITCH", "CONTROL_SWITCH", "Control Switch", Source.AUTOMATON, 185000.0, false);
        register("ELECTRON_TRANSMITTER", "ELECTRON_TRANSMITTER", "Electron Transmitter", Source.AUTOMATON, 162000.0, false);
        register("FTX_3070", "FTX_3070", "FTX 3070", Source.AUTOMATON, 215000.0, false);
        register("ROBOTRON_REFLECTOR", "ROBOTRON_REFLECTOR", "Robotron Reflector", Source.AUTOMATON, 245000.0, false);
        register("SUPERLITE_MOTOR", "SUPERLITE_MOTOR", "Superlite Motor", Source.AUTOMATON, 268000.0, false);
        register("SYNTHETIC_HEART", "SYNTHETIC_HEART", "Synthetic Heart", Source.AUTOMATON, 174000.0, false);
    }

    private static void register(String id, String bazaarId, String name, Source source, double fallback, boolean fixed) {
        TrackedItem item = new TrackedItem(id, bazaarId, name, source, fallback, fixed);
        BY_ID.put(id, item);
        if (bazaarId != null && !BY_BAZAAR_ID.containsKey(bazaarId)) {
            BY_BAZAAR_ID.put(bazaarId, item);
        }
        ALL.add(item);
    }

    public static Collection<TrackedItem> all() {
        return ALL;
    }

    public static TrackedItem getById(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static TrackedItem getByBazaarId(String bazaarId) {
        return bazaarId == null ? null : BY_BAZAAR_ID.get(bazaarId);
    }

    public static TrackedItem matchDisplayName(String rawName, boolean preferMob) {
        if (rawName == null || rawName.isEmpty()) return null;
        String lower = rawName.toLowerCase(Locale.ROOT).trim();

        // Strictly reject Frozen Corpses, corpse keys/rewards, and all Powder types
        if (lower.contains("corpse") || lower.contains("vanguard") || lower.contains("powder")
            || lower.contains("heart of the mountain") || lower.contains("commission")
            || lower.contains("locket")) {
            return null;
        }

        TrackedItem bestMatch = null;
        for (TrackedItem item : ALL) {
            String itemLower = item.displayName.toLowerCase(Locale.ROOT);
            if (lower.equals(itemLower) || lower.contains(itemLower)) {
                if (preferMob && item.source == Source.MOB) return item;
                if (bestMatch == null || item.displayName.length() > bestMatch.displayName.length()) {
                    bestMatch = item;
                }
            }
        }
        return bestMatch;
    }
}
