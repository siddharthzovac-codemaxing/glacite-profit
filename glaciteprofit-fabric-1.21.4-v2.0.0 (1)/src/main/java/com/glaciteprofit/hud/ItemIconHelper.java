package com.glaciteprofit.hud;

import com.glaciteprofit.GlaciteProfitClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ItemIconHelper {
    private static final Map<String, Identifier> CACHE = new ConcurrentHashMap<>();

    public static Identifier getTexture(String itemId) {
        String key = normalizeTextureKey(itemId);
        return CACHE.computeIfAbsent(key, k ->
            Identifier.of(GlaciteProfitClient.MOD_ID, "textures/item/" + k + ".png")
        );
    }

    public static void renderIcon(DrawContext context, String itemId, int x, int y, int size) {
        Identifier tex = getTexture(itemId);
        context.drawTexture(RenderLayer::getGuiTextured, tex, x, y, 0.0f, 0.0f, size, size, size, size);
    }

    private static String normalizeTextureKey(String itemId) {
        if (itemId == null) return "glacite_jewel";
        String up = itemId.toUpperCase(Locale.ROOT);
        if (up.equals("MOB_GLACITE_JEWEL")) return "glacite_jewel";
        if (up.equals("MOB_ENCHANTED_GLACITE")) return "enchanted_glacite";
        if (up.equals("MOB_FINE_PERIDOT")) return "fine_peridot_gem";
        if (up.equals("MOB_GLACITE_CHUNK")) return "glacite_shard";
        if (up.equals("MOB_GLACITE_AMALGAMATION")) return "glacite_amalgamation";
        if (up.equals("MOB_GLACITE_ARMOR")) return "glacite_armor";
        return up.toLowerCase(Locale.ROOT);
    }

    public static int getAccentColor(String itemId) {
        if (itemId == null) return 0xFF38BDF8;
        String k = itemId.toUpperCase(Locale.ROOT).replace("MOB_", "");
        if (k.contains("UMBER")) return 0xFFFB923C;
        if (k.contains("TUNGSTEN")) return 0xFF94A3B8;
        if (k.contains("PERIDOT")) return 0xFF84CC16;
        if (k.contains("AQUAMARINE")) return 0xFF06B6D4;
        if (k.contains("CITRINE")) return 0xFFF59E0B;
        if (k.contains("ONYX")) return 0xFF71717A;
        if (k.contains("JASPER")) return 0xFFE879F9;
        if (k.contains("SUSPICIOUS_SCRAP") || k.contains("RAW_COINS")) return 0xFFFACC15;
        if (k.contains("SYNTHETIC_HEART")) return 0xFFFB7185;
        if (k.contains("FTX_3070") || k.contains("ROBOTRON")) return 0xFFA78BFA;
        if (k.contains("SUPERLITE_MOTOR")) return 0xFFF59E0B;
        if (k.contains("PRECURSOR")) return 0xFFC084FC;
        if (k.contains("MITHRIL")) return 0xFF2DD4BF;
        return 0xFF38BDF8;
    }
}
