package xuro.mods.effects;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Aktive Traenke mit Restzeit (rechts oben) und Totem-Anzahl (rechts unten ueber der Hotbar-Seite). */
public class XuroEffects implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register((g, delta) -> render(g));
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int right = g.guiWidth() - 4, y = 4;
        for (MobEffectInstance e : mc.player.getActiveEffects()) {
            String name = e.getEffect().value().getDisplayName().getString();
            if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
            String time = e.isInfiniteDuration() ? "\u221e" : fmt(e.getDuration() / 20);
            int col = !e.isInfiniteDuration() && e.getDuration() < 200 ? 0xFFFF5555 : 0xFFE0E0E0;
            String t = name + "  " + time;
            g.drawString(mc.font, t, right - mc.font.width(t), y, col);
            y += 10;
        }
        int totems = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
        }
        if (totems > 0) {
            String t = "Totems " + totems;
            g.drawString(mc.font, t, right - mc.font.width(t), y + 4, 0xFFFFD84D);
        }
    }

    private static String fmt(int sec) {
        return (sec / 60) + ":" + String.format("%02d", sec % 60);
    }
}
