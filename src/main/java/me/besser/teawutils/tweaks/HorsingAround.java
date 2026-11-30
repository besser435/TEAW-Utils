package me.besser.teawutils.tweaks;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

public class HorsingAround {

    /*
    TODO: State is not saved.
    The Horse will fall and restart its warmup period on server/world restarts.

    Maybe add a config to disable this. Make sure it will still revert harts to non harts if disabled though.
     */

    private static final String HORSE_NAME = "Hatrickexe";

    private static final int SPIN_WARMUP = 100;
    private static final float SPIN_SPEED = 45.0F;

    private static final double ASCENT_SPEED = 1;
    private static final int SOUND_INTERVAL = 12;


    private static final Map<Horse, Integer> ACTIVE_HORSES =
            new WeakHashMap<>();

    private HorsingAround() {}

    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();

        if (!(entity instanceof Horse horse)) {
            return;
        }

        // Server only
        if (horse.level().isClientSide()) {
            return;
        }

        if (!horse.hasCustomName()
                || !HORSE_NAME.equalsIgnoreCase(Objects.requireNonNull(horse.getCustomName()).getString())) {

            Integer previousTicks = ACTIVE_HORSES.remove(horse);

            // Ignore horses that aren't harts
            if (previousTicks == null) {
                return;
            }

            // Restore harts who are no longer hart
            horse.setNoGravity(false);

            if (previousTicks <= SPIN_WARMUP) {
                return;
            }

            Vec3 velocity = horse.getDeltaMovement();

            horse.setDeltaMovement(
                    velocity.x,
                    0.0,
                    velocity.z
            );

            return;
        }

        // Increment timer
        int ticks = ACTIVE_HORSES.merge(horse, 1, Integer::sum);

        // Spin
        float yaw = (horse.getYRot() + SPIN_SPEED) % 360.0F;

        horse.setYRot(yaw);
        horse.setYBodyRot(yaw);
        horse.setYHeadRot(yaw);

        // Play horse noises
        if (ticks % SOUND_INTERVAL == 0) {
            float pitch = 0.8F + horse.getRandom().nextFloat() * 0.4F;

            horse.playSound(
                    horse.getRandom().nextBoolean()
                            ? SoundEvents.HORSE_AMBIENT
                            : SoundEvents.HORSE_ANGRY,
                    1.0F,
                    pitch
            );
        }

        // Initial spin phase
        if (ticks <= SPIN_WARMUP) {
            horse.setNoGravity(false);
            return;
        }

        // Death sound on takeoff
        if (ticks == SPIN_WARMUP + 1) {
            horse.playSound(SoundEvents.HORSE_DEATH, 1.0F, 1.0F);
        }

        // Delete after passing the build limit
        if (horse.getY() >= horse.level().getMaxBuildHeight()) {
            ACTIVE_HORSES.remove(horse);
            horse.discard();
            return;
        }

        horse.setNoGravity(true);

        horse.setDeltaMovement(
                0.0,
                ASCENT_SPEED,
                0.0
        );
    }
}