package com.megumihand;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Implementation of every move. All summons use vanilla mobs/particles so the mod needs no
 * custom models; swap them for custom entities later if you want unique visuals.
 */
public final class Moves {
    public static final String SHIKIGAMI_TAG = "megumihand_shikigami";
    public static final String MAHORAGA_TAG = "megumihand_mahoraga";
    public static final String DOMAIN_KEY = "megumihand_domain_until";

    /** Life force paid to summon Mahoraga (6.0 = 3 hearts). Creative players pay nothing. */
    public static final float MAHORAGA_HEALTH_COST = 6.0F;

    private static final int DOG_LIFE = 20 * 20;
    private static final int MAHORAGA_LIFE = 20 * 45;
    private static final int DOMAIN_DURATION = 20 * 15;
    private static final double DOMAIN_RADIUS = 14.0D;

    private static final DustParticleOptions TONGUE_DUST =
            new DustParticleOptions(new Vector3f(0.95F, 0.35F, 0.45F), 1.3F);

    private Moves() {
    }

    public static boolean cast(Move move, ServerPlayer p, ServerLevel level) {
        return switch (move) {
            case DIVINE_DOGS -> divineDogs(p, level);
            case NUE -> nue(p, level);
            case TOAD -> toad(p, level);
            case MAX_ELEPHANT -> maxElephant(p, level);
            case RABBIT_ESCAPE -> rabbitEscape(p, level);
            case WELLS_ABYSS -> wellsAbyss(p, level);
            case LURKING_SHADOW -> lurkingShadow(p, level);
            case MAHORAGA -> mahoraga(p, level);
            case CHIMERA_SHADOW_GARDEN -> chimeraShadowGarden(p, level);
        };
    }

    // ------------------------------------------------------------------ Divine Dogs

    /** Two tamed wolves (black + white collars) that fight for you for 20 seconds. */
    private static boolean divineDogs(ServerPlayer p, ServerLevel level) {
        Vec3 flat = flatLook(p);
        Vec3 side = new Vec3(-flat.z, 0.0D, flat.x);
        LivingEntity target = rayTarget(p, 24.0D);

        for (int i = 0; i < 2; i++) {
            Wolf wolf = EntityType.WOLF.create(level);
            if (wolf == null) {
                continue;
            }
            Vec3 pos = p.position().add(flat.scale(2.0D)).add(side.scale(i == 0 ? 1.2D : -1.2D));
            wolf.moveTo(pos.x, pos.y, pos.z, p.getYRot(), 0.0F);
            wolf.tame(p);
            wolf.setCollarColor(i == 0 ? DyeColor.BLACK : DyeColor.WHITE);
            wolf.setCustomName(Component.translatable(
                    i == 0 ? "shikigami.megumihand.divine_dog_black" : "shikigami.megumihand.divine_dog_white"));
            wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30.0D);
            wolf.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(8.0D);
            wolf.setHealth(30.0F);
            wolf.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DOG_LIFE, 1, false, false));
            wolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, DOG_LIFE, 0, false, false));
            if (target != null) {
                wolf.setTarget(target);
            }
            wolf.addTag(SHIKIGAMI_TAG);
            level.addFreshEntity(wolf);
            shadowBurst(level, pos, 1.0D, 30);
            despawnLater(wolf, DOG_LIFE);
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.0F, 0.9F);
        return true;
    }

    // ------------------------------------------------------------------ Nue

    /** A winged spirit carries you through the air in a burst of lightning. */
    private static boolean nue(ServerPlayer p, ServerLevel level) {
        level.playSound(null, p.getX(), p.getY(), p.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.6F, 1.6F);
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false));

        // Vex used as a visual stand-in for Nue; it follows the player.
        final Mob nue = EntityType.VEX.create(level);
        if (nue != null) {
            nue.moveTo(p.getX(), p.getY() + 1.8D, p.getZ(), p.getYRot(), 0.0F);
            nue.setNoAi(true);
            nue.setInvulnerable(true);
            nue.setCustomName(Component.translatable("shikigami.megumihand.nue"));
            nue.addTag(SHIKIGAMI_TAG);
            level.addFreshEntity(nue);
            despawnLater(nue, 40);
        }

        Scheduler.repeat(1, 30, i -> {
            if (!p.isAlive() || p.isRemoved()) {
                return;
            }
            Vec3 look = p.getLookAngle();
            double lift = i == 0 ? 0.5D : 0.05D;
            p.setDeltaMovement(look.scale(1.25D).add(0.0D, lift, 0.0D));
            p.hurtMarked = true;
            p.resetFallDistance();
            if (nue != null && nue.isAlive()) {
                nue.moveTo(p.getX(), p.getY() + 1.9D, p.getZ(), p.getYRot(), 0.0F);
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0D, p.getZ(),
                    6, 0.4D, 0.4D, 0.4D, 0.1D);
            if (i % 5 == 0) {
                shockNearby(p, level, 3.5D, 4.0F);
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Toad

    /** Tongue grabs the target in your crosshair and yanks it toward you. */
    private static boolean toad(ServerPlayer p, ServerLevel level) {
        LivingEntity target = rayTarget(p, 22.0D);
        if (target == null) {
            return noTarget(p);
        }
        Vec3 from = p.getEyePosition().add(0.0D, -0.3D, 0.0D);
        Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        tongue(level, from, to);

        Vec3 frogPos = p.position().add(flatLook(p).scale(1.2D));
        spawnTemp(EntityType.FROG, level, frogPos, 40, true);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FROG_TONGUE, SoundSource.PLAYERS, 1.0F, 0.8F);

        target.hurt(level.damageSources().playerAttack(p), 4.0F);
        Vec3 dest = p.position().add(p.getLookAngle().scale(1.8D));
        Vec3 pull = dest.subtract(target.position()).scale(0.4D);
        if (pull.length() > 2.5D) {
            pull = pull.normalize().scale(2.5D);
        }
        target.setDeltaMovement(pull.x, Math.max(pull.y, 0.25D), pull.z);
        target.hurtMarked = true;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
        return true;
    }

    // ------------------------------------------------------------------ Max Elephant

    /** A huge shadow mass falls where you aim and crushes everything underneath. */
    private static boolean maxElephant(ServerPlayer p, ServerLevel level) {
        HitResult hit = p.pick(28.0D, 1.0F, false);
        final Vec3 center = hit.getType() == HitResult.Type.MISS
                ? p.position().add(flatLook(p).scale(6.0D))
                : hit.getLocation();

        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 0.6F);
        Scheduler.repeat(1, 12, i -> {
            double height = 12.0D - i;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + height, center.z,
                    14, 1.5D, 0.6D, 1.5D, 0.01D);
            level.sendParticles(ParticleTypes.SQUID_INK, center.x, center.y + height, center.z,
                    8, 1.2D, 0.5D, 1.2D, 0.02D);
        });
        Scheduler.schedule(13, () -> {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.4F, 0.6F);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.5D, center.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.SPLASH, center.x, center.y + 0.5D, center.z, 80, 2.5D, 0.5D, 2.5D, 0.2D);
            level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.3D, center.z, 40, 2.5D, 0.3D, 2.5D, 0.15D);
            AABB box = new AABB(center, center).inflate(5.0D, 3.0D, 5.0D);
            for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(p, e))) {
                t.hurt(level.damageSources().playerAttack(p), 14.0F);
                Vec3 away = t.position().subtract(center);
                Vec3 push = away.lengthSqr() < 1.0E-4D ? Vec3.ZERO : away.normalize().scale(0.9D);
                t.setDeltaMovement(push.x, 0.5D, push.z);
                t.hurtMarked = true;
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Rabbit Escape

    /** A swarm of rabbits bursts out of your shadow, hurting whatever is near while you slip away. */
    private static boolean rabbitEscape(ServerPlayer p, ServerLevel level) {
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2, false, true));

        for (int i = 0; i < 12; i++) {
            double angle = i * (Math.PI * 2.0D / 12.0D);
            Vec3 pos = p.position().add(Math.cos(angle) * 2.5D, 0.0D, Math.sin(angle) * 2.5D);
            Mob rabbit = spawnTemp(EntityType.RABBIT, level, pos, 90, false);
            if (rabbit != null) {
                rabbit.setDeltaMovement(Math.cos(angle) * 0.4D, 0.4D, Math.sin(angle) * 0.4D);
            }
        }
        shadowBurst(level, p.position(), 2.0D, 50);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.RABBIT_ATTACK, SoundSource.PLAYERS, 1.0F, 1.2F);

        Scheduler.repeat(8, 5, i -> {
            if (!p.isAlive()) {
                return;
            }
            AABB box = p.getBoundingBox().inflate(5.0D);
            for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(p, e))) {
                t.hurt(level.damageSources().playerAttack(p), 3.5F);
            }
            level.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 0.5D, p.getZ(), 25, 2.5D, 0.5D, 2.5D, 0.05D);
        });
        return true;
    }

    // ------------------------------------------------------------------ Well's Unknown Abyss (Toad + Nue)

    /** Winged toads seize the target, lift it high and slam it into the ground. */
    private static boolean wellsAbyss(ServerPlayer p, ServerLevel level) {
        LivingEntity target = rayTarget(p, 26.0D);
        if (target == null) {
            return noTarget(p);
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.FROG_TONGUE, SoundSource.PLAYERS, 1.2F, 0.7F);

        for (int i = 0; i < 5; i++) {
            double angle = i * (Math.PI * 2.0D / 5.0D);
            Vec3 pos = target.position().add(Math.cos(angle) * 1.6D, 1.2D + (i % 2) * 0.8D, Math.sin(angle) * 1.6D);
            spawnTemp(EntityType.FROG, level, pos, 70, true);
        }

        Scheduler.repeat(1, 22, i -> {
            if (!target.isAlive()) {
                return;
            }
            target.setDeltaMovement(0.0D, 0.45D, 0.0D);
            target.hurtMarked = true;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0D, target.getZ(),
                    5, 0.5D, 0.6D, 0.5D, 0.1D);
        });
        Scheduler.schedule(24, () -> {
            if (target.isAlive()) {
                target.setDeltaMovement(0.0D, -2.5D, 0.0D);
                target.hurtMarked = true;
            }
        });
        Scheduler.schedule(30, () -> {
            if (!target.isAlive()) {
                return;
            }
            target.hurt(level.damageSources().playerAttack(p), 14.0F);
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 0.9F);
            level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 0.3D, target.getZ(),
                    6, 1.0D, 0.2D, 1.0D, 0.0D);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 0.5D, target.getZ(),
                    40, 1.5D, 0.5D, 1.5D, 0.2D);
        });
        return true;
    }

    // ------------------------------------------------------------------ Lurking Shadow

    /** Melt into your shadow: invisible, fast and tougher for a few seconds. */
    private static boolean lurkingShadow(ServerPlayer p, ServerLevel level) {
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 140, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 2, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 1, false, true));
        shadowBurst(level, p.position(), 1.5D, 50);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.5F);
        Scheduler.repeat(4, 35, i -> {
            if (p.isAlive()) {
                level.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 0.1D, p.getZ(), 4, 0.4D, 0.05D, 0.4D, 0.01D);
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Mahoraga

    /**
     * Summons a very tough golem that adapts to damage (see ShikigamiEvents). Costs life force,
     * and it fights whatever you hit or whatever hits you.
     */
    private static boolean mahoraga(ServerPlayer p, ServerLevel level) {
        boolean free = p.isCreative();
        if (!free && p.getHealth() <= MAHORAGA_HEALTH_COST + 1.0F) {
            p.displayClientMessage(Component.translatable("message.megumihand.low_health")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        final IronGolem golem = EntityType.IRON_GOLEM.create(level);
        if (golem == null) {
            return false;
        }
        if (!free) {
            p.hurt(level.damageSources().magic(), MAHORAGA_HEALTH_COST);
        }

        Vec3 pos = p.position().add(flatLook(p).scale(2.5D));
        golem.moveTo(pos.x, pos.y, pos.z, p.getYRot(), 0.0F);
        golem.setPlayerCreated(true);
        golem.getAttribute(Attributes.MAX_HEALTH).setBaseValue(160.0D);
        golem.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(18.0D);
        golem.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.32D);
        golem.setHealth(160.0F);
        golem.setCustomName(Component.translatable("shikigami.megumihand.mahoraga"));
        golem.setCustomNameVisible(true);
        golem.addTag(SHIKIGAMI_TAG);
        golem.addTag(MAHORAGA_TAG);
        level.addFreshEntity(golem);

        shadowBurst(level, pos, 1.5D, 80);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8F, 1.4F);
        despawnLater(golem, MAHORAGA_LIFE);

        Scheduler.repeat(10, MAHORAGA_LIFE / 10, i -> {
            if (!golem.isAlive() || !p.isAlive()) {
                return;
            }
            LivingEntity foe = p.getLastHurtMob();
            if (foe == null || !foe.isAlive()) {
                foe = p.getLastHurtByMob();
            }
            if (foe != null && foe.isAlive() && isValidTarget(p, foe) && golem.distanceToSqr(foe) < 1600.0D) {
                golem.setTarget(foe);
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Chimera Shadow Garden

    /**
     * Domain expansion: the ground around you turns to shadow for 15 seconds. Enemies inside are
     * slowed, weakened and slowly crushed; you are stronger and your cooldowns shrink.
     */
    private static boolean chimeraShadowGarden(ServerPlayer p, ServerLevel level) {
        final Vec3 center = p.position();
        p.getPersistentData().putLong(DOMAIN_KEY, level.getGameTime() + DOMAIN_DURATION);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8F, 0.5F);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.0F, 0.6F);

        Scheduler.repeat(5, DOMAIN_DURATION / 5, i -> {
            if (!p.isAlive()) {
                return; // the domain collapses with its caster
            }
            RandomSource random = level.random;
            for (int k = 0; k < 40; k++) {
                double angle = random.nextDouble() * Math.PI * 2.0D;
                double dist = Math.sqrt(random.nextDouble()) * DOMAIN_RADIUS;
                level.sendParticles(ParticleTypes.SQUID_INK,
                        center.x + Math.cos(angle) * dist, center.y + 0.05D, center.z + Math.sin(angle) * dist,
                        1, 0.0D, 0.02D, 0.0D, 0.01D);
            }
            for (int k = 0; k < 24; k++) {
                double angle = k * (Math.PI * 2.0D / 24.0D);
                level.sendParticles(ParticleTypes.SOUL,
                        center.x + Math.cos(angle) * DOMAIN_RADIUS, center.y + 0.3D, center.z + Math.sin(angle) * DOMAIN_RADIUS,
                        1, 0.0D, 0.4D, 0.0D, 0.02D);
            }

            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 30, 1, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1, false, false));

            AABB box = new AABB(center, center).inflate(DOMAIN_RADIUS, 4.0D, DOMAIN_RADIUS);
            for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(p, e))) {
                if (t.position().distanceTo(center) > DOMAIN_RADIUS) {
                    continue;
                }
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 3, false, true));
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 1, false, true));
                t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
                if (i % 4 == 0) {
                    t.hurt(level.damageSources().playerAttack(p), 2.0F);
                }
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ helpers

    private static boolean noTarget(ServerPlayer p) {
        p.displayClientMessage(Component.translatable("message.megumihand.no_target")
                .withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    private static boolean isValidTarget(ServerPlayer owner, LivingEntity t) {
        if (t == owner || !t.isAlive() || t instanceof ArmorStand) {
            return false;
        }
        if (t.getTags().contains(SHIKIGAMI_TAG)) {
            return false;
        }
        if (t instanceof TamableAnimal tamable && tamable.isOwnedBy(owner)) {
            return false;
        }
        return !t.isAlliedTo(owner);
    }

    /** First valid living entity under the crosshair, not hidden behind blocks. */
    private static LivingEntity rayTarget(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(range));
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p.level(), p, eye, end, box,
                e -> e instanceof LivingEntity living && isValidTarget(p, living));
        if (hit == null) {
            return null;
        }
        HitResult blocks = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (blocks.getType() != HitResult.Type.MISS
                && eye.distanceToSqr(hit.getLocation()) > eye.distanceToSqr(blocks.getLocation())) {
            return null;
        }
        return (LivingEntity) hit.getEntity();
    }

    private static Vec3 flatLook(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        return flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
    }

    private static void shadowBurst(ServerLevel level, Vec3 pos, double spread, int count) {
        level.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y + 0.2D, pos.z, count, spread, 0.2D, spread, 0.05D);
        level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y + 0.3D, pos.z, Math.max(1, count / 2), spread, 0.3D, spread, 0.02D);
    }

    private static void tongue(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        int steps = Math.max(2, (int) (delta.length() * 3.0D));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.add(delta.scale(i / (double) steps));
            level.sendParticles(TONGUE_DUST, point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void shockNearby(ServerPlayer p, ServerLevel level, double radius, float damage) {
        AABB box = p.getBoundingBox().inflate(radius);
        for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(p, e))) {
            t.hurt(level.damageSources().playerAttack(p), damage);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, t.getX(), t.getY() + 1.0D, t.getZ(), 12, 0.3D, 0.5D, 0.3D, 0.2D);
        }
    }

    private static Mob spawnTemp(EntityType<? extends Mob> type, ServerLevel level, Vec3 pos, int lifeTicks, boolean noAi) {
        Mob mob = type.create(level);
        if (mob == null) {
            return null;
        }
        mob.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360.0F, 0.0F);
        if (noAi) {
            mob.setNoAi(true);
            mob.setInvulnerable(true);
        }
        mob.addTag(SHIKIGAMI_TAG);
        level.addFreshEntity(mob);
        despawnLater(mob, lifeTicks);
        return mob;
    }

    private static void despawnLater(Entity entity, int ticks) {
        Scheduler.schedule(ticks, () -> {
            if (entity.isAlive() && entity.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        entity.getX(), entity.getY() + entity.getBbHeight() * 0.5D, entity.getZ(),
                        12, 0.3D, 0.3D, 0.3D, 0.02D);
                entity.discard();
            }
        });
    }
}
