package snaypertihcreator.mineralslimes.common.mutabledata;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public final class MutableStackData<T> extends StackData<T> {
    private final UnaryOperator<T> copier;

    public MutableStackData(Supplier<DataComponentType<T>> type, UnaryOperator<T> copier, Supplier<T> fallback) {
        super(type, fallback);
        this.copier = copier;
    }

    public T workingCopy(ItemStack stack) {
        return copier.apply(getOrDefault(stack));
    }

    public boolean edit(ItemStack stack, Consumer<T> mutator) {
        T saved = get(stack);
        T work = workingCopy(stack);

        mutator.accept(work);

        if (work == null) return set(stack, null);
        if (saved == null && work.equals(getFallback())) return false;

        return set(stack, work);
    }
}