package snaypertihcreator.mineralslimes.datagen.extra;

import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.common.data.LanguageProvider;
import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.fance.FencePart;
import snaypertihcreator.mineralslimes.common.holders.DeferredPartType;

public abstract class CustomLangProvider extends LanguageProvider {
    public CustomLangProvider(PackOutput output, String modId, String locale) {
        super(output, modId, locale);
    }

    protected void addUpgrade(Component display, Component levelName, String name) {
        add(display, name);
        add(levelName, "%s %%s/%%s".formatted(name));
    }

    public void add(@NotNull Component text, String value) {
        if (text.getContents() instanceof TranslatableContents tc)
            add(tc.getKey(), value);
        else add(text.getString(), value);
    }

    public <T extends FencePart> void add(DeferredPartType<T> holder, String value) {
        add(holder.get().getDisplayName(), value);
    }
}
