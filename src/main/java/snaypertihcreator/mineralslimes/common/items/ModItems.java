package snaypertihcreator.mineralslimes.common.items;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.fence.FencePart;
import snaypertihcreator.mineralslimes.common.fence.ModPartTypes;
import snaypertihcreator.mineralslimes.common.fence.DeferredPartType;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MineralSlimes.MODID);

    public static final DeferredItem<Item> PINK_PLORT = createPlort("pink");
    public static final DeferredItem<Item> ROCKY_PLORT = createPlort("rocky");
    public static final DeferredItem<Item> TUBBY_PLORT = createPlort("tubby");
    public static final DeferredItem<Item> QUANTUM_PLORT = createPlort("quantum");
    public static final DeferredItem<Item> PUDDLE_PLORT = createPlort("puddle");

    public static final DeferredItem<Item> ODD_ONION = createFood("odd_onion", ModFoods.ODD_ONION_FOOD);
    public static final DeferredItem<Item> CUBERRY = createFood("cuberry", ModFoods.CUBERRY_FOOD);
    public static final DeferredItem<Item> MINT_MANGO = createFood("mint_mango", ModFoods.MINT_MANGO_FOOD);
    public static final DeferredItem<Item> PRICKLE_PEAR = createFood("prickle_pear", ModFoods.PRICKLE_PEAR_FOOD);
    public static final DeferredItem<Item> OCA_OCA = createFood("oca_oca", ModFoods.OCA_OCA_FOOD);
    public static final DeferredItem<Item> PHASE_LEMON = createFood("phase_lemon", ModFoods.PHASE_LEMON_FOOD);
    public static final DeferredItem<Item> POLARICHERRY = createFood("polaricherry", ModFoods.POLARICHERRY_FOOD);

    public static final DeferredItem<VakPakItem> VAK_PAK = ITEMS.register("vak_pak", VakPakItem::new);

    public static final DeferredItem<?> GUIDE_PART = createPartItem("guide", ModPartTypes.GUIDE_PART);
    public static final DeferredItem<?> EMITTER_PART = createPartItem("emitter", ModPartTypes.EMITTER_PART);

    public static final DeferredItem<Item> TOOL = ITEMS.registerSimpleItem("tool");

    private static @NotNull DeferredItem<Item> createPlort(String name){
        return ITEMS.register(name+"_plort", () -> new Item(new Item.Properties()));
    }

    private static @NotNull DeferredItem<Item> createFood(String name, FoodProperties p){
        return ITEMS.registerSimpleItem(name, new Item.Properties().food(p));
    }

    private static <T extends FencePart> @NotNull DeferredItem<Item> createPartItem(String name, DeferredPartType<T> holder) {
        return ITEMS.register(name + "_part", () -> new CorralPartItem<>(holder, new Item.Properties()));
    }


}
