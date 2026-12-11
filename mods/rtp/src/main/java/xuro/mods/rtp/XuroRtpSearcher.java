package xuro.mods.rtp;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/**
 * XuroRTP Searcher: schickt wiederholt /rtp und prueft nach jedem Teleport das Biom.
 * Stoppt, sobald du im gesuchten Biom stehst (oder nach MAX_TRIES Versuchen).
 *   /xrtp <biom> [welt]   Suche starten, z. B. /xrtp cherry_grove
 *   /xrtp stop            Suche abbrechen
 */
public class XuroRtpSearcher implements ClientModInitializer {
    private static final int MAX_TRIES = 60;
    private static final int PAUSE_TICKS = 100;       // 5 s zwischen zwei Versuchen (RTP-Cooldown + Server schonen)
    private static final List<String> BIOMES = List.of("plains", "sunflower_plains", "forest", "flower_forest", "birch_forest",
            "dark_forest", "cherry_grove", "taiga", "snowy_plains", "ice_spikes", "desert", "savanna", "badlands", "eroded_badlands",
            "wooded_badlands", "jungle", "bamboo_jungle", "swamp", "mangrove_swamp", "meadow", "grove", "windswept_hills",
            "mushroom_fields", "pale_garden", "frozen_peaks", "jagged_peaks", "stony_peaks", "beach", "river", "warm_ocean");
    private static final List<String> WORLDS = List.of("overworld", "nether", "end");

    private enum Phase { SEND, ARRIVE, CHECK }

    private static boolean running;
    private static String target = "";
    private static String world = "overworld";
    private static Phase phase = Phase.SEND;
    private static int tries, wait, timeout;
    private static Vec3 from = Vec3.ZERO;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("xrtp")
                        .then(ClientCommandManager.literal("stop").executes(c -> { stop("Suche gestoppt."); return 1; }))
                        .then(ClientCommandManager.argument("biom", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(BIOMES, b))
                                .executes(c -> { start(StringArgumentType.getString(c, "biom"), "overworld"); return 1; })
                                .then(ClientCommandManager.argument("welt", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(WORLDS, b))
                                        .executes(c -> { start(StringArgumentType.getString(c, "biom"), StringArgumentType.getString(c, "welt")); return 1; })))));
        ClientTickEvents.END_CLIENT_TICK.register(XuroRtpSearcher::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> running = false);
        HudRenderCallback.EVENT.register((g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!running || mc.options.hideGui) return;
            String t = "RTP-Suche: " + target + "  (Versuch " + tries + "/" + MAX_TRIES + ")  /xrtp stop";
            g.drawString(mc.font, t, (g.guiWidth() - mc.font.width(t)) / 2, 6, 0xFF7DDCFF);
        });
    }

    private static void say(String msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[XuroRTP] " + msg), false);
    }

    private static void start(String biome, String w) {
        target = biome.toLowerCase(Locale.ROOT).replace("minecraft:", "");
        world = w.toLowerCase(Locale.ROOT);
        running = true; tries = 0; wait = 0; phase = Phase.SEND;
        say("Suche nach " + target + " in " + world + ". Stoppen mit /xrtp stop.");
    }

    private static void stop(String msg) {
        running = false;
        say(msg);
    }

    private static String currentBiome(Minecraft mc) {
        return mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("");
    }

    private static void tick(Minecraft mc) {
        if (!running || mc.player == null || mc.level == null) return;
        if (wait > 0) { wait--; return; }
        switch (phase) {
            case SEND -> {
                from = mc.player.position();
                mc.player.connection.sendCommand("rtp " + world);
                tries++;
                phase = Phase.ARRIVE;
                timeout = 400;
            }
            case ARRIVE -> {
                if (mc.player.position().distanceTo(from) > 30) { phase = Phase.CHECK; wait = 40; }
                else if (--timeout <= 0) { phase = Phase.SEND; wait = 40; }   // kein Teleport: nochmal
            }
            case CHECK -> {
                String b = currentBiome(mc);
                if (b.equals(target)) {
                    var p = mc.player.blockPosition();
                    running = false;
                    say("Gefunden: " + b + " bei " + p.getX() + " " + p.getY() + " " + p.getZ() + " nach " + tries + " Versuchen.");
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0f));
                } else if (tries >= MAX_TRIES) {
                    stop("Nichts gefunden nach " + MAX_TRIES + " Versuchen (zuletzt: " + b + ").");
                } else {
                    phase = Phase.SEND;
                    wait = PAUSE_TICKS;
                }
            }
        }
    }
}
