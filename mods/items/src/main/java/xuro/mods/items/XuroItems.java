package xuro.mods.items;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.Map;

/** Item-HUD links in der Mitte: Symbol und Anzahl wichtiger Items (nur wenn du welche hast). */
public class XuroItems implements ClientModInitializer {
    private static final Item[] WATCH = {Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.EXPERIENCE_BOTTLE,
            Items.ARROW, Items.FIREWORK_ROCKET, Items.COOKED_BEEF, Items.WATER_BUCKET, Items.COBWEB};
    private static boolean visible = true;
    private static KeyMapping toggle;
    private static final Map<Item, Integer> COUNTS = new LinkedHashMap<>();
    private static int tick;

    @Override
    public void onInitializeClient() {
        toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.xuroitems.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, "key.categories.xurosmp"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.consumeClick()) visible = !visible;
            if (mc.player == null || ++tick % 10 != 0) return;
            COUNTS.clear();
            var inv = mc.player.getInventory();
            for (Item it : WATCH) {
                int n = 0;
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack s = inv.getItem(i);
                    if (s.is(it)) n += s.getCount();
                }
                if (n > 0) COUNTS.put(it, n);
            }
        });
        HudRenderCallback.EVENT.register((g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!visible || mc.player == null || mc.options.hideGui || COUNTS.isEmpty()) return;
            int x = 4, y = g.guiHeight() / 2 - COUNTS.size() * 9;
            for (var e : COUNTS.entrySet()) {
                g.renderItem(new ItemStack(e.getKey()), x, y);
                g.drawString(mc.font, String.valueOf(e.getValue()), x + 19, y + 4, 0xFFFFFFFF);
                y += 18;
            }
        });
    }
}
