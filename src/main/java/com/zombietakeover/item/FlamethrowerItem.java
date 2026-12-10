package com.zombietakeover.item;

import com.zombietakeover.entity.AntidoteTurret;
import com.zombietakeover.entity.Sides;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Hold to spray fire in a short cone: zombies in it catch alight. Burns an Energy Cell every few ticks. Only mobs
 * burn: the flames never set blocks on fire.
 */
public class FlamethrowerItem extends Item {
    public static final double RANGE = 6;
    /** cos of the cone's half-angle (25 degrees). */
    private static final double CONE = Math.cos(Math.toRadians(25));
    public static final int TICKS_PER_CELL = 4;
    public static final int BURN_SECONDS = 5;
    public static final float HIT_DAMAGE = 2f;

    public FlamethrowerItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        if (Beam.findCells(player).isEmpty() && !player.getAbilities().instabuild) {
            Beam.dryFire(player);
            return InteractionResultHolder.fail(gun);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(gun);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel sl) || !(user instanceof Player player)) return;
        int held = getUseDuration(stack, user) - remaining;
        if (held % TICKS_PER_CELL == 0 && !Beam.spendCells(player, 1)) {
            player.stopUsingItem();
            Beam.dryFire(player);
            return;
        }
        if (held % 2 == 0) spray(sl, player, player.getEyePosition(), player.getLookAngle());
    }

    /** One puff of flame along {@code aim}. */
    public static void spray(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 aim) {
        Vec3 unit = aim.normalize();
        boolean zombieSide = Sides.isZombie(shooter);
        var box = shooter.getBoundingBox().inflate(RANGE);
        for (LivingEntity l : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (l == shooter || !l.isAlive() || l instanceof AntidoteTurret) continue;
            if (!(zombieSide ? Sides.isHuman(l) : Sides.isZombie(l))) continue;
            Vec3 to = l.getBoundingBox().getCenter().subtract(from);
            if (to.length() > RANGE + 0.5 || to.normalize().dot(unit) < CONE) continue;
            var wall = level.clip(new ClipContext(from, l.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
            if (wall.getType() != HitResult.Type.MISS) continue;
            l.igniteForSeconds(BURN_SECONDS);
            Beam.hurt(level, shooter, l, HIT_DAMAGE);
        }
        for (int i = 0; i < 6; i++) {
            double d = 0.6 + level.random.nextDouble() * RANGE;
            Vec3 p = from.add(unit.scale(d)).add(level.random.triangle(0, 0.08 * d), level.random.triangle(0, 0.08 * d) - 0.2, level.random.triangle(0, 0.08 * d));
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0, 0, 0, 0.01);
        }
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.3f, 1.4f);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.zombietakeover.flamethrower.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
