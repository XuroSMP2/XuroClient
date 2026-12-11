package xuro.mods.chat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.Locale;

/** Ping-Ton, wenn dein Name in einer Chatnachricht von jemand anderem steht. */
public class XuroChat implements ClientModInitializer {
    private static long last;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            if (sender != null && sender.getId().equals(mc.player.getUUID())) return;
            String me = mc.player.getName().getString().toLowerCase(Locale.ROOT);
            if (me.isEmpty() || !message.getString().toLowerCase(Locale.ROOT).contains(me)) return;
            long now = System.currentTimeMillis();
            if (now - last < 1500) return;   // nicht bei jeder Zeile hintereinander
            last = now;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.6f));
        });
    }
}
