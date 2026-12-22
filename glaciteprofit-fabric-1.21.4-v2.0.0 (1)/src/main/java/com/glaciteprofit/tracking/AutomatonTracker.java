package com.glaciteprofit.tracking;

import com.glaciteprofit.bazaar.BazaarClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class AutomatonTracker {
    public static final List<String> PART_IDS = List.of(
        "CONTROL_SWITCH",
        "ELECTRON_TRANSMITTER",
        "FTX_3070",
        "ROBOTRON_REFLECTOR",
        "SUPERLITE_MOTOR",
        "SYNTHETIC_HEART"
    );

    public record Report(
        int supercraftableCount,
        String bottleneckSummary,
        double partsOfferTotal,
        double apparatusOffer,
        double profitPerSet
    ) {}

    public static Report analyze(Map<String, Integer> drops, BazaarClient bazaar) {
        int min = Integer.MAX_VALUE;
        double partsOfferTotal = 0.0;

        for (String partId : PART_IDS) {
            int qty = Math.max(0, drops.getOrDefault(partId, 0));
            if (qty < min) min = qty;
            partsOfferTotal += bazaar.getPriceById(partId, true, 180000.0);
        }
        if (min == Integer.MAX_VALUE) min = 0;

        List<String> lowest = new ArrayList<>();
        for (String partId : PART_IDS) {
            if (Math.max(0, drops.getOrDefault(partId, 0)) == min) {
                lowest.add(partId.replace("_", " "));
            }
        }

        double apparatusOffer = bazaar.getPriceById("PRECURSOR_APPARATUS", true, 1380000.0);
        return new Report(
            min,
            String.join(", ", lowest),
            partsOfferTotal,
            apparatusOffer,
            apparatusOffer - partsOfferTotal
        );
    }
}
