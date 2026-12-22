package com.glaciteprofit.bazaar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.glaciteprofit.GlaciteProfitClient;
import com.glaciteprofit.config.ProfitConfig;
import com.glaciteprofit.data.ItemCatalog;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class BazaarClient {
    private static final String ENDPOINT = "https://api.hypixel.net/v2/skyblock/bazaar";

    public record Quote(double instantSell, double sellOffer) {}

    private final ProfitConfig config;
    private final HttpClient httpClient;
    private final Map<String, Quote> quotes = new ConcurrentHashMap<>();
    private final AtomicBoolean inFlight = new AtomicBoolean(false);
    private volatile long lastUpdatedMs = 0L;

    public BazaarClient(ProfitConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6))
            .build();
    }

    public void refreshAsync() {
        if (!inFlight.compareAndSet(false, true)) return;
        Thread worker = new Thread(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ENDPOINT))
                    .timeout(Duration.ofSeconds(8))
                    .header("User-Agent", GlaciteProfitClient.MOD_ID + "/fabric-1.21.4")
                    .GET()
                    .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    GlaciteProfitClient.LOGGER.warn("Bazaar API returned HTTP {}", response.statusCode());
                    return;
                }

                JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
                if (!root.has("products") || !root.get("products").isJsonObject()) return;

                JsonObject products = root.getAsJsonObject("products");
                for (Map.Entry<String, JsonElement> entry : products.entrySet()) {
                    if (!entry.getValue().isJsonObject()) continue;
                    JsonObject obj = entry.getValue().getAsJsonObject();
                    if (!obj.has("quick_status") || !obj.get("quick_status").isJsonObject()) continue;
                    JsonObject qs = obj.getAsJsonObject("quick_status");
                    double sell = qs.has("sellPrice") ? qs.get("sellPrice").getAsDouble() : 0.0;
                    double buy = qs.has("buyPrice") ? qs.get("buyPrice").getAsDouble() : 0.0;
                    quotes.put(entry.getKey(), new Quote(sell, buy));
                }
                lastUpdatedMs = System.currentTimeMillis();
            } catch (Exception ex) {
                GlaciteProfitClient.LOGGER.debug("Bazaar refresh failed: {}", ex.getMessage());
            } finally {
                inFlight.set(false);
            }
        }, GlaciteProfitClient.MOD_ID + "-bazaar-sync");
        worker.setDaemon(true);
        worker.start();
    }

    public double getUnitPrice(ItemCatalog.TrackedItem item) {
        if (item == null) return 0.0;
        if (item.fixedValue || item.bazaarId == null) return item.fallbackPrice;
        boolean offerMode = "sell_offer".equals(config.priceMode);
        return getPriceById(item.bazaarId, offerMode, item.fallbackPrice);
    }

    public double getPriceById(String bazaarId, boolean sellOffer, double fallback) {
        if (bazaarId == null) return fallback;
        Quote q = quotes.get(bazaarId);
        if (q == null) return fallback;
        double val = sellOffer ? q.sellOffer() : q.instantSell();
        return val > 0.0 ? val : fallback;
    }

    public long getAgeSeconds() {
        if (lastUpdatedMs == 0L) return -1L;
        return Math.max(0L, (System.currentTimeMillis() - lastUpdatedMs) / 1000L);
    }

    public boolean hasLiveData() {
        return lastUpdatedMs > 0L && !quotes.isEmpty();
    }
}
