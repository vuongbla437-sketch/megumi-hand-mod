package com.megumihand;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MegumiHandMod.MODID)
public final class ShikigamiEvents {
    private ShikigamiEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Scheduler.tick();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        Scheduler.clear();
    }

    /**
     * Shikigami are temporary. If one was saved to disk (world closed while it was alive),
     * it is not restored on the next load.
     */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(Moves.SHIKIGAMI_TAG)) {
            event.setCanceled(true);
        }
    }

    /**
     * Mahoraga adapts: every time it is hit by a damage type, it takes less damage from that type next time.
     */
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !victim.getTags().contains(Moves.MAHORAGA_TAG)) {
            return;
        }
        String key = "megumihand_adapt_" + event.getSource().type().msgId();
        CompoundTag data = victim.getPersistentData();
        int stacks = data.getInt(key);
        if (stacks > 0) {
            float reduction = Math.min(0.9F, stacks * 0.3F);
            event.setAmount(event.getAmount() * (1.0F - reduction));
            if (victim.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ENCHANT,
                        victim.getX(), victim.getY() + victim.getBbHeight() * 0.8D, victim.getZ(),
                        20, 0.5D, 0.6D, 0.5D, 0.3D);
            }
        }
        data.putInt(key, stacks + 1);
    }
}
