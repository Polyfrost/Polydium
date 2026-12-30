package org.polyfrost.polydium.mixin.client.compat.fixkeyboard;

//? if < 26.1 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.KeyboardHandler;
//? if >= 1.21.11 {
/^import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
^///?} else {
/^import net.minecraft.Util;
import net.minecraft.client.gui.screens.Screen;
^///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardHandler.class, priority = 1500)
public abstract class MixinFixKeyboardOnLinux {
    @TargetHandler(mixin = "com.ishland.fixkeyboardonlinux.mixin.MixinKeyboard", name = "beforeOnChar")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$keepComposedChars(CallbackInfo original, CallbackInfo ci) {
        //? if >= 1.21.11 {
        /^Minecraft mc = Minecraft.getInstance();
        boolean ctrlAlt = mc.hasControlDown() && mc.hasAltDown();
        ^///?} else
        /^boolean ctrlAlt = Screen.hasControlDown() && Screen.hasAltDown();^/
        Util.OS os = Util.getPlatform();
        if (os == Util.OS.OSX || (os == Util.OS.WINDOWS && ctrlAlt)) ci.cancel();
    }
}
*///?}
