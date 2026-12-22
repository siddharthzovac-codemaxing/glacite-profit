package com.glaciteprofit.tracking;

import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Locale;

/**
 * Strictly read-only area detector using Yarn 1.21.4 ScoreboardEntry & Team.decorateName.
 */
public class AreaDetector {
    public enum Zone { NONE, GLACITE_TUNNELS, MINESHAFT, PRECURSOR_CITY }

    private volatile Zone currentZone = Zone.NONE;

    public void update(MinecraftClient client) {
        if (client.world == null) {
            currentZone = Zone.NONE;
            return;
        }

        Scoreboard scoreboard = client.world.getScoreboard();
        ScoreboardObjective sidebar = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        if (sidebar == null) {
            currentZone = Zone.NONE;
            return;
        }

        Zone detected = Zone.NONE;
        for (ScoreboardEntry entry : scoreboard.getScoreboardEntries(sidebar)) {
            if (entry.hidden()) continue;
            Text lineText = entry.display();
            if (lineText == null) {
                Team team = scoreboard.getScoreHolderTeam(entry.owner());
                lineText = Team.decorateName(team, Text.literal(entry.owner()));
            }
            String clean = Formatting.strip(lineText.getString());
            if (clean == null) continue;
            String lower = clean.toLowerCase(Locale.ROOT);

            if (lower.contains("mineshaft")) {
                detected = Zone.MINESHAFT;
                break;
            } else if (lower.contains("glacite tunnels")) {
                detected = Zone.GLACITE_TUNNELS;
            } else if (lower.contains("precursor") || lower.contains("lost precursor")) {
                detected = Zone.PRECURSOR_CITY;
            }
        }
        currentZone = detected;
    }

    public Zone getCurrentZone() {
        return currentZone;
    }

    public String getCurrentZoneKey() {
        return switch (currentZone) {
            case MINESHAFT -> "mineshaft";
            case GLACITE_TUNNELS -> "glacite_tunnels";
            case PRECURSOR_CITY -> "precursor_city";
            default -> "mixed";
        };
    }

    public String getCurrentZoneLabel() {
        return switch (currentZone) {
            case MINESHAFT -> "MINESHAFT";
            case GLACITE_TUNNELS -> "GLACITE TUNNELS";
            case PRECURSOR_CITY -> "PRECURSOR CITY";
            default -> "IDLE";
        };
    }

    public boolean isInTrackedZone(boolean trackTunnels, boolean trackMineshafts) {
        if (currentZone == Zone.GLACITE_TUNNELS && trackTunnels) return true;
        if (currentZone == Zone.MINESHAFT && trackMineshafts) return true;
        return currentZone == Zone.PRECURSOR_CITY;
    }
}
