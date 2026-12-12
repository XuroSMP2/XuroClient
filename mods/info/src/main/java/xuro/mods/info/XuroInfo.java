package xuro.mods.info;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Info-HUD unten links: Koordinaten, Biom, Himmelsrichtung, Uhrzeit. */
public class XuroInfo implements ClientModInitializer {
    private static boolean visible = true;
    private static KeyMapping toggle;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public void onInitializeClient() {
        toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.xuroinfo.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, "key.categories.xurosmp"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { while (toggle.consumeClick()) visible = !visible; });
        HudRenderCallback.EVENT.register((g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!visible || mc.player == null || mc.level == null || mc.options.hideGui) return;
            var p = mc.player.blockPosition();
            String biome = mc.level.getBiome(p).unwrapKey().map(k -> k.location().getPath()).orElse("?").replace('_', ' ');
            String dir = switch (mc.player.getDirection()) {
                case NORTH -> "Norden (-Z)"; case SOUTH -> "Süden (+Z)"; case WEST -> "Westen (-X)"; case EAST -> "Osten (+X)"; default -> "?";
            };
            int y = g.guiHeight() - 58;
            g.drawString(mc.font, "XYZ " + p.getX() + " " + p.getY() + " " + p.getZ(), 4, y, 0xFFFFFFFF);
            g.drawString(mc.font, "Biom " + biome, 4, y + 10, 0xFF7DDCFF);
            g.drawString(mc.font, "Blick " + dir, 4, y + 20, 0xFFE0E0E0);
            g.drawString(mc.font, "Uhr " + LocalTime.now().format(CLOCK), 4, y + 30, 0xFFFFD84D);
        });
    }
}
