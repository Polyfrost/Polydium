package org.polyfrost.polydium.mesh.gl;

//? if < 1.21.8 {
/*import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;

/^*
 * Stand-in for Sodium's FogParameters, which only exists from 1.21.8 on. Older games have a single
 * fog range with a shape, mapped here to the split environmental (spherical) and render-distance
 * (cylindrical) ranges the mesh shaders use.
 ^/
public record FogParameters(float red, float green, float blue, float alpha,
                            float environmentalStart, float environmentalEnd,
                            float renderStart, float renderEnd) {
    private static final float NONE = Float.MAX_VALUE;

    public static FogParameters current() {
        //? if >= 1.21.4 {
        net.minecraft.client.renderer.FogParameters fog = RenderSystem.getShaderFog();
        float start = fog.start(), end = fog.end();
        boolean cylinder = fog.shape() == FogShape.CYLINDER;
        float r = fog.red(), g = fog.green(), b = fog.blue(), a = fog.alpha();
        //?} else {
        /^float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        boolean cylinder = RenderSystem.getShaderFogShape() == FogShape.CYLINDER;
        float[] c = RenderSystem.getShaderFogColor();
        float r = c[0], g = c[1], b = c[2], a = c[3];
        ^///?}
        return cylinder
                ? new FogParameters(r, g, b, a, NONE, NONE, start, end)
                : new FogParameters(r, g, b, a, start, end, NONE, NONE);
    }
}
*///?}
