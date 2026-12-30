package mrfaza.statisticmerge.mixin;

import mrfaza.statisticmerge.StatisticMerge;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = "handleAwardStats", at = @At("TAIL"))
	private void statisticmerge$onStats(ClientboundAwardStatsPacket packet, CallbackInfo ci) {
		StatisticMerge.onStatsReceived();
	}
}
