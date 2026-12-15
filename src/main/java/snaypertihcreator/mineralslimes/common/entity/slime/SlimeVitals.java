package snaypertihcreator.mineralslimes.common.entity.slime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;

public class SlimeVitals {
    public enum SlimeState { NORMAL, HUNGRY, AGITATED }

    private static final String NBT_STATE = "STATE";
    private static final String NBT_SATURATION = "Saturation";
    private static final String NBT_AGITATION = "Agitation";

    private final AbstractSlimeEntity slime;
    private float agitation = 0.0F;

    public SlimeVitals(AbstractSlimeEntity slime) {
        this.slime = slime;
    }

    public SlimeState getState() {
        int ordinal = slime.getEntityData().get(AbstractSlimeEntity.DATA_STATE);
        SlimeState[] values = SlimeState.values();
        if (ordinal < 0 || ordinal >= values.length) return SlimeState.NORMAL;
        return values[ordinal];
    }

    public void setState(@NotNull SlimeState state) {
        slime.getEntityData().set(AbstractSlimeEntity.DATA_STATE, state.ordinal());
    }

    public int getSaturation() {
        return slime.getEntityData().get(AbstractSlimeEntity.DATA_SATURATION);
    }

    public int getMaxSaturation() {
        return slime.slimeType().maxSaturation();
    }

    public boolean isFull() {
        return getSaturation() >= getMaxSaturation();
    }

    public void setSaturation(int value) {
        slime.getEntityData().set(AbstractSlimeEntity.DATA_SATURATION,
                Mth.clamp(value, 0, slime.slimeType().maxSaturation()));
    }

    public void setSaturationToMax() {
        setSaturation(getMaxSaturation());
    }

    public boolean isHungry() {
        return getSaturation() < slime.slimeType().hungryThreshold();
    }

    public float getAgitation() {
        return this.agitation;
    }

    public void setAgitation(float value) {
        this.agitation = Mth.clamp(value, 0.0F, 1.0F);
    }

    public boolean isAgitated() {
        return this.agitation >= 0.5F;
    }

    public void feed(int amount) {
        setSaturation(getSaturation() + amount);
        this.setAgitation(this.agitation - 0.4F);
    }

    public double getSpeedMultiplier() {
        return 1.0D + (this.agitation * 0.5D);
    }

    public float getJumpDelayMultiplier() {
        if (isAgitated()) return 0.4F;
        if (isHungry()) return 0.7F;
        return 1.0F;
    }

    public void tick() {
        if (slime.level().isClientSide) return;

        int rate = Math.max(1, slime.slimeType().saturationTickRate());
        if (slime.tickCount % rate == 0 && getSaturation() > 0)
            setSaturation(getSaturation() - 1);


        if (isHungry()) this.setAgitation(this.agitation + 0.001F);
        else this.setAgitation(this.agitation - 0.002F);


        SlimeState targetState;
        if (isAgitated()) targetState = SlimeState.AGITATED;
        else if (isHungry()) targetState = SlimeState.HUNGRY;
        else targetState = SlimeState.NORMAL;
        if (getState() != targetState) setState(targetState);

    }

    public void save(@NotNull CompoundTag tag) {
        tag.putInt(NBT_STATE, getState().ordinal());
        tag.putInt(NBT_SATURATION, getSaturation());
        tag.putFloat(NBT_AGITATION, this.agitation);
    }

    public void load(@NotNull CompoundTag tag) {
        int ordinal = tag.getInt(NBT_STATE);
        SlimeState[] values = SlimeState.values();
        if (ordinal >= 0 && ordinal < values.length) setState(values[ordinal]);
        setSaturation(tag.getInt(NBT_SATURATION));
        if (tag.contains(NBT_AGITATION)) this.agitation = tag.getFloat(NBT_AGITATION);
    }
}