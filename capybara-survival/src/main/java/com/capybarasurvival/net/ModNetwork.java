package com.capybarasurvival.net;

import com.capybarasurvival.CapybaraSurvival;
import com.capybarasurvival.player.CapybaraPlayer;
import com.capybarasurvival.player.Grab;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = CapybaraSurvival.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    private ModNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var reg = event.registrar("1");
        reg.playToClient(RunSyncPayload.TYPE, RunSyncPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            boolean changed = CapybaraPlayer.clientWetlands != p.wetlands();
            ClientRunData.latest = p;
            CapybaraPlayer.clientWetlands = p.wetlands();
            if (changed) ClientRunData.onWetlandsChanged.run();
        }));
        reg.playToServer(BreakFreePayload.TYPE, BreakFreePayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) Grab.press(sp);
        }));
        reg.playToClient(AlarmPayload.TYPE, AlarmPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientRunData.onAlarm.accept(p)));
        reg.playToClient(RunEndPayload.TYPE, RunEndPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            ClientRunData.ended = p;
            ClientRunData.onRunEnd.accept(p);
        }));
    }
}
