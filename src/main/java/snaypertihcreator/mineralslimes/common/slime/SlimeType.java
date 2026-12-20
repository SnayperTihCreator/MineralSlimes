package snaypertihcreator.mineralslimes.common.slime;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;

import java.util.*;
import java.util.function.Supplier;

public record SlimeType(
        ResourceLocation id,

        LocomotionType baseLocomotion,
        Set<LocomotionType> abilities,
        boolean fireImmune,

        int priority,
        Component displayName,
        int dietFlags,
        int tint,
        List<Supplier<Item>> likeFoods,
        List<Product> products,
        String modelKey,
        int maxSaturation,
        int hungryThreshold,
        int saturationTickRate,
        double eatSpeed,
        double searchRadius,
        int eatDurationTicks,
        int eatGrabTick,
        double health,
        double speed,
        double attackDamage,
        float width,
        float height,
        List<String> extraAnimations,
        Map<String, String> moods,
        UnionFaceType unionFaceType,
        boolean legacyRender
) {
    @SuppressWarnings("unused")
    public record Product(Supplier<? extends Item> item, int count) {
        public static final Product EMPTY = new Product(() -> Items.AIR, 0);

        public boolean isEmpty() {
            return item.get() == Items.AIR || count <= 0;
        }

        public ItemStack create(){ return new ItemStack(item.get(), count); }
        public ItemStack create(int count){ return new ItemStack(item.get(), count); }
    }

    public enum UnionFaceType{
        ONE,
        DEFAULT,
        CUSTOM
    }

    @Contract("_, _, _ -> new")
    public static @NotNull Builder builder(String name, int priority, int tint) {
        return new Builder(MineralSlimes.modLoc(name), priority, Component.translatable("entity." + MineralSlimes.MODID + "." + name + "_slime"), name + "_slime", tint);
    }

    public boolean isLiked(ItemStack stack) {
        return likeFoods.stream().anyMatch(s -> stack.is(s.get()));
    }

    public boolean canUse(LocomotionType type) {
        return this.baseLocomotion == type || this.abilities.contains(type);
    }

    public boolean isAllCustomMood(){
        return this.moods.containsKey("all");
    }

    public @NotNull Optional<String> getCustomMoods(){
        return Optional.ofNullable(this.moods.get("all"));
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean canFormLargo() {
        return this.priority >= 0;
    }

    @SuppressWarnings({"unused", "UnusedReturnValue"})
    public static final class Builder {
        private final ResourceLocation id;
        private final Component displayName;
        private final String modelKey;
        private final int tint;
        private final int priority;

        private int dietFlags;

        private List<Product> products = List.of();
        private List<Supplier<Item>> likeFoods = List.of();
        private List<String> extraAnimations = List.of();

        private UnionFaceType isUseUnion = UnionFaceType.DEFAULT;
        private boolean fireImmune = false;
        private LocomotionType baseLocomotion = LocomotionType.BOUNCE;
        private int maxSaturation = 100;
        private int hungryThreshold = 40;
        private int saturationTickRate = 40;
        private double eatSpeed = 1.0;
        private double searchRadius = 16.0;
        private int eatDurationTicks = 60;
        private int eatGrabTick = 50;
        private double health = 16.0;
        private double speed = 0.25;
        private double attackDamage = 10.0;
        private float width = 1.0F;
        private float height = 1.0F;
        private boolean legacyRender = true;

        private final Map<String, String> moods = new HashMap<>();
        private final Set<LocomotionType> abilities = EnumSet.noneOf(LocomotionType.class);

        private Builder(ResourceLocation id, int priority, Component displayName, String modelKey, int tint) {
            this.id = id;
            this.priority = priority;
            this.displayName = displayName;
            this.modelKey = modelKey;
            this.tint = tint;
        }

        public Builder legacyRender(boolean legacyRender) {
            this.legacyRender = legacyRender;
            return this;
        }

        public Builder customNormalMood(){
            customMood("happy");
            return this;
        }

        public Builder baseLocomotion(LocomotionType baseLocomotion) {
            this.baseLocomotion = baseLocomotion;
            return this;
        }

        public Builder addAbility(LocomotionType ability) {
            this.abilities.add(ability);
            return this;
        }

        public Builder addAbility(LocomotionType... abilities) {
            this.abilities.addAll(Arrays.asList(abilities));
            return this;
        }

        public Builder fireImmune(boolean fireImmune) {
            this.fireImmune = fireImmune;
            return this;
        }

        public Builder customMood(String @NotNull ... targets){
            for (var target: targets)
                moods.put(target, "%s_%s".formatted(target, id.getPath()));
            return this;
        }

        public Builder customMoodAll(){
            moods.put("all", "all");
            return this;
        }

        public Builder customMoodAll(String name){
            moods.put("all", name);
            return this;
        }

        public Builder usedUnion(boolean status){
            this.isUseUnion = status?UnionFaceType.DEFAULT:UnionFaceType.ONE;
            return this;
        }

        public Builder usedUnionCustom(){
            this.isUseUnion = UnionFaceType.CUSTOM;
            return this;
        }

        public Builder usedUnion(){
            return this.usedUnion(true);
        }

        public Builder triggerable(String... anims){
            this.extraAnimations = List.of(anims);
            return this;
        }

        public Builder diet(int flags){
            this.dietFlags = flags;
            return this;
        }
        public Builder diet(Diet... diets){
            this.dietFlags = Diet.of(diets);
            return this;
        }
        public Builder products(Product... items){
            this.products = List.of(items);
            return this;
        }

        @SafeVarargs
        public final Builder likeFood(Supplier<Item>... items) {
            this.likeFoods = List.of(items);
            return this;
        }

        public Builder vitals(int max, int hungry, int tickRate) {
            this.maxSaturation = max;
            this.hungryThreshold = hungry;
            this.saturationTickRate = tickRate;
            return this;
        }

        public Builder vitalsMax(int max) {
            this.maxSaturation = max;
            return this;
        }

        public Builder search(int radius){
            this.searchRadius = radius;
            return this;
        }

        public Builder combat(double health, double speed, double attackDamage) {
            this.health = health;
            this.speed = speed;
            this.attackDamage = attackDamage;
            return this;
        }

        public Builder size(float width, float height) {
            this.width = width;
            this.height = height;
            return this;
        }

        public Builder eatTiming(int duration, int grab) {
            this.eatDurationTicks = duration;
            this.eatGrabTick = grab;
            return this;
        }

        public Builder eatTiming(int duration, int grab, float speed) {
            eatTiming(duration, grab);
            this.eatSpeed = speed;
            return this;
        }

        @Contract(" -> new")
        public @NotNull SlimeType build() {
            return new SlimeType(
                    id, baseLocomotion, abilities, fireImmune, priority, displayName, dietFlags, tint,
                    likeFoods, products, modelKey,
                    maxSaturation, hungryThreshold, saturationTickRate,
                    eatSpeed, searchRadius, eatDurationTicks, eatGrabTick,
                    health, speed, attackDamage, width, height,
                    extraAnimations, Collections.unmodifiableMap(moods), isUseUnion, legacyRender);
        }
    }

    public static @NotNull SlimeType createLargo(@NotNull SlimeType typeA, @NotNull SlimeType typeB) {
        if (!typeA.canFormLargo() || !typeB.canFormLargo()) {
            throw new IllegalArgumentException("Cannot create Largo: one of the slimes has priority -1 (Pure species only)!");
        }

        SlimeType dominant = typeA.priority() <= typeB.priority() ? typeA : typeB;
        SlimeType secondary = (dominant == typeA) ? typeB : typeA;

        ResourceLocation largoId = MineralSlimes.modLoc("largo_" + dominant.id().getPath() + "_" + secondary.id().getPath());

        Set<LocomotionType> combinedAbilities = EnumSet.noneOf(LocomotionType.class);
        combinedAbilities.addAll(dominant.abilities());
        combinedAbilities.addAll(secondary.abilities());
        combinedAbilities.add(dominant.baseLocomotion());
        combinedAbilities.add(secondary.baseLocomotion());

        List<Product> combinedProducts = new ArrayList<>(dominant.products());
        combinedProducts.addAll(secondary.products());

        List<Supplier<Item>> combinedFoods = new ArrayList<>(dominant.likeFoods());
        combinedFoods.addAll(secondary.likeFoods());

        boolean combinedFireImmune = dominant.fireImmune() || secondary.fireImmune();
        boolean legacyRender = dominant.legacyRender() || secondary.legacyRender();
        int combinedDiet = dominant.dietFlags() | secondary.dietFlags();
        double maxHealth = Math.max(dominant.health(), secondary.health()) * 1.5;
        double speed = (dominant.speed() + secondary.speed()) * 0.5 * 0.9;
        double attackDamage = Math.max(dominant.attackDamage(), secondary.attackDamage()) * 1.25;

        float largoWidth = dominant.width() * 1.53F;
        float largoHeight = dominant.height() * 1.53F;

        LocomotionType baseLoco = (dominant.baseLocomotion() != LocomotionType.BOUNCE) ? dominant.baseLocomotion() : secondary.baseLocomotion();

        return new SlimeType(
                largoId,
                baseLoco,
                Collections.unmodifiableSet(combinedAbilities),
                combinedFireImmune,
                dominant.priority(),
                Component.translatable("entity." + MineralSlimes.MODID + ".largo", dominant.displayName(), secondary.displayName()),
                combinedDiet,
                dominant.tint(),
                Collections.unmodifiableList(combinedFoods),
                Collections.unmodifiableList(combinedProducts),
                dominant.modelKey(),
                Math.max(dominant.maxSaturation(), secondary.maxSaturation()),
                Math.max(dominant.hungryThreshold(), secondary.hungryThreshold()),
                Math.min(dominant.saturationTickRate(), secondary.saturationTickRate()),
                Math.max(dominant.eatSpeed(), secondary.eatSpeed()),
                Math.max(dominant.searchRadius(), secondary.searchRadius()),
                dominant.eatDurationTicks(),
                dominant.eatGrabTick(),
                maxHealth,
                speed,
                attackDamage,
                largoWidth,
                largoHeight,
                dominant.extraAnimations(),
                dominant.moods(),
                dominant.unionFaceType(),
                legacyRender
        );
    }
}
