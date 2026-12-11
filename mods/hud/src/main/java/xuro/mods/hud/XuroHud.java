package xuro.mods.hud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

/** FPS, Ping, CPS und Ruestungs-Haltbarkeit oben links. */
public class XuroHud implements ClientModInitializer {
    private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
    private static boolean lastDown;
    private static boolean visible = true;
    private static KeyMapping toggle;

    @Override
    public void onInitializeClient() {
        toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.xurohud.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.xurosmp"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.consumeClick()) visible = !visible;
            boolean down = mc.options.keyAttack.isDown();
            long now = System.currentTimeMillis();
            if (down && !lastDown) CLICKS.add(now);
            lastDown = down;
            while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.poll();
        });
        HudRenderCallback.EVENT.register((g, delta) -> render(g));
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!visible || mc.player == null || mc.options.hideGui) return;
        int x = 4, y = 4;
        int ping = 0;
        if (mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) ping = info.getLatency();
        }
        y = line(g, mc, "FPS " + mc.getFps(), x, y, 0xFF7DDCFF);
        y = line(g, mc, "Ping " + ping + " ms", x, y, ping < 80 ? 0xFF7DFF9A : ping < 160 ? 0xFFFFD84D : 0xFFFF5555);
        y = line(g, mc, "CPS " + CLICKS.size(), x, y, 0xFFE0E0E0);
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] names = {"Helm", "Brust", "Hose", "Schuhe"};
        for (int i = 0; i < slots.length; i++) {
            ItemStack s = mc.player.getItemBySlot(slots[i]);
            if (s.isEmpty() || !s.isDamageableItem()) continue;
            int max = s.getMaxDamage(), left = max - s.getDamageValue();
            float f = max == 0 ? 1f : (float) left / max;
            int col = f > 0.5f ? 0xFF7DFF9A : f > 0.2f ? 0xFFFFD84D : 0xFFFF5555;
            y = line(g, mc, names[i] + " " + left + "/" + max, x, y, col);
        }
    }

    private static int line(GuiGraphics g, Minecraft mc, String text, int x, int y, int color) {
        g.drawString(mc.font, text, x, y, color);
        return y + 10;
    }
}
