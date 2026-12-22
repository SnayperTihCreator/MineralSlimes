package snaypertihcreator.mineralslimes.common.slime;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public record SlimeGenetics(
        @NotNull ResourceLocation primary,
        @Nullable ResourceLocation secondary
        ) {

    public static final Codec<SlimeGenetics> CODEC = RecordCodecBuilder.create(inst ->  inst.group(
            ResourceLocation.CODEC.fieldOf("primary").forGetter(SlimeGenetics::primary),
            ResourceLocation.CODEC.optionalFieldOf("secondary").forGetter(g -> Optional.ofNullable(g.secondary()))
    ).apply(inst, (pri, sec) -> new SlimeGenetics(pri, sec.orElse(null))));

    public static final StreamCodec<ByteBuf, SlimeGenetics> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC,
            SlimeGenetics::primary,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC),
            g -> Optional.ofNullable(g.secondary()),
            (prim, sec) -> new SlimeGenetics(prim, sec.orElse(null))
    );

    public boolean isLargo() {
        return secondary != null && !primary.equals(secondary);
    }

    @Contract("_ -> new")
    public static @NotNull SlimeGenetics pure(@NotNull ResourceLocation id){
        return new SlimeGenetics(id, null);
    }

    @Contract("_, _ -> new")
    public static @NotNull SlimeGenetics largo(@NotNull ResourceLocation primary, @NotNull ResourceLocation secondary){
        return new SlimeGenetics(primary, secondary);
    }

    public static @NotNull SlimeGenetics of(@NotNull SlimeType typeA, @Nullable SlimeType typeB) {
        if (typeB == null || typeA.id().equals(typeB.id()))
            return SlimeGenetics.pure(typeA.id());

        if (!typeA.canFormLargo() || !typeB.canFormLargo())
            return SlimeGenetics.pure(typeA.id());

        if (typeA.priority() <= typeB.priority())
            return new SlimeGenetics(typeA.id(), typeB.id());
        else return new SlimeGenetics(typeB.id(), typeA.id());
    }
}
