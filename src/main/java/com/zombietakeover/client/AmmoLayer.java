package com.zombietakeover.client;

import com.zombietakeover.item.AmmoKind;
import com.zombietakeover.registry.ModItems;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Just right of the hotbar: how much ammo the weapon in your hand has left in your inventory. */
public final class AmmoLayer {
    private AmmoLayer() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator()) return;
        AmmoKind kind = kindOf(p.getMainHandItem());
        if (kind == AmmoKind.NONE) kind = kindOf(p.getOffhandItem());
        if (kind == AmmoKind.NONE) return;

        int count = count(p.getInventory(), kind);
        Component text = Component.translatable("hud.zombietakeover.ammo_" + kind.name().toLowerCase(java.util.Locale.ROOT), count);
        int color = count == 0 ? 0xFF5555 : count <= 8 ? 0xFFFF55 : 0xFFFFFF;
        int w = mc.font.width(text);
        int x = g.guiWidth() / 2 + 91 + 8, y = g.guiHeight() - 16;
        g.fill(x - 3, y - 3, x + w + 3, y + mc.font.lineHeight + 1, 0x90000000);
        g.drawString(mc.font, text, x, y, color, true);
    }

    private static AmmoKind kindOf(ItemStack held) {
        return held.isEmpty() ? AmmoKind.NONE : AmmoKind.of(BuiltInRegistries.ITEM.getKey(held.getItem()).toString());
    }

    private static int count(Inventory inv, AmmoKind kind) {
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            boolean match = switch (kind) {
                case BULLETS -> s.is(ModItems.BULLET.get());
                case CELLS -> s.is(ModItems.ENERGY_CELL.get());
                case ARROWS -> s.is(ItemTags.ARROWS);
                case NONE -> false;
            };
            if (match) n += s.getCount();
        }
        return n;
    }
}
