package xuro.mods.sprint;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Dauersprint: Taste einmal druecken = Sprint bleibt an (die normalen Sprint-Regeln gelten weiter). */
public class XuroSprint implements ClientModInitializer {
    private static KeyMapping toggle;
    private static boolean on;

    @Override
    public void onInitializeClient() {
        toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.xurosprint.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.xurosmp"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean was = on;
            while (toggle.consumeClick()) on = !on;
            if (on && mc.player != null) mc.options.keySprint.setDown(true);
            else if (was && !on) mc.options.keySprint.setDown(false);
        });
        HudRenderCallback.EVENT.register((g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!on || mc.player == null || mc.options.hideGui) return;
            g.drawString(mc.font, "Sprint: AN", 4, g.guiHeight() - 14, 0xFF7DFF9A);
        });
    }
}
