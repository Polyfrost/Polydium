package org.polyfrost.polydium.mixin.client.perf.iris;

//? if iris && >= 1.21.11 {
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.client.VulkanPrompt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.gui.screen.ShaderPackScreen")
public abstract class MixinShaderPackScreenVulkan extends Screen {
    @Shadow(remap = false)
    private boolean guiHidden;

    @Shadow(remap = false)
    public abstract void applyChanges();

    protected MixinShaderPackScreenVulkan(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void polydium$offerVulkan(CallbackInfo ci) {
        if (this.guiHidden || !VulkanPrompt.canOfferShaders())
            return;
        this.addRenderableWidget(Button.builder(Component.translatable("polydium.shadersPrompt.button"), button -> {
                    // Opening another screen would drop the pack picked in this one
                    this.applyChanges();
                    VulkanPrompt.openShadersPrompt(this.minecraft, this);
                })
                // Left side, because Resourcify puts its buttons at the top right
                .bounds(4, 6, 80, 20).build());
    }
}
//?}
