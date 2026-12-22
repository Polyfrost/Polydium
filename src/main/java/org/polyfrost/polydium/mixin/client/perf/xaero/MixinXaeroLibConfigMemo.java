package org.polyfrost.polydium.mixin.client.perf.xaero;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.polyfrost.polydium.client.perf.XaeroConfigMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "xaero.lib.client.config.ClientConfigManager", remap = false)
public abstract class MixinXaeroLibConfigMemo {
    @Unique
    private final XaeroConfigMemo polydium$memo = new XaeroConfigMemo();

    @WrapMethod(method = "getEffective(Lxaero/lib/common/config/option/ConfigOption;)Ljava/lang/Object;", remap = false, require = 0, expect = 0)
    private Object polydium$inline$memoizeEffective(@Coerce Object option, Operation<Object> original) {
        Minecraft mc = Minecraft.getInstance();
        boolean renderThread = mc.isSameThread();
        Object value = renderThread ? this.polydium$memo.get(option, PerfClock.frame, PerfClock.tick, mc.level != null, mc.player != null) : null;
        if (value == null) {
            value = original.call(option);
            if (renderThread) {
                this.polydium$memo.put(option, value);
            }
        }
        return value;
    }
}
