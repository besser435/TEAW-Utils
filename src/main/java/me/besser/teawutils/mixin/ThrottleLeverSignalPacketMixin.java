package me.besser.teawutils.mixin;

import foundry.veil.api.network.handler.ServerPacketContext;
import me.besser.teawutils.opac.OpacProtectionCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
        targets = "dev.simulated_team.simulated.network.packets.ThrottleLeverSignalPacket",
        remap = false
)
public abstract class ThrottleLeverSignalPacketMixin {

    @Shadow
    @Final
    private BlockPos pos;

    @Inject(
            method = "handle(Lfoundry/veil/api/network/handler/ServerPacketContext;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/simulated_team/simulated/content/blocks/throttle_lever/ThrottleLeverBlockEntity;setSignal(I)V"
            ),
            cancellable = true,
            remap = false
    )
    private void utils$checkClaim(
            ServerPacketContext context,
            CallbackInfo ci
    ) {
        ServerPlayer player = context.player();

        if (OpacProtectionCompat.isInteractionBlocked(player, this.pos)) {
            ci.cancel();
        }
    }
}