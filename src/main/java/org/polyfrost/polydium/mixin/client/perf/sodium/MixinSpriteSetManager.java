package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.caffeinemc.mods.sodium.api.texture.SpriteUtil;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import net.caffeinemc.mods.sodium.client.util.iterator.ByteIterator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.client.perf.SpriteSet;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collections;
import java.util.Iterator;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class MixinSpriteSetManager {
    @Shadow
    private SortedRenderLists renderLists;

    @Unique
    private final ReferenceOpenHashSet<TextureAtlasSprite> polydium$spriteSet = new ReferenceOpenHashSet<>();
    @Unique
    private TextureAtlasSprite @Nullable [] polydium$sprites;
    @Unique
    private @Nullable SortedRenderLists polydium$setLists;
    @Unique
    private int polydium$setGeneration;
    @Unique
    private @Nullable SortedRenderLists polydium$lastLists;
    @Unique
    private int polydium$lastGeneration;
    @Unique
    private boolean polydium$setUnsupported;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @ModifyExpressionValue(method = "tickVisibleRenders", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/lists/SortedRenderLists;iterator()Ljava/util/Iterator;"), require = 0)
    private Iterator<ChunkRenderList> polydium$markSpriteSet(Iterator<ChunkRenderList> lists) {
        if (this.polydium$setUnsupported || IrisShaders.shadowPass()) {
            return lists;
        }
        SortedRenderLists current = this.renderLists;
        int generation = SpriteSet.generation();
        TextureAtlasSprite[] sprites = this.polydium$sprites;
        if (sprites == null || current != this.polydium$setLists || generation != this.polydium$setGeneration) {
            if (current != this.polydium$lastLists || generation != this.polydium$lastGeneration) {
                this.polydium$lastLists = current;
                this.polydium$lastGeneration = generation;
                return lists;
            }
            ReferenceOpenHashSet<TextureAtlasSprite> set = this.polydium$spriteSet;
            set.clear();
            while (lists.hasNext()) {
                ChunkRenderList list = lists.next();
                if (list.getSectionsWithSpritesCount() == 0) {
                    continue;
                }
                if (!((Object) list.getRegion() instanceof SpriteSet.Access region)) {
                    this.polydium$setUnsupported = true;
                    LoggerFactory.getLogger("polydium/perf").debug("SpriteSet stands down: region sprite cache is missing");
                    return current.iterator();
                }
                ByteIterator sections = list.sectionsWithSpritesIterator();
                if (sections == null) {
                    continue;
                }
                while (sections.hasNext()) {
                    SpriteSet.add(set, region.polydium$sectionSprites(sections.nextByteAsInt()));
                }
            }
            this.polydium$sprites = sprites = set.toArray(new TextureAtlasSprite[0]);
            this.polydium$setLists = current;
            this.polydium$setGeneration = generation;
        }
        for (TextureAtlasSprite sprite : sprites) {
            SpriteUtil.INSTANCE.markSpriteActive(sprite);
        }
        return Collections.emptyIterator();
    }
}
