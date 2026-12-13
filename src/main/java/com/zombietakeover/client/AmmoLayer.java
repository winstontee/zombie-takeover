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
        if (p.getMainHandItem().getItem() instanceof com.zombietakeover.item.GunItem gun) {
            renderGun(g, mc, p, gun);
            return;
        }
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

    /** {@code 7 / 10  Bullets 64}: shots in the gun over its magazine, then the spare ammo; "Reloading" while it reloads. */
    private static void renderGun(GuiGraphics g, Minecraft mc, Player p, com.zombietakeover.item.GunItem gun) {
        var stats = com.zombietakeover.item.GunStats.of(gun.gun());
        int mag = com.zombietakeover.item.MagazineItemData.get(p.getMainHandItem(), stats);
        AmmoKind kind = stats.ammo() == com.zombietakeover.item.GunStats.AmmoType.BULLETS ? AmmoKind.BULLETS : AmmoKind.CELLS;
        Component spare = Component.translatable("hud.zombietakeover.ammo_" + kind.name().toLowerCase(java.util.Locale.ROOT), count(p.getInventory(), kind));
        Component magText = ClientGun.reloading()
                ? Component.translatable("hud.zombietakeover.reloading")
                : Component.literal(AmmoHud.magText(mag, stats.mag()));
        int magColor = ClientGun.reloading() ? AmmoHud.YELLOW : AmmoHud.color(mag, stats.mag());
        int x = g.guiWidth() / 2 + 91 + 8, y = g.guiHeight() - 16;
        int w1 = mc.font.width(magText), w2 = mc.font.width(spare);
        g.fill(x - 3, y - 3, x + w1 + 8 + w2 + 3, y + mc.font.lineHeight + 1, 0x90000000);
        g.drawString(mc.font, magText, x, y, magColor, true);
        g.drawString(mc.font, spare, x + w1 + 8, y, 0xAAAAAA, true);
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
