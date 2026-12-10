package com.zombietakeover.world;

import com.zombietakeover.city.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** Turns lot-local building plans (door on the local north side) to face the lot's street. */
public final class LotRotation {
    private LotRotation() {}

    public static Rotation of(Lot lot) {
        return switch (lot.facing()) {
            case NORTH -> Rotation.NONE;
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
        };
    }

    public static BlockState rotate(Lot lot, BlockState state) { return state.rotate(of(lot)); }

    public static Direction rotate(Lot lot, Direction dir) { return of(lot).rotate(dir); }

    /** A lot-local {lx, dy, lz} cell as a world position. */
    public static BlockPos at(Lot lot, int[] cell) {
        int[] w = lot.toWorld(cell[0], cell[2]);
        return new BlockPos(w[0], CityBuilder.FLOOR_Y + cell[1], w[1]);
    }
}
