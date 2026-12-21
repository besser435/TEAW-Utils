package me.besser.teawutils.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(EncasedFanBlockEntity.class)
public abstract class EncasedFanBlockEntityMixin extends KineticBlockEntity {

    public EncasedFanBlockEntityMixin(
            BlockEntityType<?> type,
            BlockPos pos,
            BlockState state
    ) {
        super(type, pos, state);
    }

    @Override
    public boolean addToGoggleTooltip(
            List<Component> tooltip,
            boolean isPlayerSneaking
    ) {
        boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);

        EncasedFanBlockEntity fan = (EncasedFanBlockEntity) (Object) this;

        Direction flowDirection = fan.getAirFlowDirection();

        String translationKey;

        if (flowDirection == null) {
            translationKey = "tooltip.teawutils.encased_fan.stopped";
        } else if (flowDirection == fan.getAirflowOriginSide()) {
            translationKey = "tooltip.teawutils.encased_fan.blowing";
        } else {
            translationKey = "tooltip.teawutils.encased_fan.sucking";
        }

        CreateLang.builder()
                .add(Component.translatable(translationKey)
                        .withStyle(ChatFormatting.AQUA))
                .forGoggles(tooltip);

        return true;
    }
}
