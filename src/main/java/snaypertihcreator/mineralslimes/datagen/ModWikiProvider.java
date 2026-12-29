package snaypertihcreator.mineralslimes.datagen;

import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import snaypertihcreator.mineralslimes.MineralSlimes;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.items.ModItems;
import snaypertihcreator.mineralslimes.datagen.extra.wiki.GuideMeDataProvider;
import snaypertihcreator.mineralslimes.datagen.extra.wiki.GuideMeMarkdownBuilder;
import snaypertihcreator.mineralslimes.datagen.extra.wiki.SlimeGuideBuilder;

import static snaypertihcreator.mineralslimes.datagen.extra.wiki.MDBuilder.bold;

public class ModWikiProvider extends GuideMeDataProvider {

    public ModWikiProvider(PackOutput output) {
        super(output, MineralSlimes.MODID, MineralSlimes.WIKI_FOLDER);
    }

    @Override
    protected void generateGuidePages(GuidePageConsumer consumer) {
        generateRootIndex(consumer);
        generateSlimesSection(consumer);
        generateEquipmentSection(consumer);
        generateCorralsSection(consumer);
    }

    private void generateRootIndex(GuidePageConsumer consumer) {
        var enIndex = GuideMeMarkdownBuilder.create()
                .navTitle("Mineral Slimes Manual")
                .navIcon(ModItems.VAK_PAK.get())
                .h1("Welcome to the Far, Far Range!")
                .p("Explore vibrant slimes, build secure energy corrals, and master your VakPak.")
                .hr()
                .h2("Guidebook Sections")
                .subPages(false, true);

        consumer.accept("index", enIndex);

        var ruIndex = GuideMeMarkdownBuilder.create()
                .navTitle("Справочник Mineral Slimes")
                .navIcon(ModItems.VAK_PAK.get())
                .h1("Добро пожаловать в Беспредельные Пески!")
                .p("Исследуйте удивительных слаймов, стройте надёжные энергозагоны и улучшайте свой Вак-Пак.")
                .hr()
                .h2("Разделы энциклопедии")
                .subPages(false, true);

        consumer.accept("ru_ru", "index", ruIndex);
    }

    private void generateSlimesSection(GuidePageConsumer consumer) {
        var slimesIndex = GuideMeMarkdownBuilder.create()
                .navTitle("Slimepedia")
                .navIcon(ModSlimes.PINK.iconEntity())
                .navParent("index.md")
                .h1("Slimepedia")
                .p("Everything you need to know about the species inhabiting the world.")
                .subPages(true, true);

        consumer.accept("slimes/index", slimesIndex);

        var ruSlimesIndex = GuideMeMarkdownBuilder.create()
                .navTitle("Слаймопедия")
                .navIcon(ModSlimes.PINK.iconEntity())
                .navParent("index.md")
                .h1("Слаймопедия")
                .p("Всё, что вам нужно знать о видах слаймов, населяющих этот мир.")
                .subPages(true, true);

        consumer.accept("ru_ru", "slimes/index", ruSlimesIndex);

        for (ModSlimes.Entry<?> entry : ModSlimes.all()) {
            String slimePath = "slimes/" + entry.slimeType().id().getPath();

            var slimePage = SlimeGuideBuilder.create()
                    .setupSlimeNavigation(entry, "slimes/index.md")
                    .slimeTitle(entry)
                    .slimeShowcase(entry, 1.5)
                    .h2("About")
                    .p("A unique slime species. Observe its behavior and maintain its diet carefully.")
                    .h2("Slime Characteristics")
                    .slimeInfoCard(entry)
                    .slimePlortRecipes(entry);

            consumer.accept(slimePath, slimePage);

            var ruSlimePage = SlimeGuideBuilder.create()
                    .setupSlimeNavigation(entry, "slimes/index.md")
                    .slimeTitle(entry)
                    .slimeShowcase(entry, 1.5)
                    .h2("Описание")
                    .p("Уникальный вид слайма. Следите за его сытостью и обеспечьте подходящие условия содержания.")
                    .h2("Характеристики")
                    .slimeInfoCard(entry)
                    .slimePlortRecipes(entry);

            consumer.accept("ru_ru", slimePath, ruSlimePage);
        }
    }

    private void generateEquipmentSection(GuidePageConsumer consumer) {
        var vakPakPage = GuideMeMarkdownBuilder.create()
                .navTitle("VakPak")
                .navIcon(ModItems.VAK_PAK.get())
                .navParent("index.md")
                .targetItems(ModItems.VAK_PAK.get())
                .h1("VakPak Backpack")
                .p("The VakPak is your primary tool for exploring and ranching.")
                .h2("Controls")
                .bullet(bold("Right Click:") + " Vacuum slimes and items.")
                .bullet(bold("Left Click:") + " Shoot items from active slot.")
                .bullet(bold("Scroll:") + " Change active slot.")
                .endList()
                .h2("Crafting")
                .recipeFor(ModItems.VAK_PAK.get());

        consumer.accept("equipment/vakpak", vakPakPage);

        var ruVakPakPage = GuideMeMarkdownBuilder.create()
                .navTitle("Вак-Пак")
                .navIcon(ModItems.VAK_PAK.get())
                .navParent("index.md")
                .targetItems(ModItems.VAK_PAK.get())
                .h1("Вак-Пак (Рюкзак-пылесос)")
                .p("Вак-Пак — ваш главный инструмент для исследований и работы на ранчо.")
                .h2("Управление")
                .bullet(bold("ПКМ (Зажатие):") + " Всасывание слаймов, ресурсов и предметов в доступные слоты.")
                .bullet(bold("ЛКМ:") + " Выстрел предметом или слаймом из активного слота.")
                .bullet(bold("Колесо мыши:") + " Переключение активного слота.")
                .endList()
                .h2("Создание")
                .recipeFor(ModItems.VAK_PAK.get());

        consumer.accept("ru_ru", "equipment/vakpak", ruVakPakPage);
    }

    private void generateCorralsSection(GuidePageConsumer consumer) {
        var corralPage = GuideMeMarkdownBuilder.create()
                .navTitle("Energy Corrals")
                .navIcon(Items.IRON_BARS)
                .navParent("index.md")
                .h1("Energy Corrals")
                .p("Inductor pillars project an impenetrable force field barrier.")
                .gameScene(1.3, "#151515", true, scene -> {
                    scene.isometricCamera(45.0f, 30.0f);
                    scene.block(Blocks.SMOOTH_STONE_SLAB, 0, 0, 0);
                    scene.block(Blocks.SMOOTH_STONE_SLAB, 1, 0, 0);
                    scene.blockAnnotation(0, 0, 0, "#00FFAA", "Inductor Pillar");
                })
                .h2("Perimeter Rules")
                .bullet("Pillars connect at 15-degree steps (up to 24 angles).")
                .bullet("Maximum of 8 connections per block.")
                .bullet("Slimes contained within a complete closed loop receive despawn immunity.")
                .endList();

        consumer.accept("corrals/inductors", corralPage);

        var ruCorralPage = GuideMeMarkdownBuilder.create()
                .navTitle("Энергетические загоны")
                .navIcon(Items.IRON_BARS)
                .navParent("index.md")
                .h1("Энергетические загоны")
                .p("Столбы-индукторы создают непреодолимый силовой барьер, удерживающий активных слаймов.")
                .gameScene(1.3, "#151515", true, scene -> {
                    scene.isometricCamera(45.0f, 30.0f);
                    scene.block(Blocks.SMOOTH_STONE_SLAB, 0, 0, 0);
                    scene.block(Blocks.SMOOTH_STONE_SLAB, 1, 0, 0);
                    scene.blockAnnotation(0, 0, 0, "#00FFAA", "Столб индуктора");
                })
                .h2("Правила постройки")
                .bullet("Индукторы соединяются с шагом в 15 градусов (до 24 углов).")
                .bullet("Не более 8 соединений на один блок столба.")
                .bullet("Слаймы внутри замкнутого контура получают защиту от деспавна.")
                .endList();

        consumer.accept("ru_ru", "corrals/inductors", ruCorralPage);
    }
}