package com.glaciteprofit.hud;

import com.glaciteprofit.bazaar.BazaarClient;
import com.glaciteprofit.config.ProfitConfig;
import com.glaciteprofit.data.ForgeRecipeCatalog;
import com.glaciteprofit.data.ItemCatalog;
import com.glaciteprofit.session.SessionManager;
import com.glaciteprofit.tracking.AutomatonTracker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure-black with color Mod Menu for Fabric 1.21.4 (Yarn mappings).
 * Open with /gp menu, /gp gui, /gp automatons, /gp analyze, or /gp forge.
 * ONLY the Tracker tab can be pinned to the player HUD via the HUD: ON/OFF button.
 */
public class BigTrackerScreen extends Screen {
    public enum Tab { TRACKER, AUTOMATONS, FORGE }

    private final ProfitConfig config;
    private final SessionManager session;
    private final BazaarClient bazaar;
    private Tab activeTab;
    private double scrollY = 0.0;

    public BigTrackerScreen(ProfitConfig config, SessionManager session, BazaarClient bazaar, Tab initialTab) {
        super(Text.literal("Glacite Profit"));
        this.config = config;
        this.session = session;
        this.bazaar = bazaar;
        this.activeTab = initialTab;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int tabY = 12;
        int tabW = 92;
        int startX = 24;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            int tx = startX + i * (tabW + 6);
            if (mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + 22) {
                activeTab = tabs[i];
                scrollY = 0.0;
                return true;
            }
        }
        int pinW = 76;
        int pinX = width - 24 - pinW;
        if (mouseX >= pinX && mouseX <= pinX + pinW && mouseY >= tabY && mouseY <= tabY + 22) {
            config.showOnHud = !config.showOnHud;
            config.save();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollY = Math.max(0.0, scrollY - verticalAmount * 24.0);
        return true;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xFF000000);
        context.fill(0, 0, width, 46, 0xFF0A0A0D);
        context.fill(0, 46, width, 47, 0xFF27272A);

        int tabW = 92;
        Tab[] tabs = Tab.values();
        String[] labels = { "Tracker", "Automatons", "Forge & Profit" };
        for (int i = 0; i < tabs.length; i++) {
            int tx = 24 + i * (tabW + 6);
            boolean active = activeTab == tabs[i];
            context.fill(tx, 12, tx + tabW, 34, active ? 0xFF38BDF8 : 0xFF14141A);
            if (!active) context.drawBorder(tx, 12, tabW, 22, 0xFF27272A);
            context.drawCenteredTextWithShadow(textRenderer, labels[i], tx + tabW / 2, 19, active ? 0xFF000000 : 0xFFE4E4E7);
        }

        int pinW = 76;
        int pinX = width - 24 - pinW;
        context.fill(pinX, 12, pinX + pinW, 34, config.showOnHud ? 0xFF062535 : 0xFF14141A);
        context.drawBorder(pinX, 12, pinW, 22, config.showOnHud ? 0xFF38BDF8 : 0xFF3F3F46);
        context.drawCenteredTextWithShadow(textRenderer, config.showOnHud ? "HUD: ON" : "HUD: OFF", pinX + pinW / 2, 19,
            config.showOnHud ? 0xFF7DD3FC : 0xFFA1A1AA);

        SessionManager.Breakdown b = session.computeLiveTotals();
        String totalsText = HudRenderer.formatCoins(b.totalCoins()) + " | " + HudRenderer.formatCoins(b.coinsPerHour()) + "/hr";
        context.drawText(textRenderer, totalsText, pinX - textRenderer.getWidth(totalsText) - 12, 19, 0xFFFACC15, false);

        if (activeTab == Tab.TRACKER) {
            renderTrackerGrid(context);
        } else if (activeTab == Tab.AUTOMATONS) {
            renderAutomatonsTab(context);
        } else {
            renderForgeTab(context);
        }
    }

    private void renderTrackerGrid(DrawContext context) {
        int margin = 24;
        int gap = 10;
        int cols = width >= 540 ? 3 : 2;
        int cardW = (width - margin * 2 - gap * (cols - 1)) / cols;
        int cardH = 54;

        List<ItemCatalog.TrackedItem> items = new ArrayList<>();
        for (ItemCatalog.TrackedItem it : ItemCatalog.all()) {
            if (it.source != ItemCatalog.Source.AUTOMATON) items.add(it);
        }
        items.sort(Comparator.comparingDouble((ItemCatalog.TrackedItem it) ->
            session.getActive().drops.getOrDefault(it.id, 0) * bazaar.getUnitPrice(it)).reversed());

        int startY = 58 - (int) scrollY;
        for (int i = 0; i < items.size(); i++) {
            ItemCatalog.TrackedItem item = items.get(i);
            int row = i / cols;
            int col = i % cols;
            int x = margin + col * (cardW + gap);
            int y = startY + row * (cardH + gap);
            if (y + cardH < 48 || y > height) continue;

            int qty = session.getActive().drops.getOrDefault(item.id, 0);
            double unit = bazaar.getUnitPrice(item);
            double val = qty * unit;
            int accent = qty > 0 ? ItemIconHelper.getAccentColor(item.id) : 0xFF27272A;

            context.fill(x, y, x + cardW, y + cardH, 0xFF0A0A0E);
            context.drawBorder(x, y, cardW, cardH, accent);
            ItemIconHelper.renderIcon(context, item.id, x + 8, y + 8, 22);

            String name = item.displayName;
            if (name.length() > 18) name = name.substring(0, 17) + "…";
            context.drawText(textRenderer, name, x + 34, y + 9, 0xFFFFFFFF, false);
            context.drawText(textRenderer, HudRenderer.formatCoins(unit) + " ea", x + 34, y + 20, 0xFFA1A1AA, false);

            context.drawText(textRenderer, "Qty: " + qty, x + 10, y + 38, 0xFFE4E4E7, false);
            String valStr = HudRenderer.formatCoins(val);
            context.drawText(textRenderer, valStr, x + cardW - textRenderer.getWidth(valStr) - 8, y + 38, qty > 0 ? 0xFFFACC15 : 0xFF52525B, false);
        }
    }

    private void renderAutomatonsTab(DrawContext context) {
        AutomatonTracker.Report r = AutomatonTracker.analyze(session.getActive().drops, bazaar);
        int x = 24;
        int y = 58;
        int w = width - 48;

        context.fill(x, y, x + w, y + 52, 0xFF0A0A0E);
        context.drawBorder(x, y, w, 52, 0xFF38BDF8);
        ItemIconHelper.renderIcon(context, "PRECURSOR_APPARATUS", x + 10, y + 10, 32);
        context.drawText(textRenderer, "Precursor Apparatus Ready to Supercraft: " + r.supercraftableCount(), x + 48, y + 14, 0xFFFACC15, false);
        context.drawText(textRenderer, "Lowest Part (Bottleneck): " + r.bottleneckSummary()
            + "   |   Delta: " + (r.profitPerSet() >= 0 ? "+" : "") + HudRenderer.formatCoins(r.profitPerSet()),
            x + 48, y + 28, 0xFF7DD3FC, false);

        int cols = 2;
        int gap = 10;
        int cardW = (w - gap) / cols;
        int cardH = 54;
        int gridY = y + 64;
        for (int i = 0; i < AutomatonTracker.PART_IDS.size(); i++) {
            String partId = AutomatonTracker.PART_IDS.get(i);
            int qty = Math.max(0, session.getActive().drops.getOrDefault(partId, 0));
            boolean isLowest = qty == r.supercraftableCount();
            int cx = x + (i % cols) * (cardW + gap);
            int cy = gridY + (i / cols) * (cardH + gap);

            context.fill(cx, cy, cx + cardW, cy + cardH, isLowest ? 0xFF071520 : 0xFF0A0A0E);
            context.drawBorder(cx, cy, cardW, cardH, isLowest ? 0xFF38BDF8 : ItemIconHelper.getAccentColor(partId));
            ItemIconHelper.renderIcon(context, partId, cx + 10, cy + 12, 28);
            context.drawText(textRenderer, partId.replace("_", " "), cx + 44, cy + 12, 0xFFFFFFFF, false);
            context.drawText(textRenderer, isLowest ? "LOWEST PART" : ("+" + (qty - r.supercraftableCount()) + " extra"),
                cx + 44, cy + 26, isLowest ? 0xFF38BDF8 : 0xFFA1A1AA, false);
            String qtyStr = String.valueOf(qty);
            context.drawText(textRenderer, qtyStr, cx + cardW - textRenderer.getWidth(qtyStr) - 12, cy + 20, 0xFFFACC15, false);
        }
    }

    private void renderForgeTab(DrawContext context) {
        int x = 24;
        int w = width - 48;
        int y = 58 - (int) scrollY;

        double instantTotal = 0.0;
        double offerTotal = 0.0;
        for (Map.Entry<String, Integer> e : session.getActive().drops.entrySet()) {
            ItemCatalog.TrackedItem item = ItemCatalog.getById(e.getKey());
            if (item == null) continue;
            if (item.fixedValue || item.bazaarId == null) {
                instantTotal += e.getValue() * item.fallbackPrice;
                offerTotal += e.getValue() * item.fallbackPrice;
            } else {
                instantTotal += e.getValue() * bazaar.getPriceById(item.bazaarId, false, item.fallbackPrice);
                offerTotal += e.getValue() * bazaar.getPriceById(item.bazaarId, true, item.fallbackPrice);
            }
        }

        context.fill(x, y, x + w, y + 32, 0xFF0A0A0E);
        context.drawBorder(x, y, w, 32, 0xFFFACC15);
        context.drawText(textRenderer, "Instant Sell: " + HudRenderer.formatCoins(instantTotal)
            + "   |   Sell Offer: " + HudRenderer.formatCoins(offerTotal)
            + "   (+" + HudRenderer.formatCoins(offerTotal - instantTotal) + " extra)",
            x + 12, y + 12, 0xFFFACC15, false);

        Map<String, Integer> ownedByBazaarId = new HashMap<>();
        for (Map.Entry<String, Integer> e : session.getActive().drops.entrySet()) {
            ItemCatalog.TrackedItem item = ItemCatalog.getById(e.getKey());
            if (item != null && item.bazaarId != null) {
                ownedByBazaarId.merge(item.bazaarId, e.getValue(), Integer::sum);
            }
        }
        List<ForgeRecipeCatalog.Evaluated> recipes =
            ForgeRecipeCatalog.evaluateAll(bazaar, ownedByBazaarId, config.quickForgePercent);

        int cy = y + 42;
        int cardH = 58;
        for (ForgeRecipeCatalog.Evaluated row : recipes) {
            if (cy + cardH >= 48 && cy <= height) {
                boolean prof = row.profitOffer() > 0;
                context.fill(x, cy, x + w, cy + cardH, 0xFF0A0A0E);
                context.drawBorder(x, cy, w, cardH, prof ? 0xFF34D399 : 0xFF27272A);
                ItemIconHelper.renderIcon(context, row.recipe().outputId(), x + 8, cy + 10, 22);

                context.drawText(textRenderer, row.recipe().name() + "  (" + row.craftableNow() + "x ready)", x + 36, cy + 8, 0xFFFFFFFF, false);
                StringBuilder req = new StringBuilder("Items: ");
                for (ForgeRecipeCatalog.Ingredient ing : row.recipe().inputs()) {
                    req.append(ing.qty()).append("x ").append(ing.label()).append("  ");
                }
                String reqStr = req.toString().trim();
                if (reqStr.length() > 54) reqStr = reqStr.substring(0, 53) + "…";
                context.drawText(textRenderer, reqStr, x + 36, cy + 22, 0xFFA1A1AA, false);

                String timeStr = row.effectiveTimeSec() == 0
                    ? "Time: Instant"
                    : "Time: " + HudRenderer.formatDuration(row.effectiveTimeSec()) + " (-" + config.quickForgePercent + "%)";
                context.drawText(textRenderer, timeStr, x + 36, cy + 36, 0xFFC084FC, false);

                String profitStr = (prof ? "+" : "-") + HudRenderer.formatCoins(Math.abs(row.profitOffer()))
                    + String.format(Locale.US, " (%+.1f%%)", row.marginPct());
                context.drawText(textRenderer, profitStr, x + w - textRenderer.getWidth(profitStr) - 10, cy + 12,
                    prof ? 0xFF34D399 : 0xFFFB7185, false);
                if (row.effectiveTimeSec() > 0 && prof) {
                    String rateStr = HudRenderer.formatCoins(row.coinsPerForgeHour()) + "/forge hr";
                    context.drawText(textRenderer, rateStr, x + w - textRenderer.getWidth(rateStr) - 10, cy + 32, 0xFFFACC15, false);
                }
            }
            cy += cardH + 8;
        }
    }
}
