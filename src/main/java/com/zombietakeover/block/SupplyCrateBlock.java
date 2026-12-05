package com.zombietakeover.block;

import com.zombietakeover.city.LotType;
import net.minecraft.world.level.block.Block;

/** Food or ammo crate. A market or depot falls when all of its crates are broken. */
public class SupplyCrateBlock extends Block {
    private final LotType site;

    public SupplyCrateBlock(LotType site, Properties props) {
        super(props);
        this.site = site;
    }

    public LotType site() { return site; }
}
