package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.client.perf.NameTagReuse;
import org.polyfrost.polydium.client.perf.NameTagMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public abstract class MixinEntityNameTagMemo implements NameTagMemo {
    @Unique
    private @Nullable Component polydium$nameTag;

    @Unique
    private @Nullable Component polydium$scoreText;

    @Override
    public @Nullable Component polydium$reuseNameTag(@Nullable Component nameTag) {
        Component last = this.polydium$nameTag;
        if (last != null && NameTagReuse.matches(last, nameTag)) {
            return last;
        }
        Component remembered = NameTagReuse.remembered(nameTag);
        this.polydium$nameTag = remembered;
        return remembered != null ? remembered : nameTag;
    }

    @Override
    public @Nullable Component polydium$reuseScoreText(@Nullable Component scoreText) {
        Component last = this.polydium$scoreText;
        if (last != null && NameTagReuse.matches(last, scoreText)) {
            return last;
        }
        Component remembered = NameTagReuse.remembered(scoreText);
        this.polydium$scoreText = remembered;
        return remembered != null ? remembered : scoreText;
    }
}
