# Glacite Profit (Fabric 1.21.4 · Yarn Mappings)

Strictly **client-side, read-only** Hypixel SkyBlock mod built for **Minecraft 1.21.4**, **Fabric Loader 0.16.14**, **Fabric API 0.119.2+1.21.4**, and **Yarn 1.21.4+build.8**.

## Strict Watchdog & Safety Architecture
- **Zero Mixins**: 100% official Fabric API events (`HudLayerRegistrationCallback`, `ClientReceiveMessageEvents.GAME`, `ClientTickEvents.END_CLIENT_TICK`, `ItemTooltipCallback`, `ClientCommandRegistrationCallback`, `ClientPlayConnectionEvents`, `KeyBindingHelper`).
- **Zero deprecated APIs**: Uses `HudLayerRegistrationCallback` instead of the deprecated `HudRenderCallback`, and `DrawContext.drawTexture(RenderLayer::getGuiTextured, ...)`.
- **Strictly read-only**: Never sends or cancels packets, never automates inputs/clicks/movement/chat, never alters hitboxes, never renders X-ray.
- **No corpses / no powder**: Frozen Corpses, corpse keys/rewards, and all powder types are excluded at both catalog and parser layers.

## Features
- **Pure-black with color Mod Menu (`/gp gui`)**: Spacious individual item boxes with **44 bundled authentic Hypixel SkyBlock Wiki PNG textures**, live auto-tracked counts, and gold Bazaar values.
- **Separate Automaton Farming (`/gp automatons`)**: Dedicated Mod Menu tab tracking all 6 Automaton parts with wiki icons, lowest bottleneck readout, and Precursor Apparatus supercraft count (kept off the HUD).
- **3-Pillar Forge & Sell Order Analyzer (`/gp analyze`)**: Kept **off the HUD** inside the Mod Menu. Evaluates **Items Required**, **Forge Time** (with Quick Forge %), and **Profit Margin %**, plus compares **Instant Sell vs. Sell Offer**.
- **HUD Tracker Only (`/gp hud on|off`)**: Only the mined & Mineshaft mob drop Tracker can be pinned to the player HUD.
- **Read-Only Item Tooltips**: Shows live Bazaar unit & stack values when hovering tracked SkyBlock items.

## Client-Side Commands
- `/gp` — Toggle the Tracker HUD overlay
- `/gp gui` (or `/gp menu` / `/gp tracker`) — Open the Mod Menu (includes **HUD: ON/OFF** toggle)
- `/gp automatons` — Open the dedicated Automaton Farming & Precursor Apparatus tab
- `/gp analyze` (or `/gp forge`) — Open the non-HUD 3-pillar Forge & Sell Order Profit Analyzer
- `/gp hud on` / `/gp hud off` — Pin or hide the Tracker on the player HUD
- `/gp hud` — Drag-and-drop Tracker HUD positioner
- `/gp save [name]` — Save the current session to `config/glaciteprofit/sessions.json`
- `/gp new [name]` — Start a fresh session
- `/gp price instant|offer` — Switch Bazaar pricing mode
- `/gp refresh` — Force an immediate Bazaar API refresh
- `/gp history` — Show recent saved sessions

## Get the Playable `.jar` for Modrinth (Important!)
Modrinth App **only accepts a compiled `.jar` file** (not a `.zip` source archive or unzipped folder — that causes *"the path is not a file"*).

### Option A — Build in the Cloud (Zero Java Install)
1. Create a free GitHub repository (public or private).
2. Extract this zip and upload the contents (including `.github/workflows/build.yml`).
3. Open the **Actions** tab → click the completed **Build Fabric 1.21.4 Mod JAR** run → download **`glaciteprofit-fabric-1.21.4-jar`**.
4. Unzip that artifact once to get **`glaciteprofit-2.0.0.jar`** and drop it into Modrinth App!

### Option B — Build Locally (1-Click Script)
1. Install **JDK 21** (Eclipse Temurin 21) and **Gradle 8.11+**.
2. Extract this zip and run **`BUILD_MOD.bat`** (Windows) or **`chmod +x build_mod.sh && ./build_mod.sh`** (macOS/Linux).
3. Your compiled remapped mod JAR will appear at:
   `build/libs/glaciteprofit-2.0.0.jar` (ignore `-sources.jar`).

## Add to Fabric 1.21.4 on Modrinth App
1. Open the **Modrinth App**.
2. Create or open a **Fabric 1.21.4** instance and make sure **Fabric API** is installed.
3. Click **Open folder → mods**, drop in **`glaciteprofit-2.0.0.jar`**, and launch!
