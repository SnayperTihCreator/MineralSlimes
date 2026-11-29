package snaypertihcreator.mineralslimes.common.mutabledata;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public class StackData<T> {
    private final Supplier<DataComponentType<T>> type;
    private final Supplier<T> fallback;

    public StackData(Supplier<DataComponentType<T>> type, Supplier<T> fallback) {
        this.type = type;
        this.fallback = fallback;
    }

    public T get(@NotNull ItemStack stack) {
        return stack.get(type);
    }

    public T getOrDefault(@NotNull ItemStack stack) {
        T value = get(stack);
        return value != null ? value : fallback.get();
    }

    protected T getFallback() {
        return fallback.get();
    }

    public boolean set(@NotNull ItemStack stack, T value) {
        T saved = get(stack);
        if (Objects.equals(saved, value)) return false;

        if (value == null) stack.remove(type);
        else stack.set(type, value);

        return true;
    }

    public void remove(@NotNull ItemStack stack) {
        stack.remove(type);
    }

    public boolean update(ItemStack stack, UnaryOperator<T> func) {
        T saved = stack.get(type);
        T next = func.apply(saved != null ? saved : fallback.get());
        if (next == null) return set(stack, null);
        if (saved == null && next.equals(fallback.get())) return false;
        return set(stack, next);
    }
}