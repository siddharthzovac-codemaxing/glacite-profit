package com.glaciteprofit;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.glaciteprofit.bazaar.BazaarClient;
import com.glaciteprofit.config.ProfitConfig;
import com.glaciteprofit.data.ItemCatalog;
import com.glaciteprofit.hud.BigTrackerScreen;
import com.glaciteprofit.hud.HudEditScreen;
import com.glaciteprofit.hud.HudRenderer;
import com.glaciteprofit.session.SessionData;
import com.glaciteprofit.session.SessionManager;
import com.glaciteprofit.tracking.AreaDetector;
import com.glaciteprofit.tracking.DropTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Glacite Profit — Fabric 1.21.4 Client Entrypoint (Yarn mappings).
 *
 * STRICT WATCHDOG & SAFETY COMPLIANCE:
 *  - ZERO Mixins (100% official Fabric API events).
 *  - ZERO deprecated callbacks (uses HudLayerRegistrationCallback, not HudRenderCallback).
 *  - Strictly READ-ONLY: never modifies/cancels/sends packets, never clicks GUIs,
 *    never automates inputs/chat/movement/rotations, never alters hitboxes or renders X-ray.
 */
public class GlaciteProfitClient implements ClientModInitializer {
    public static final String MOD_ID = "glaciteprofit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final Identifier HUD_LAYER_ID = Identifier.of(MOD_ID, "glacite_profit_hud");

    private static ProfitConfig config;
    private static BazaarClient bazaarClient;
    private static SessionManager sessionManager;
    private static AreaDetector areaDetector;
    private static DropTracker dropTracker;
    private static HudRenderer hudRenderer;

    private static KeyBinding toggleHudKey;
    private static KeyBinding saveSessionKey;
    private static KeyBinding newSessionKey;
    private static KeyBinding openMenuKey;

    private int inventoryPollTicks = 0;
    private int areaPollTicks = 0;
    private int bazaarPollTicks = 0;
    private int timerTicks = 0;

    @Override
    public void onInitializeClient() {
        config = ProfitConfig.load();
        bazaarClient = new BazaarClient(config);
        sessionManager = new SessionManager(config, bazaarClient);
        areaDetector = new AreaDetector();
        dropTracker = new DropTracker(config, sessionManager, areaDetector);
        hudRenderer = new HudRenderer(config, sessionManager, bazaarClient, areaDetector);

        // Register keybindings via Fabric KeyBindingHelper (Yarn InputUtil + GLFW)
        String category = "category." + MOD_ID + ".general";
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key." + MOD_ID + ".toggle_hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, category
        ));
        saveSessionKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key." + MOD_ID + ".save_session", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, category
        ));
        newSessionKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key." + MOD_ID + ".new_session", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, category
        ));
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key." + MOD_ID + ".open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, category
        ));

        // 1. Non-deprecated Fabric 1.21.4 HUD layer registration (Tracker ONLY)
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
            layeredDrawer.attachLayerAfter(
                IdentifiedLayer.MISC_OVERLAYS,
                HUD_LAYER_ID,
                (drawContext, tickCounter) -> hudRenderer.render(drawContext)
            )
        );

        // 2. Strictly read-only game chat & action-bar listener (never cancels or alters messages)
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String clean = Formatting.strip(message.getString());
            if (clean != null && !clean.isEmpty()) {
                dropTracker.handleChatMessage(clean);
            }
        });

        // 3. Read-only ItemTooltipCallback: shows live Bazaar unit value on tracked SkyBlock items
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            if (!config.showTooltipValues || stack.isEmpty()) return;
            ItemCatalog.TrackedItem item = matchStack(stack.get(DataComponentTypes.CUSTOM_DATA), stack.getName().getString());
            if (item == null) return;
            double unit = bazaarClient.getUnitPrice(item);
            String modeLabel = "sell_offer".equals(config.priceMode) ? "Sell Offer" : "Instant Sell";
            lines.add(Text.literal("BZ (" + modeLabel + "): ")
                .formatted(Formatting.GRAY)
                .append(Text.literal(HudRenderer.formatCoins(unit) + " ea").formatted(Formatting.GOLD))
                .append(Text.literal("  [" + HudRenderer.formatCoins(unit * stack.getCount()) + " stack]").formatted(Formatting.AQUA)));
        });

        // 4. Connection lifecycle events (read-only local state reset & auto-pause)
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
            dropTracker.resetInventoryBaseline()
        );
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            dropTracker.resetInventoryBaseline();
            if (config.autoPauseOnLobbyLeave) {
                sessionManager.setRunning(false);
            }
        });

        // 5. Client tick loop: keybinds, local timer, read-only scoreboard & inventory delta polling
        ClientTickEvents.END_CLIENT_TICK.register(this::onEndClientTick);

        // 6. Strictly client-side /gp commands (never sent to the server)
        registerClientCommands();

        // Kick off initial outbound read-only HTTPS GET from Hypixel public Bazaar API
        bazaarClient.refreshAsync();
        LOGGER.info("Glacite Profit initialized (Fabric 1.21.4, Yarn, Read-Only, 0 Mixins).");
    }

    private void onEndClientTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        while (toggleHudKey.wasPressed()) {
            toggleHud();
            sendLocalInfo("Tracker HUD " + (isHudVisible() ? "PINNED ON" : "HIDDEN"));
        }
        while (saveSessionKey.wasPressed()) {
            SessionData saved = sessionManager.saveCurrentSession(null);
            sendLocalInfo("Saved session '" + saved.name + "' (" + HudRenderer.formatCoins(saved.totalCoins) + ").");
        }
        while (newSessionKey.wasPressed()) {
            sessionManager.startNewSession(null, areaDetector.getCurrentZoneKey());
            sendLocalInfo("Started new tracking session.");
        }
        while (openMenuKey.wasPressed()) {
            client.setScreen(new BigTrackerScreen(config, sessionManager, bazaarClient, BigTrackerScreen.Tab.TRACKER));
        }

        // Read-only sidebar scoreboard check once per second
        if (++areaPollTicks >= 20) {
            areaPollTicks = 0;
            areaDetector.update(client);
            if (config.autoPauseOnLobbyLeave) {
                boolean tracked = areaDetector.isInTrackedZone(config.trackGlaciteTunnels, config.trackMineshafts);
                if (!tracked && sessionManager.isRunning()) {
                    sessionManager.setRunning(false);
                }
            }
        }

        // Read-only inventory count snapshot diff every 0.5 seconds (zero clicks/interactions)
        if (config.useInventoryDelta && ++inventoryPollTicks >= 10) {
            inventoryPollTicks = 0;
            dropTracker.pollInventoryDelta(client, areaDetector.getCurrentZone());
        }

        // Local session stopwatch
        if (++timerTicks >= 20) {
            timerTicks = 0;
            sessionManager.tickOneSecond();
        }

        // Periodic read-only public Bazaar API refresh
        int intervalTicks = Math.max(15, config.bazaarRefreshSeconds) * 20;
        if (++bazaarPollTicks >= intervalTicks) {
            bazaarPollTicks = 0;
            bazaarClient.refreshAsync();
        }
    }

    private void registerClientCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("gp")
                .executes(ctx -> {
                    toggleHud();
                    ctx.getSource().sendFeedback(prefix("Tracker HUD " + (isHudVisible() ? "PINNED ON" : "HIDDEN")));
                    return 1;
                })
                .then(ClientCommandManager.literal("gui").executes(ctx -> {
                    openScreen(BigTrackerScreen.Tab.TRACKER);
                    return 1;
                }))
                .then(ClientCommandManager.literal("menu").executes(ctx -> {
                    openScreen(BigTrackerScreen.Tab.TRACKER);
                    return 1;
                }))
                .then(ClientCommandManager.literal("tracker").executes(ctx -> {
                    openScreen(BigTrackerScreen.Tab.TRACKER);
                    return 1;
                }))
                .then(ClientCommandManager.literal("automatons").executes(ctx -> {
                    openScreen(BigTrackerScreen.Tab.AUTOMATONS);
                    return 1;
                }))
                .then(ClientCommandManager.literal("analyze").executes(ctx -> {
                    openScreen(BigTrackerScreen.Tab.FORGE);
                    return 1;
                }))
                .then(ClientCommandManager.literal("forge").executes(ctx -> {
                    openScreen(BigTrackerScreen.Tab.FORGE);
                    return 1;
                }))
                .then(ClientCommandManager.literal("hud")
                    .executes(ctx -> {
                        MinecraftClient mc = MinecraftClient.getInstance();
                        mc.execute(() -> mc.setScreen(new HudEditScreen(config)));
                        return 1;
                    })
                    .then(ClientCommandManager.literal("on").executes(ctx -> {
                        config.showOnHud = true;
                        config.save();
                        ctx.getSource().sendFeedback(prefix("Tracker pinned to player HUD."));
                        return 1;
                    }))
                    .then(ClientCommandManager.literal("off").executes(ctx -> {
                        config.showOnHud = false;
                        config.save();
                        ctx.getSource().sendFeedback(prefix("Tracker hidden from player HUD."));
                        return 1;
                    }))
                )
                .then(ClientCommandManager.literal("save")
                    .executes(ctx -> {
                        SessionData s = sessionManager.saveCurrentSession(null);
                        ctx.getSource().sendFeedback(prefix("Saved '" + s.name + "' (" + HudRenderer.formatCoins(s.totalCoins) + ")."));
                        return 1;
                    })
                    .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            SessionData s = sessionManager.saveCurrentSession(name);
                            ctx.getSource().sendFeedback(prefix("Saved '" + s.name + "' (" + HudRenderer.formatCoins(s.totalCoins) + ")."));
                            return 1;
                        })
                    )
                )
                .then(ClientCommandManager.literal("new")
                    .executes(ctx -> {
                        sessionManager.startNewSession(null, areaDetector.getCurrentZoneKey());
                        ctx.getSource().sendFeedback(prefix("Started a fresh tracking session."));
                        return 1;
                    })
                    .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            sessionManager.startNewSession(name, areaDetector.getCurrentZoneKey());
                            ctx.getSource().sendFeedback(prefix("Started session '" + name + "'."));
                            return 1;
                        })
                    )
                )
                .then(ClientCommandManager.literal("price")
                    .then(ClientCommandManager.literal("instant").executes(ctx -> {
                        config.priceMode = "instant_sell";
                        config.save();
                        ctx.getSource().sendFeedback(prefix("Bazaar mode set to Instant Sell."));
                        return 1;
                    }))
                    .then(ClientCommandManager.literal("offer").executes(ctx -> {
                        config.priceMode = "sell_offer";
                        config.save();
                        ctx.getSource().sendFeedback(prefix("Bazaar mode set to Sell Offer."));
                        return 1;
                    }))
                )
                .then(ClientCommandManager.literal("refresh").executes(ctx -> {
                    bazaarClient.refreshAsync();
                    ctx.getSource().sendFeedback(prefix("Refreshing live Bazaar prices..."));
                    return 1;
                }))
                .then(ClientCommandManager.literal("history").executes(ctx -> {
                    List<SessionData> recent = sessionManager.getSavedSessions();
                    if (recent.isEmpty()) {
                        ctx.getSource().sendFeedback(prefix("No saved sessions yet. Run /gp save [name]."));
                        return 1;
                    }
                    ctx.getSource().sendFeedback(prefix("Recent saved sessions:"));
                    int limit = Math.min(5, recent.size());
                    for (int i = 0; i < limit; i++) {
                        SessionData s = recent.get(i);
                        ctx.getSource().sendFeedback(Text.literal("  • " + s.name + ": " + HudRenderer.formatCoins(s.totalCoins)
                            + " (" + HudRenderer.formatCoins(s.coinsPerHour) + "/hr)").formatted(Formatting.GRAY));
                    }
                    return 1;
                }))
            )
        );
    }

    private static void openScreen(BigTrackerScreen.Tab tab) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new BigTrackerScreen(config, sessionManager, bazaarClient, tab)));
    }

    private static ItemCatalog.TrackedItem matchStack(NbtComponent customData, String displayName) {
        if (customData != null) {
            NbtCompound root = customData.copyNbt();
            NbtCompound extra = root.getCompound("ExtraAttributes");
            if (extra != null) {
                String sbId = extra.getString("id");
                if (sbId != null && !sbId.isEmpty()) {
                    ItemCatalog.TrackedItem byBazaar = ItemCatalog.getByBazaarId(sbId);
                    if (byBazaar != null) return byBazaar;
                }
            }
        }
        String clean = Formatting.strip(displayName);
        return clean != null ? ItemCatalog.matchDisplayName(clean, false) : null;
    }

    public static boolean isHudVisible() {
        return config != null && config.showOnHud;
    }

    public static void toggleHud() {
        if (config == null) return;
        config.showOnHud = !config.showOnHud;
        config.save();
    }

    public static void sendLocalInfo(String msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(prefix(msg), false);
        }
    }

    private static Text prefix(String msg) {
        return Text.literal("[Glacite Profit] ").formatted(Formatting.AQUA)
            .append(Text.literal(msg).formatted(Formatting.WHITE));
    }
}
