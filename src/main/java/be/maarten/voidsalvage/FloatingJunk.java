package be.maarten.voidsalvage;

import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Transient visual entity: it is neither a dropped item nor persistent world data. */
public class FloatingJunk extends Entity {
    private static final EntityDataAccessor<ItemStack> ITEM = SynchedEntityData.defineId(FloatingJunk.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> WARNING = SynchedEntityData.defineId(FloatingJunk.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> RETRIEVER = SynchedEntityData.defineId(FloatingJunk.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(FloatingJunk.class, EntityDataSerializers.INT);
    private final InterpolationHandler interpolation = new InterpolationHandler(this, 2);
    private UUID spawningPlayer;
    private double warningHeight = Double.POSITIVE_INFINITY;
    private int warningDuration;
    private int warningTicks;
    private final long createdAt;
    private long retrievalDeadline;

    public FloatingJunk(EntityType<? extends FloatingJunk> type, Level level) {
        super(type, level);
        createdAt = level.getGameTime();
        setNoGravity(true);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(ITEM, ItemStack.EMPTY); data.define(WARNING, false); data.define(RETRIEVER, 0); data.define(PHASE, 0); }
    @Override public InterpolationHandler getInterpolation() { return interpolation; }
    public ItemStack item() { return entityData.get(ITEM); }
    public void setItem(ItemStack item) { entityData.set(ITEM, item.copyWithCount(1)); }
    public UUID spawningPlayer() { return spawningPlayer; }
    public void setSpawningPlayer(UUID owner) { spawningPlayer = owner; }
    public void configureDespawn(double playerY, int height, int duration) { warningHeight = playerY + height; warningDuration = duration; }
    public boolean isWarning() { return entityData.get(WARNING); }
    public int retrieverId() { return entityData.get(RETRIEVER); }
    public int retrievalPhase() { return entityData.get(PHASE); }
    public void setRetrieval(int playerId, int phase) { entityData.set(RETRIEVER, playerId); entityData.set(PHASE, phase); }
    public void beginRetrieval(int playerId, int duration) {
        // Allow for player/entity tick ordering without allowing an abandoned lock to persist.
        retrievalDeadline = level().getGameTime() + duration + 2L;
        setRetrieval(playerId, 1);
    }
    public void releaseRetrieval(int playerId) {
        if (retrieverId() != playerId) return;
        setRetrieval(0, 0);
        if (lifetimeExpired()) discard();
    }
    public int warningTicksRemaining() { return isWarning() ? Math.max(0, warningDuration - warningTicks) : 0; }
    public boolean lifetimeExpired() { return level().getGameTime() - createdAt >= VoidSalvageConfig.MAX_LIFETIME.get(); }
    public int lifetimeTicksRemaining() { return (int) Math.max(0, VoidSalvageConfig.MAX_LIFETIME.get() - (level().getGameTime() - createdAt)); }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide()) {
            interpolation.interpolate();
        } else {
            if (!isWarning() && getY() >= warningHeight) entityData.set(WARNING, true);
            if (retrieverId() != 0) {
                if (level().getGameTime() > retrievalDeadline) releaseRetrieval(retrieverId());
                return;
            }
            if (lifetimeExpired()) {
                discard();
                return;
            }
            if (isWarning() && ++warningTicks > warningDuration) { discard(); return; }
            double nextY = getY() + VoidSalvageConfig.UPWARD_SPEED.get() / 20.0;
            if (nextY >= level().getMaxY() || !level().noCollision(this, getBoundingBox().move(0, nextY - getY(), 0))) {
                discard();
                return;
            }
            setPos(getX(), nextY, getZ());
        }
    }
}
