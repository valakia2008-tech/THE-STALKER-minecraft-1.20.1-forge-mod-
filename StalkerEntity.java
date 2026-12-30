package nl.horror.stalker;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

public class StalkerEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> CHASING =
            SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.BOOLEAN);
    private UUID target;
    private int age;

    public StalkerEntity(EntityType<? extends StalkerEntity> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CHASING, false);
    }

    public boolean isChasing() { return entityData.get(CHASING); }
    public void setTargetPlayer(UUID id, boolean chase) {
        target = id;
        entityData.set(CHASING, chase);
    }
    public UUID getTargetPlayer() { return target; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        age++;
        ServerPlayer p = target == null ? null : level().getServer().getPlayerList().getPlayer(target);
        if (p == null || !p.isAlive() || p.isSpectator() || p.level() != level()) {
            discard();
            return;
        }
        if (isChasing()) chase(p); else stare(p);
    }

    private void stare(ServerPlayer p) {
        getNavigation().stop();
        Vec3 d = p.getEyePosition().subtract(getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setXRot((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));

        // Kijkt de speler hem recht aan?
        Vec3 toMe = d.reverse().normalize();
        if (p.getViewVector(1F).dot(toMe) > 0.985 && p.hasLineOfSight(this)) {
            p.playNotifySound(SoundEvents.ENDERMAN_STARE, getSoundSource(), 1F, 0.5F);
            StalkerEvents.startCountdown(p);
            discard();
        } else if (age > 20 * 90) {
            discard();
        }
    }

    private void chase(ServerPlayer p) {
        getLookControl().setLookAt(p, 60F, 60F);
        if (age % 5 == 0) getNavigation().moveTo(p, 1.0);
        if (age % 20 == 0) playSound(SoundEvents.WARDEN_HEARTBEAT, 3F, 1.2F);

        // Te ver weg of vast: dichterbij teleporteren
        boolean stuck = age % 100 == 0 && getNavigation().isDone() && distanceTo(p) > 5;
        if (distanceTo(p) > 40 || stuck) StalkerEvents.moveNear(this, p, 10, 18);

        if (distanceTo(p) < 1.5F) {
            StalkerMod.NET.send(PacketDistributor.PLAYER.with(() -> p), new StalkerMod.ScarePacket());
            p.hurt(damageSources().mobAttack(this), 10F);
            discard();
        } else if (age > 20 * 60) {
            discard(); // na 1 minuut geeft hij op
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }
    @Override public boolean isPushable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); }
}
