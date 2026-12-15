package snaypertihcreator.mineralslimes.common.entity.goal;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.Nullable;
import snaypertihcreator.mineralslimes.common.ModTags;
import snaypertihcreator.mineralslimes.common.entity.slime.SlimeFeeding;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.slime.Diet;

import java.util.*;

public class SlimeEatGoal extends Goal {
    private static final int GIVE_UP_TICKS = 120;
    private static final int STUCK_LIMIT_TICKS = 30;
    private static final int IGNORE_TARGET_TICKS = 200;

    private final AbstractSlimeEntity slime;
    private final double baseSpeed;
    private final double searchRadius;

    private Entity target;
    private Entity ignoredTarget;
    private int ignoreTimer;
    private int cooldown;
    private int repathTimer;
    private int unreachableTicks;
    private int chaseTicks;
    private int stuckTicks;

    public SlimeEatGoal(AbstractSlimeEntity slime) {
        this.slime = slime;
        this.baseSpeed = slime.slimeType().speed();
        this.searchRadius = slime.slimeType().searchRadius();
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private double eatReachSqr() {
        double reach = Math.max(1.2D, slime.getBbWidth() * 0.5D + 0.6D);
        return reach * reach;
    }

    private void tickIgnore() {
        if (this.ignoreTimer > 0 && --this.ignoreTimer == 0) {
            this.ignoredTarget = null;
        }
    }

    @Override
    public boolean canUse() {
        if (slime.feeding().isEating()) return false;
        if (!slime.vitals().isHungry()) return false;
        tickIgnore();

        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        this.cooldown = 15;

        this.target = findTarget();
        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (slime.feeding().isEating()) return true;
        if (slime.vitals().isFull()) return false;
        return this.target != null && this.target.isAlive();
    }

    @Override
    public void start() {
        this.chaseTicks = 0;
        this.repathTimer = 0;
        this.unreachableTicks = 0;
        this.stuckTicks = 0;
        if (this.target != null && this.target.isAlive()) {
            slime.feeding().reserve(this.target);
        }
    }

    @Override
    public void stop() {
        slime.feeding().releaseReserve();
        slime.setCrawling(false);
        this.target = null;
        this.repathTimer = 0;
        this.unreachableTicks = 0;
        this.stuckTicks = 0;
        slime.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (slime.feeding().isEating()) return;
        if (slime.vitals().isFull()) {
            giveUp();
            return;
        }
        tickIgnore();

        if (this.target == null || !this.target.isAlive()) {
            this.target = findTarget();
            if (this.target == null) {
                giveUp();
                return;
            }
            this.chaseTicks = 0;
            this.stuckTicks = 0;
            slime.feeding().reserve(this.target);
            return;
        }

        double distSq = slime.distanceToSqr(this.target);
        slime.getLookControl().setLookAt(this.target, 30.0F, 30.0F);

        if (distSq <= eatReachSqr()) {
            if (!slime.feeding().tryStart(this.target)) {
                this.target = null;
            }
            return;
        }

        double currentSpeed = this.baseSpeed * slime.vitals().getSpeedMultiplier();

        if (distSq <= SlimeFeeding.INCHING_DISTANCE_SQ) {
            slime.getNavigation().stop();
            slime.setCrawling(true);
            slime.getMoveControl().setWantedPosition(
                    this.target.getX(),
                    this.target.getY(),
                    this.target.getZ(),
                    currentSpeed * 0.7D
            );
        } else {
            slime.setCrawling(false);

            if (--this.repathTimer <= 0) {
                this.repathTimer = 10;
                if (!slime.getNavigation().moveTo(this.target, currentSpeed))
                    this.unreachableTicks += 10;
                else this.unreachableTicks = 0;
            }
        }

        if (++this.chaseTicks > GIVE_UP_TICKS || this.unreachableTicks > 60) {
            blacklistAndGiveUp();
            return;
        }

        if (slime.getNavigation().isDone() && distSq > SlimeFeeding.INCHING_DISTANCE_SQ) {
            if (++this.stuckTicks >= STUCK_LIMIT_TICKS)
                blacklistAndGiveUp();
        } else this.stuckTicks = 0;
    }

    private void blacklistAndGiveUp() {
        this.ignoredTarget = this.target;
        this.ignoreTimer = IGNORE_TARGET_TICKS;
        giveUp();
    }

    private void giveUp() {
        slime.setCrawling(false);
        this.target = null;
        this.chaseTicks = 0;
        this.unreachableTicks = 0;
        this.stuckTicks = 0;
        this.cooldown = 60;
        slime.getNavigation().stop();
    }

    private boolean isEatable(ItemEntity item, Set<Entity> taken) {
        return item != this.ignoredTarget && !taken.contains(item)
                && slime.feeding().canEatWorldItem(item.getItem());
    }

    private boolean isEatable(LivingEntity entity, Set<Entity> taken) {
        return entity != this.ignoredTarget && !taken.contains(entity) && entity.isAlive()
                && entity != slime && entity.getType().is(ModTags.Entities.CHICKENS);
    }

    private @Nullable Entity findTarget() {
        Set<Entity> taken = new HashSet<>();
        for (AbstractSlimeEntity other : slime.level().getEntitiesOfClass(AbstractSlimeEntity.class,
                slime.getBoundingBox().inflate(searchRadius), s -> s != slime)) {
            Entity food = other.feeding().getReservedFood();
            if (food != null) taken.add(food);
        }

        int flags = slime.slimeType().dietFlags();
        List<Entity> candidates = new ArrayList<>();

        for (ItemEntity item : slime.level().getEntitiesOfClass(ItemEntity.class,
                slime.getBoundingBox().inflate(searchRadius))) {
            if (isEatable(item, taken)) candidates.add(item);
        }

        if (Diet.hasFlag(flags, Diet.MEAT)) {
            for (LivingEntity prey : slime.level().getEntitiesOfClass(LivingEntity.class,
                    slime.getBoundingBox().inflate(searchRadius))) {
                if (isEatable(prey, taken)) candidates.add(prey);
            }
        }

        if (candidates.isEmpty()) return null;
        candidates.sort(Comparator.comparingDouble(slime::distanceToSqr));
        return candidates.getFirst();
    }
}