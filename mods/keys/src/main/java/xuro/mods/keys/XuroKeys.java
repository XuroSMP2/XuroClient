package xuro.mods.keys;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

/** Tasten-HUD unten rechts: W A S D, Springen, linke und rechte Maustaste mit CPS. */
public class XuroKeys implements ClientModInitializer {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean ldown, rdown, visible = true;
    private static KeyMapping toggle;

    @Override
    public void onInitializeClient() {
        toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.xurokeys.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.xurosmp"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.consumeClick()) visible = !visible;
            long now = System.currentTimeMillis();
            boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
            if (l && !ldown) LEFT.add(now);
            if (r && !rdown) RIGHT.add(now);
            ldown = l; rdown = r;
            while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
            while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
        });
        HudRenderCallback.EVENT.register((g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!visible || mc.player == null || mc.options.hideGui) return;
            int x = g.guiWidth() - 78, y = g.guiHeight() - 92, s = 22, gap = 2;
            key(g, mc, x + s + gap, y, s, s, "W", mc.options.keyUp.isDown());
            key(g, mc, x, y + s + gap, s, s, "A", mc.options.keyLeft.isDown());
            key(g, mc, x + s + gap, y + s + gap, s, s, "S", mc.options.keyDown.isDown());
            key(g, mc, x + 2 * (s + gap), y + s + gap, s, s, "D", mc.options.keyRight.isDown());
            key(g, mc, x, y + 2 * (s + gap), 3 * s + 2 * gap, 14, "SPACE", mc.options.keyJump.isDown());
            int my = y + 2 * (s + gap) + 14 + gap;
            key(g, mc, x, my, (3 * s + 2 * gap) / 2 - 1, 20, "L " + LEFT.size(), l());
            key(g, mc, x + (3 * s + 2 * gap) / 2 + 1, my, (3 * s + 2 * gap) / 2 - 1, 20, "R " + RIGHT.size(), r());
        });
    }

    private static boolean l() { return ldown; }
    private static boolean r() { return rdown; }

    private static void key(GuiGraphics g, Minecraft mc, int x, int y, int w, int h, String label, boolean down) {
        g.fill(x, y, x + w, y + h, down ? 0xB0FFFFFF : 0x80000000);
        int col = down ? 0xFF101018 : 0xFFFFFFFF;
        g.drawString(mc.font, label, x + (w - mc.font.width(label)) / 2, y + (h - 8) / 2, col, false);
    }
}
