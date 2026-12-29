package snaypertihcreator.mineralslimes.datagen.lang;

import net.minecraft.data.PackOutput;
import snaypertihcreator.mineralslimes.LangKeys;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.client.hub.VakPakHud;
import snaypertihcreator.mineralslimes.common.blocks.ModBlocks;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.fence.ModPartTypes;
import snaypertihcreator.mineralslimes.common.guide.SlimeContextTag;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.VakPakSlotWater;
import snaypertihcreator.mineralslimes.common.items.ModCreativeTabs;
import snaypertihcreator.mineralslimes.common.items.ModItems;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.VakPakSlotEmpty;
import snaypertihcreator.mineralslimes.common.vakpak.inventory.VakPakSlotEntity;
import snaypertihcreator.mineralslimes.common.slime.Diet;
import snaypertihcreator.mineralslimes.common.vakpak.upgrade.ModUpgradeTypes;
import snaypertihcreator.mineralslimes.compat.jei.VakPakUpgradeCategory;
import snaypertihcreator.mineralslimes.datagen.extra.CustomLangProvider;

public class ModRuLangProvider extends CustomLangProvider {
    public ModRuLangProvider(PackOutput output) {
        super(output, MineralSlimes.MODID, "ru_ru");
    }

    @Override
    protected void addTranslations() {
        add(ModItems.PINK_PLORT.get(), "Розовый плорт");
        add(ModItems.ROCKY_PLORT.get(), "Скалистый плорт");
        add(ModItems.TUBBY_PLORT.get(), "Мяуровый плорт");
        add(ModItems.QUANTUM_PLORT.get(), "Квантовый");

        add(ModItems.ODD_ONION.get(), "Чудной лук");
        add(ModItems.CUBERRY.get(), "Кубника");
        add(ModItems.MINT_MANGO.get(), "Мятное манго");
        add(ModItems.PRICKLE_PEAR.get(), "Грушовник");
        add(ModItems.OCA_OCA.get(), "Ока-ока");
        add(ModItems.PHASE_LEMON.get(), "Фазовый лимон");
        add(ModItems.POLARICHERRY.get(), "Полярная вишня");

        add(ModItems.VAK_PAK.get(), "Вак-Пак");

        add(Diet.NONE.getDisplayName(), "Нету");
        add(Diet.MEAT.getDisplayName(), "Мясо");
        add(Diet.VEGGIE.getDisplayName(), "Овощи");
        add(Diet.FRUIT.getDisplayName(), "Фрукты");
        add(Diet.NECTAR.getDisplayName(), "Нектар");
        add(Diet.WATER.getDisplayName(), "Вода");
        add(Diet.ASH.getDisplayName(), "Пепел");

        add(VakPakHud.DISPLAY_KEY, "Захват скролла хотбара");
        add(VakPakHud.DISPLAY_CATEGORY, "Mineral Slimes");
        add(VakPakSlotEmpty.DISPLAY_NAME, "Пусто");
        add(VakPakSlotEntity.UNKNOWN_ENTITY, "Безымяное существо");
        add(VakPakSlotWater.DISPLAY_NAME, "Вода (%s/%s)");
        add(LangKeys.ShiftInfo, "Нажмите Shift для подробной информации");

        for (var holder: ModUpgradeTypes.all()){
            addUpgrade(holder.displayName(), holder.levelName(0), switch (holder.id().getPath()){
                case "slot_stack"   -> "Стак слотов";
                case "slot_count"   -> "Количество слотов";
                case "liquid_slot"  -> "Слот для жидкости";
                case "world_harvest" -> "Сбор в мире";
                case "pulse_wave"   -> "Импульсная волна";
                case "loot_mul"     -> "Множитель добычи";
								case "strong_vacuuming" -> "Сильный всос";
								case "safe_vacuuming"   -> "Безопасный всос";
								case "every_vacuuming"	-> "Всос любого";

                default -> "Неизвестно";
            });
        }

        add(ModBlocks.INDUCTOR.get(), "Индуктор");
        add(ModPartTypes.EMITTER_PART, "Эмитер");

        add(ModSlimes.PINK.slimeType().displayName(), "Розовый слайм");
        add(ModSlimes.ROCKY.slimeType().displayName(), "Скалистый слайм");
        add(ModSlimes.TUBBY.slimeType().displayName(), "Мяуровый слайм");
        add(ModSlimes.QUANTUM.slimeType().displayName(), "Квантовый слайм");
        add(ModSlimes.PUDDLE.slimeType().displayName(), "Лужица слайм");

        add(ModCreativeTabs.PLORT_TAB.get().getDisplayName(), "Плорты");
        add(ModCreativeTabs.SLIMES_TAB.get().getDisplayName(), "Слаймы");
        add(SlimeContextTag.LIKE_FOODS_NONE, "Нет");

				add("advancement.mineralslimes.root.title", "Mineral Slimes");
				add("advancement.mineralslimes.root.description", "Твоё собственное ранчо!");
				add("advancement.mineralslimes.unsafe_spider.title", "Техника безопасности? Не слышал");
				add("advancement.mineralslimes.unsafe_spider.description", "Убейте паука Вак-Паком с 'Сильным Всосом'");
				add("advancement.mineralslimes.safe_upgrade.title", "Техника безопаности? Это моё второе имя!");
				add("advancement.mineralslimes.safe_upgrade.description", "Установите безопасное улучшение на Вак-Пак");

        add(VakPakUpgradeCategory.TITLE, "Улучшение ВакПака");

    }
}
