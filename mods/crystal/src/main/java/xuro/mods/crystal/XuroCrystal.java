package xuro.mods.crystal;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * Crystal Optimizer (nur Anzeige): Schlaegst du einen Endkristall, verschwindet er sofort aus deiner Ansicht,
 * ohne auf die Antwort des Servers zu warten. Der Angriff selbst wird ganz normal gesendet.
 * HUD: Anzahl Kristalle und Obsidian im Inventar und Status (Taste K).
 */
public class XuroCrystal implements ClientModInitializer {
    private static boolean enabled = true;
    private static KeyMapping toggle;
    private static int crystals, obsidian, tick;

    @Override
    public void onInitializeClient() {
        toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.xurocrystal.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.xurosmp"));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (enabled && level.isClientSide() && entity instanceof EndCrystal) entity.discard();
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.consumeClick()) enabled = !enabled;
            if (mc.player == null || ++tick % 10 != 0) return;
            int c = 0, o = 0;
            var inv = mc.player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(Items.END_CRYSTAL)) c += s.getCount();
                else if (s.is(Items.OBSIDIAN)) o += s.getCount();
            }
            crystals = c; obsidian = o;
        });
        HudRenderCallback.EVENT.register((g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui) return;
            int x = g.guiWidth() / 2 + 100, y = g.guiHeight() - 46;
            g.drawString(mc.font, "Crystal Opt: " + (enabled ? "AN" : "AUS"), x, y, enabled ? 0xFF7DFF9A : 0xFFFF5555);
            g.drawString(mc.font, "Kristalle " + crystals, x, y + 10, 0xFFE0A0FF);
            g.drawString(mc.font, "Obsidian " + obsidian, x, y + 20, 0xFFB0B0B0);
        });
    }
}
