package com.capybarasurvival.player;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.rules.Grazing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/** A capybara chewing a plant: a second of being slowed and exposed, then the food and the plant's removal. */
@EventBusSubscriber(modid = CapybaraSurvival.MODID)
public final class GrazeTracker {
    private record Chew(ServerLevel level, BlockPos pos, Block block, long due) {}

    private static final Map<ServerPlayer, Chew> CHEWING = new WeakHashMap<>();
    /** Told whenever a capybara finishes a bite (for run stats). */
    public static Consumer<ServerPlayer> onGrazed = p -> {};

    private GrazeTracker() {}

    public static boolean isEdible(BlockState state) { return Grazing.bite(id(state)).isPresent(); }

    /** Starts chewing the plant at {@code pos}; does nothing if it isn't food or this player is already chewing. */
    public static void start(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (CHEWING.containsKey(p) || !isEdible(state)) return;
        CHEWING.put(p, new Chew(level, pos.immutable(), state.getBlock(), level.getGameTime() + Grazing.CHEW_TICKS));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Grazing.CHEW_TICKS, 1, false, false));
        level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (CHEWING.isEmpty()) return;
        CHEWING.entrySet().removeIf(e -> {
            Chew c = e.getValue();
            if (c.level().getGameTime() < c.due()) return false;
            finish(e.getKey(), c);
            return true;
        });
    }

    private static void finish(ServerPlayer p, Chew c) {
        ServerLevel level = c.level();
        BlockState state = level.getBlockState(c.pos());
        if (!p.isAlive() || p.level() != level || !state.is(c.block()) || p.distanceToSqr(c.pos().getCenter()) > 4.5 * 4.5) return;
        Grazing.Bite bite = Grazing.bite(id(state)).orElseThrow();
        p.getFoodData().eat(bite.food(), 0.3f);
        remove(level, c.pos(), state, bite.replaceWith());
        level.playSound(null, c.pos(), SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.0f);
        onGrazed.accept(p);
    }

    private static void remove(ServerLevel level, BlockPos pos, BlockState state, String replaceWith) {
        if (Grazing.TOP.equals(replaceWith)) {
            BlockPos top = pos;
            while (level.getBlockState(top.above()).is(state.getBlock())) top = top.above();
            level.setBlock(top, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return;
        }
        BlockState replacement = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(replaceWith)).defaultBlockState();
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            BlockPos other = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            if (level.getBlockState(other).is(state.getBlock())) level.setBlock(other, replacement, Block.UPDATE_CLIENTS);
        }
        level.setBlock(pos, replacement, Block.UPDATE_ALL);
    }

    private static String id(BlockState state) { return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(); }
}
