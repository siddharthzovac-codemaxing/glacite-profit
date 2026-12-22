package com.glaciteprofit.data;

import com.glaciteprofit.bazaar.BazaarClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class ForgeRecipeCatalog {
    public record Ingredient(String bazaarId, String label, int qty, double fallback) {}
    public record Recipe(String name, String outputId, double outputFallback, int baseTimeSec, List<Ingredient> inputs) {}
    public record Evaluated(
        Recipe recipe,
        int craftableNow,
        int effectiveTimeSec,
        double inputOffer,
        double outputOffer,
        double profitOffer,
        double marginPct,
        double coinsPerForgeHour
    ) {}

    public static final List<Recipe> RECIPES = List.of(
        new Recipe("Precursor Apparatus", "PRECURSOR_APPARATUS", 1380000.0, 0, List.of(
            new Ingredient("CONTROL_SWITCH", "Control Switch", 1, 185000.0),
            new Ingredient("ELECTRON_TRANSMITTER", "Electron Trans.", 1, 162000.0),
            new Ingredient("FTX_3070", "FTX 3070", 1, 215000.0),
            new Ingredient("ROBOTRON_REFLECTOR", "Robotron Refl.", 1, 245000.0),
            new Ingredient("SUPERLITE_MOTOR", "Superlite Motor", 1, 268000.0),
            new Ingredient("SYNTHETIC_HEART", "Synthetic Heart", 1, 174000.0)
        )),
        new Recipe("Refined Umber", "REFINED_UMBER", 1960000.0, 3600, List.of(
            new Ingredient("ENCHANTED_UMBER", "Ench. Umber", 160, 10900.0)
        )),
        new Recipe("Refined Tungsten", "REFINED_TUNGSTEN", 2340000.0, 3600, List.of(
            new Ingredient("ENCHANTED_TUNGSTEN", "Ench. Tungsten", 160, 13200.0)
        )),
        new Recipe("Glacite Amalgamation", "GLACITE_AMALGAMATION", 5580000.0, 14400, List.of(
            new Ingredient("ENCHANTED_GLACITE", "Ench. Glacite", 256, 18100.0),
            new Ingredient("FINE_PERIDOT_GEM", "Fine Peridot", 4, 28900.0),
            new Ingredient("FINE_AQUAMARINE_GEM", "Fine Aqua", 4, 31200.0),
            new Ingredient("FINE_CITRINE_GEM", "Fine Citrine", 4, 27400.0),
            new Ingredient("FINE_ONYX_GEM", "Fine Onyx", 4, 32800.0)
        )),
        new Recipe("Refined Mithril", "REFINED_MITHRIL", 365000.0, 21600, List.of(
            new Ingredient("ENCHANTED_MITHRIL", "Ench. Mithril", 160, 1680.0)
        )),
        new Recipe("Refined Titanium", "REFINED_TITANIUM", 785000.0, 43200, List.of(
            new Ingredient("ENCHANTED_TITANIUM", "Ench. Titanium", 16, 42500.0)
        )),
        new Recipe("Bejeweled Handle", "BEJEWELED_HANDLE", 305000.0, 30, List.of(
            new Ingredient("GLACITE_JEWEL", "Glacite Jewel", 3, 92000.0)
        )),
        new Recipe("Umber Key", "UMBER_KEY", 2590000.0, 30, List.of(
            new Ingredient("ENCHANTED_UMBER", "Ench. Umber", 192, 10900.0),
            new Ingredient("BEJEWELED_HANDLE", "Bejeweled Handle", 1, 305000.0)
        )),
        new Recipe("Tungsten Key", "TUNGSTEN_KEY", 3060000.0, 30, List.of(
            new Ingredient("ENCHANTED_TUNGSTEN", "Ench. Tungsten", 192, 13200.0),
            new Ingredient("BEJEWELED_HANDLE", "Bejeweled Handle", 1, 305000.0)
        ))
    );

    public static List<Evaluated> evaluateAll(BazaarClient bazaar, Map<String, Integer> ownedDrops, int quickForgePct) {
        double reduction = Math.max(0, Math.min(30, quickForgePct)) / 100.0;
        List<Evaluated> out = new ArrayList<>();
        for (Recipe r : RECIPES) {
            double inCost = 0.0;
            int craftable = Integer.MAX_VALUE;
            for (Ingredient ing : r.inputs()) {
                inCost += bazaar.getPriceById(ing.bazaarId(), true, ing.fallback()) * ing.qty();
                int owned = ownedDrops.getOrDefault(ing.bazaarId(), 0);
                craftable = Math.min(craftable, owned / Math.max(1, ing.qty()));
            }
            if (craftable == Integer.MAX_VALUE) craftable = 0;

            double outVal = bazaar.getPriceById(r.outputId(), true, r.outputFallback());
            double profit = outVal - inCost;
            double margin = inCost > 0 ? (profit / inCost) * 100.0 : 0.0;
            int effTime = r.baseTimeSec() > 0 ? Math.max(10, (int) Math.round(r.baseTimeSec() * (1.0 - reduction))) : 0;
            double coinsHr = effTime > 0 ? profit / (effTime / 3600.0) : profit;
            out.add(new Evaluated(r, craftable, effTime, inCost, outVal, profit, margin, coinsHr));
        }
        out.sort(Comparator.comparingDouble(Evaluated::marginPct).reversed());
        return out;
    }
}
