//~ identifier
package org.polyfrost.polydium.compat;

//? if nuit {
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.util.Util;
//?} else
/*import net.minecraft.Util;*/
//? if >= 26.4 {
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;

import java.io.IOException;
import java.nio.file.Path;
//?} else
/*import net.minecraft.client.renderer.texture.SimpleTexture;*/

public final class NuitTextureLoad {
    private final Identifier id;
    //? if >= 26.4 {
    private final CompletableFuture<TextureContents> contents;
    //?} else if >= 1.21.11 {
    /*private final SimpleTexture texture;
    private final CompletableFuture<TextureContents> contents;
    *///?} else {
    /*private final CompletableFuture<SimpleTexture.TextureImage> contents;
    *///?}

    public NuitTextureLoad(Identifier id) {
        this.id = id;
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        //? if >= 26.4 {
        this.contents = CompletableFuture.supplyAsync(() -> {
            try {
                return TextureProvider2d.INSTANCE.prepareState(resources, id);
            } catch (Exception e) {
                LoggerFactory.getLogger("Polydium").error("Failed to load Nuit sky texture {}", id, e);
                return TextureProvider2d.INSTANCE.missingState();
            }
        }, Util.backgroundExecutor());
        //?} else if >= 1.21.11 {
        /*this.texture = new SimpleTexture(id);
        this.contents = CompletableFuture.supplyAsync(() -> {
            try {
                return this.texture.loadContents(resources);
            } catch (Exception e) {
                LoggerFactory.getLogger("Polydium").error("Failed to load Nuit sky texture {}", id, e);
                return TextureContents.createMissing();
            }
        }, Util.backgroundExecutor());
        *///?} else {
        /*this.contents = CompletableFuture.supplyAsync(() -> SimpleTexture.TextureImage.load(resources, id), Util.backgroundExecutor());
        *///?}
    }

    public boolean isDone() {
        return this.contents.isDone();
    }

    public void finish(TextureManager textureManager) {
        //? if >= 26.4 {
        textureManager.registerProvider(this.id, new Prepared(this.contents.join()));
        textureManager.getTexture(this.id);
        //?} else if >= 1.21.11 {
        /*this.texture.apply(this.contents.join());
        textureManager.register(this.id, this.texture);
        *///?} else {
        /*SimpleTexture.TextureImage image = this.contents.join();
        textureManager.register(this.id, new SimpleTexture(this.id) {
            private SimpleTexture.TextureImage prepared = image;

            @Override
            protected SimpleTexture.TextureImage getTextureImage(ResourceManager resourceManager) {
                SimpleTexture.TextureImage ready = this.prepared;
                this.prepared = null;
                return ready != null ? ready : super.getTextureImage(resourceManager);
            }
        });
        *///?}
    }

    public void discard() {
        //? if >= 1.21.11 {
        this.contents.thenAccept(TextureContents::close);
        //?} else {
        /*this.contents.thenAccept(SimpleTexture.TextureImage::close);
        *///?}
    }

    //? if >= 26.4 {
    private static final class Prepared implements TextureProvider<TextureContents, TextureResources> {
        private TextureContents prepared;

        private Prepared(TextureContents prepared) {
            this.prepared = prepared;
        }

        @Override
        public TextureContents prepareState(ResourceManager resourceManager, Identifier identifier) throws IOException {
            TextureContents contents = this.prepared;
            if (contents == null)
                return TextureProvider2d.INSTANCE.prepareState(resourceManager, identifier);
            this.prepared = null;
            return contents;
        }

        @Override
        public TextureContents missingState() {
            return TextureProvider2d.INSTANCE.missingState();
        }

        @Override
        public TextureResources createTexture(TextureContents state, Identifier identifier) {
            return TextureProvider2d.INSTANCE.createTexture(state, identifier);
        }

        @Override
        public void dumpContents(Identifier identifier, Path outputDirectory, TextureResources texture) {
            TextureProvider2d.INSTANCE.dumpContents(identifier, outputDirectory, texture);
        }

        @Override
        public void releaseTexture(TextureResources texture) {
            TextureProvider2d.INSTANCE.releaseTexture(texture);
        }
    }
    //?}
}
//?}
