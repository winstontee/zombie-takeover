package com.zombietakeover.entity;

import com.zombietakeover.match.MatchManager;
import com.zombietakeover.match.Team;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Who is on which side of the outbreak. Only meaningful on the server. */
public final class Sides {
    private Sides() {}

    public static boolean isZombie(LivingEntity e) {
        if (!e.isAlive()) return false;
        if (e instanceof ZombieFollower) return true;
        if (e instanceof FeralCat c) return c.side() == Team.ZOMBIE;
        return e instanceof Player p && MatchManager.isZombiePlayer(p);
    }

    public static boolean isHuman(LivingEntity e) {
        if (!e.isAlive()) return false;
        if (e instanceof Civilian || e instanceof Guard) return true;
        if (e instanceof FeralCat c) return c.side() == Team.HUMAN;
        return e instanceof Player p && MatchManager.isHumanPlayer(p);
    }
}
