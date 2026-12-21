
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

    public EncasedFanBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);

        EncasedFanBlockEntity fan = (EncasedFanBlockEntity) (Object) this;
        Direction flowDirection = fan.getAirFlowDirection();

        Component airflow;

        if (flowDirection == null) {
            airflow = Component.translatable("tooltip.teawutils.encased_fan.stopped")
                    .withStyle(ChatFormatting.GRAY);
        } else {
            boolean blowing = flowDirection == fan.getAirflowOriginSide();

            airflow = Component.translatable(
                            blowing
                                    ? "tooltip.teawutils.encased_fan.blowing"
                                    : "tooltip.teawutils.encased_fan.sucking"
                    ).withStyle(blowing ? ChatFormatting.AQUA : ChatFormatting.YELLOW)
                    .append(Component.translatable("tooltip.teawutils.encased_fan.air")
                            .withStyle(ChatFormatting.DARK_GRAY));
        }

        CreateLang.builder()
                .add(airflow)
                .forGoggles(tooltip);

        return true;
    }
}
