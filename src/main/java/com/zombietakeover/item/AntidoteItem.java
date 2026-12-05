package com.zombietakeover.item;

import com.zombietakeover.match.MatchManager;
import com.zombietakeover.match.Team;
import com.zombietakeover.net.ClientMatchData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Drunk by a zombie player, it turns them back into a human. Useless to the living. */
public class AntidoteItem extends Item {
    public AntidoteItem(Properties props) { super(props); }

    private static boolean isZombie(Player p) {
        return p.level().isClientSide ? ClientMatchData.myTeam() == Team.ZOMBIE : MatchManager.isZombiePlayer(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!isZombie(player)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.zombietakeover.antidote_humans"), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer p) {
            MatchManager m = MatchManager.get(level);
            if (m != null && m.cure(p)) stack.consume(1, p);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return 32; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }
}
