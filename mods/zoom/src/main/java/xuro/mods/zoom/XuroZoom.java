package xuro.mods.zoom;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Zoom: solange die Taste gehalten wird, ist das Sichtfeld klein. Danach wird es wiederhergestellt. */
public class XuroZoom implements ClientModInitializer {
    private static final int ZOOM_FOV = 30;
    private static KeyMapping zoom;
    private static Integer saved;

    @Override
    public void onInitializeClient() {
        zoom = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.xurozoom.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.xurosmp"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (zoom.isDown() && mc.screen == null && mc.player != null) {
                if (saved == null) saved = mc.options.fov().get();
                mc.options.fov().set(ZOOM_FOV);
            } else if (saved != null) {
                mc.options.fov().set(saved);
                saved = null;
            }
        });
    }
}
