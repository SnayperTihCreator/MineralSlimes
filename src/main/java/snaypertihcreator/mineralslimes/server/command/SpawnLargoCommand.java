package snaypertihcreator.mineralslimes.server.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import snaypertihcreator.mineralslimes.common.entity.ModSlimes;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.slime.SlimeGenetics;
import snaypertihcreator.mineralslimes.common.slime.SlimeType;

public final class SpawnLargoCommand {

    private static final SimpleCommandExceptionType ERROR_SAME_SPECIES =
            new SimpleCommandExceptionType(Component.literal("Нельзя создать Ларго из одного и того же слайма!"));

    private static final DynamicCommandExceptionType ERROR_UNKNOWN_SLIME =
            new DynamicCommandExceptionType(id -> Component.literal("Слайм не найден: " + id));

    private static final DynamicCommandExceptionType ERROR_PURE_SLIME =
            new DynamicCommandExceptionType(id -> Component.literal("Слайм " + id + " является чистым видом и не скрещивается в Ларго!"));

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_LARGO_CANDIDATES = (ctx, builder) -> {
        var availableIds = ModSlimes.all().stream()
                .filter(entry -> entry.slimeType().canFormLargo())
                .map(entry -> entry.type().getId())
                .toList();
        return SharedSuggestionProvider.suggestResource(availableIds, builder);
    };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("largo")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("first", ResourceLocationArgument.id())
                                .suggests(SUGGEST_LARGO_CANDIDATES)
                                .then(Commands.argument("second", ResourceLocationArgument.id())
                                        .suggests(SUGGEST_LARGO_CANDIDATES)
                                        .executes(ctx -> spawnLargo(ctx, ctx.getSource().getPosition()))
                                        .then(Commands.argument("pos", Vec3Argument.vec3())
                                                .executes(ctx -> spawnLargo(ctx, Vec3Argument.getVec3(ctx, "pos")))
                                        )
                                )
                        )
        );
    }

    private static int spawnLargo(CommandContext<CommandSourceStack> ctx, Vec3 pos) throws CommandSyntaxException {
        ResourceLocation idA = ResourceLocationArgument.getId(ctx, "first");
        ResourceLocation idB = ResourceLocationArgument.getId(ctx, "second");

        if (idA.equals(idB)) {
            throw ERROR_SAME_SPECIES.create();
        }

        ModSlimes.Entry<?> entryA = ModSlimes.find(idA).orElseThrow(() -> ERROR_UNKNOWN_SLIME.create(idA));
        ModSlimes.Entry<?> entryB = ModSlimes.find(idB).orElseThrow(() -> ERROR_UNKNOWN_SLIME.create(idB));

        SlimeType typeA = entryA.slimeType();
        SlimeType typeB = entryB.slimeType();

        if (!typeA.canFormLargo()) throw ERROR_PURE_SLIME.create(idA);
        if (!typeB.canFormLargo()) throw ERROR_PURE_SLIME.create(idB);

        boolean aDominates = typeA.priority() <= typeB.priority();
        SlimeType dominant = aDominates ? typeA : typeB;
        SlimeType recessive = aDominates ? typeB : typeA;
        ModSlimes.Entry<?> dominantEntry = aDominates ? entryA : entryB;

        ServerLevel level = ctx.getSource().getLevel();

        Entity entity = dominantEntry.entityType().create(level);
        if (!(entity instanceof AbstractSlimeEntity slime)) {
            throw new IllegalStateException("Entity is not an AbstractSlimeEntity: " + dominantEntry.entityType());
        }

        slime.setGenetics(SlimeGenetics.largo(dominant.id(), recessive.id()));
        slime.moveTo(pos.x, pos.y, pos.z, ctx.getSource().getRotation().y, 0.0F);

        level.addFreshEntity(slime);

        ctx.getSource().sendSuccess(() -> Component.literal(
                "§aУспешно заспавнен Ларго: §e" + dominant.id().getPath() + " §7+ §e" + recessive.id().getPath()
        ), true);

        return 1;
    }
}