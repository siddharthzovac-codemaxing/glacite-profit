package com.glaciteprofit.hud;

import com.glaciteprofit.GlaciteProfitClient;
import com.glaciteprofit.bazaar.BazaarClient;
import com.glaciteprofit.config.ProfitConfig;
import com.glaciteprofit.session.SessionManager;
import com.glaciteprofit.tracking.AreaDetector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;
import java.util.Locale;

public class HudRenderer {
    private final ProfitConfig config;
    private final SessionManager session;
    private final BazaarClient bazaar;
    private final AreaDetector area;

    public HudRenderer(ProfitConfig config, SessionManager session, BazaarClient bazaar, AreaDetector area) {
        this.config = config;
        this.session = session;
        this.bazaar = bazaar;
        this.area = area;
    }

    public void render(DrawContext context) {
        if (!GlaciteProfitClient.isHudVisible()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        TextRenderer tr = client.textRenderer;
        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();

        int x = Math.round((config.xPercent / 100.0f) * screenW);
        int y = Math.round((config.yPercent / 100.0f) * screenH);
        int pad = config.compactMode ? 5 : 7;
        int width = config.compactMode ? 176 : 210;

        SessionManager.Breakdown b = session.computeLiveTotals();
        List<SessionManager.TopDrop> top = config.showTopDrops ? session.getTopDrops(config.maxTopDrops) : List.of();

        int height = pad * 2 + 24;
        if (config.showMinedMobSplit) height += 11;
        if (config.showBazaarAge) height += 10;
        if (config.showTopDrops && !top.isEmpty()) height += 6 + top.size() * 14;

        int alpha = Math.max(25, Math.min(255, Math.round((config.opacity / 100.0f) * 255.0f)));
        int bgColor = (alpha << 24) | 0x050507;

        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0.0f);
        context.getMatrices().scale(config.scale, config.scale, 1.0f);

        context.fill(0, 0, width, height, bgColor);
        context.drawBorder(0, 0, width, height, 0xFF27272A);

        int cy = pad;
        String header = area.getCurrentZoneLabel() + (config.showTimer ? "  " + formatDuration(session.getActive().elapsedSeconds) : "");
        context.drawText(tr, header, pad, cy, 0xFF38BDF8, false);
        cy += 10;

        String totalStr = formatCoins(b.totalCoins());
        context.drawText(tr, totalStr, pad, cy, 0xFFFACC15, true);
        if (config.showCoinsPerHour) {
            String cphStr = formatCoins(b.coinsPerHour()) + "/hr";
            context.drawText(tr, cphStr, width - pad - tr.getWidth(cphStr), cy, 0xFF34D399, false);
        }
        cy += 12;

        if (config.showMinedMobSplit) {
            String split = "Mined " + formatCoins(b.minedCoins()) + "  |  Mob " + formatCoins(b.mobCoins());
            context.drawText(tr, split, pad, cy, 0xFFD4D4D8, false);
            cy += 11;
        }

        if (config.showBazaarAge) {
            long age = bazaar.getAgeSeconds();
            String bzText = age >= 0 ? ("BZ " + age + "s ago") : "BZ syncing...";
            context.drawText(tr, bzText, pad, cy, 0xFF71717A, false);
            cy += 10;
        }

        if (config.showTopDrops && !top.isEmpty()) {
            context.fill(pad, cy + 1, width - pad, cy + 2, 0xFF27272A);
            cy += 5;
            for (SessionManager.TopDrop td : top) {
                ItemIconHelper.renderIcon(context, td.item().id, pad, cy - 1, 11);
                String name = td.item().displayName;
                if (name.length() > 16) name = name.substring(0, 15) + "…";
                context.drawText(tr, name + " x" + td.qty(), pad + 14, cy + 1, 0xFFE4E4E7, false);
                String valStr = formatCoins(td.value());
                context.drawText(tr, valStr, width - pad - tr.getWidth(valStr), cy + 1, 0xFFFACC15, false);
                cy += 14;
            }
        }

        context.getMatrices().pop();
    }

    public static String formatCoins(double coins) {
        double abs = Math.abs(coins);
        String sign = coins < 0 ? "-" : "";
        if (abs >= 1_000_000_000.0) return String.format(Locale.US, "%s%.2fB", sign, abs / 1_000_000_000.0);
        if (abs >= 1_000_000.0) return String.format(Locale.US, "%s%.2fM", sign, abs / 1_000_000.0);
        if (abs >= 1_000.0) return String.format(Locale.US, "%s%.1fK", sign, abs / 1_000.0);
        return String.format(Locale.US, "%s%.0f", sign, abs);
    }

    public static String formatDuration(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) return String.format(Locale.US, "%dh %02dm", h, m);
        return String.format(Locale.US, "%02d:%02d", m, s);
    }
}
