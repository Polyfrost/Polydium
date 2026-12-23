package org.polyfrost.polydium.compat;

//? if >= 26.1 {
import com.mojang.logging.LogUtils;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistrySynchronization;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.slf4j.Logger;

public record ServerRegistryContext(HolderLookup.Provider registries) implements HolderLookup.Provider {
    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public Stream<ResourceKey<? extends Registry<?>>> listRegistryKeys() {
        return registries.listRegistryKeys();
    }

    @Override
    public <T> Optional<? extends HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
        return registries.lookup(key);
    }

    @Override
    public <T> Holder.Reference<T> getOrThrow(ResourceKey<T> id) {
        return registries.get(id).orElseThrow(() -> new MissingElementException(id));
    }

    public static <T> DataComponentInitializers.Initializer<T> skipMissing(DataComponentInitializers.Initializer<T> initializer) {
        return (components, context, key) -> {
            try {
                initializer.run(components, context, key);
            } catch (MissingElementException e) {
                if (!canSkip(key, e.element)) throw e;
                LOGGER.warn("Left out a component of {} because this server doesn't have {}", key.identifier(), e.element);
            }
        };
    }

    private static boolean canSkip(ResourceKey<?> key, ResourceKey<?> element) {
        return isModded(key) && isModded(element) && RegistrySynchronization.isNetworkable(element.registryKey());
    }

    private static boolean isModded(ResourceKey<?> key) {
        return !Identifier.DEFAULT_NAMESPACE.equals(key.identifier().getNamespace());
    }

    private static final class MissingElementException extends IllegalStateException {
        private final transient ResourceKey<?> element;

        private MissingElementException(ResourceKey<?> element) {
            super("Missing element " + element);
            this.element = element;
        }
    }
}
//?}
