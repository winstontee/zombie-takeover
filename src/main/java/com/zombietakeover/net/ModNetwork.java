package com.zombietakeover.net;

import com.zombietakeover.ZombieTakeover;
import com.zombietakeover.city.CityLayout;
import com.zombietakeover.match.MatchManager;
import com.zombietakeover.match.Team;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = ZombieTakeover.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    private ModNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var reg = event.registrar("6");
        reg.playToClient(MatchSyncPayload.TYPE, MatchSyncPayload.CODEC, (p, ctx) -> ClientMatchData.latest = p);
        reg.playToClient(CityMapPayload.TYPE, CityMapPayload.CODEC,
                (p, ctx) -> ClientMatchData.layout = CityLayout.generate(p.seed(), p.markets(), p.depots()));
        reg.playToClient(OpenTeamChoicePayload.TYPE, OpenTeamChoicePayload.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientMatchData.onTeamChoice.accept(p.level2())));
        reg.playToClient(MatchEndPayload.TYPE, MatchEndPayload.CODEC, (p, ctx) -> {
            ClientMatchData.ended = p;
            ctx.enqueueWork(() -> ClientMatchData.onMatchEnd.accept(p));
        });
        reg.playToClient(GunShotPayload.TYPE, GunShotPayload.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientMatchData.onGunShot.accept(p)));
        reg.playToClient(ReloadStartedPayload.TYPE, ReloadStartedPayload.CODEC,
                (p, ctx) -> ctx.enqueueWork(() -> ClientMatchData.onReload.accept(p)));
        reg.playToServer(TriggerPayload.TYPE, TriggerPayload.CODEC, (p, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sp) com.zombietakeover.item.GunController.setTrigger(sp, p.down());
        });
        reg.playToServer(AimPayload.TYPE, AimPayload.CODEC, (p, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sp) com.zombietakeover.item.GunController.setAim(sp, p.aiming());
        });
        reg.playToServer(ReloadPayload.TYPE, ReloadPayload.CODEC, (p, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sp) com.zombietakeover.item.GunController.requestReload(sp);
        });
        reg.playToServer(NewMatchPayload.TYPE, NewMatchPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            MatchManager m = MatchManager.get(sp.level());
            if (m != null) m.requestNewMatch(sp.hasPermissions(2), sp);
        }));
        reg.playToServer(GoCreativePayload.TYPE, GoCreativePayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            MatchManager m = MatchManager.get(sp.level());
            if (m != null) m.goCreative(sp);
        }));
        reg.playToServer(ChooseTeamPayload.TYPE, ChooseTeamPayload.CODEC, (p, ctx) -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            MatchManager m = MatchManager.get(sp.level());
            if (m == null || p.team() < 1 || p.team() >= Team.values().length) return;
            m.chooseTeam(sp, Team.values()[p.team()]);
        });
    }
}
