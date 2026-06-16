package com.wjys.esplink.entity;

import com.wjys.esplink.ESPLink;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EspCarEntity extends Entity {
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(EspCarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STEERING_ANGLE = SynchedEntityData.defineId(EspCarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> LIGHTS_ON = SynchedEntityData.defineId(EspCarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HORN_ACTIVE = SynchedEntityData.defineId(EspCarEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean forwardInput;
    private boolean backwardInput;
    private boolean leftInput;
    private boolean rightInput;
    private int hornTimer;
    private float targetSteering;

    public EspCarEntity(EntityType<? extends EspCarEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPEED, 0f);
        builder.define(STEERING_ANGLE, 0f);
        builder.define(LIGHTS_ON, false);
        builder.define(HORN_ACTIVE, false);
    }

    public void setInputs(boolean forward, boolean backward, boolean left, boolean right) {
        this.forwardInput = forward;
        this.backwardInput = backward;
        this.leftInput = left;
        this.rightInput = right;
    }

    public void honk() {
        hornTimer = 10;
        entityData.set(HORN_ACTIVE, true);
    }

    public void toggleLights() {
        entityData.set(LIGHTS_ON, !entityData.get(LIGHTS_ON));
    }

    public void setSpeed(float speed) {
        entityData.set(SPEED, speed);
    }

    public void setSteeringAngle(float angle) {
        entityData.set(STEERING_ANGLE, angle);
    }

    public float getCarSpeed() { return entityData.get(SPEED); }
    public float getSteeringAngle() { return entityData.get(STEERING_ANGLE); }
    public boolean isLightsOn() { return entityData.get(LIGHTS_ON); }
    public boolean isHornActive() { return entityData.get(HORN_ACTIVE); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (hornTimer > 0) {
            hornTimer--;
            if (hornTimer == 0) {
                entityData.set(HORN_ACTIVE, false);
            }
        }

        if (isVehicle() && getControllingPassenger() instanceof Player player) {
            float moveSpeed = player.zza * 0.3f;
            float steer = player.xxa * 20f;

            targetSteering = steer;
            float currentSteer = getSteeringAngle();
            setSteeringAngle(currentSteer + (targetSteering - currentSteer) * 0.3f);

            float yawRad = (float) Math.toRadians(getYRot() + getSteeringAngle());
            Vec3 move = new Vec3(-Math.sin(yawRad) * moveSpeed, 0, Math.cos(yawRad) * moveSpeed);
            setDeltaMovement(move);
            move(MoverType.SELF, getDeltaMovement());

            setSpeed(moveSpeed * 100);
            setYRot(getYRot() + steer * 0.05f);
        } else if (forwardInput || backwardInput || leftInput || rightInput) {
            float moveSpeed = 0;
            if (forwardInput) moveSpeed = 0.3f;
            if (backwardInput) moveSpeed = -0.15f;

            float steer = 0;
            if (leftInput) steer = -20f;
            if (rightInput) steer = 20f;

            targetSteering = steer;
            float currentSteer = getSteeringAngle();
            setSteeringAngle(currentSteer + (targetSteering - currentSteer) * 0.3f);

            float yawRad = (float) Math.toRadians(getYRot() + getSteeringAngle());
            Vec3 move = new Vec3(-Math.sin(yawRad) * moveSpeed, 0, Math.cos(yawRad) * moveSpeed);
            setDeltaMovement(move);
            move(MoverType.SELF, getDeltaMovement());

            setSpeed(moveSpeed * 100);
        } else {
            setSpeed(0);
            targetSteering = 0;
            float currentSteer = getSteeringAngle();
            setSteeringAngle(currentSteer + (0 - currentSteer) * 0.3f);
            setDeltaMovement(Vec3.ZERO);
        }

    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide && !player.isShiftKeyDown()) {
            player.startRiding(this);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0, dimensions.height() * 0.5f, -0.1);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity passenger = getFirstPassenger();
        if (passenger instanceof Player player) {
            return player;
        }
        return null;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setSpeed(tag.getFloat("CarSpeed"));
        setSteeringAngle(tag.getFloat("Steering"));
        if (tag.getBoolean("Lights")) entityData.set(LIGHTS_ON, true);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("CarSpeed", getCarSpeed());
        tag.putFloat("Steering", getSteeringAngle());
        tag.putBoolean("Lights", entityData.get(LIGHTS_ON));
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return isAlive();
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }
}
