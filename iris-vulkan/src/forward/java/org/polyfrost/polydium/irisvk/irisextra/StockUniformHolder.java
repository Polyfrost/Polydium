package org.polyfrost.polydium.irisvk.irisextra;

import net.irisshaders.iris.gl.uniform.FloatSupplier;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.gl.uniform.UniformType;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import org.joml.Matrix3fc;
import org.joml.Matrix4fc;
import org.joml.Vector2f;
import org.joml.Vector2i;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3i;
import org.joml.Vector4f;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class StockUniformHolder implements UniformHolder {
    private final org.polyfrost.polydium.iris.gl.uniform.UniformHolder holder;

    public StockUniformHolder(org.polyfrost.polydium.iris.gl.uniform.UniformHolder holder) {
        this.holder = holder;
    }

    private static org.polyfrost.polydium.iris.gl.uniform.UniformUpdateFrequency frequency(UniformUpdateFrequency frequency) {
        return org.polyfrost.polydium.iris.gl.uniform.UniformUpdateFrequency.valueOf(frequency.name());
    }

    @Override
    public UniformHolder uniform1f(UniformUpdateFrequency frequency, String name, FloatSupplier value) {
        this.holder.uniform1f(frequency(frequency), name,
                (org.polyfrost.polydium.iris.gl.uniform.FloatSupplier) value::getAsFloat);
        return this;
    }

    @Override
    public UniformHolder uniform1f(UniformUpdateFrequency frequency, String name, IntSupplier value) {
        this.holder.uniform1f(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform1f(UniformUpdateFrequency frequency, String name, DoubleSupplier value) {
        this.holder.uniform1f(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform1i(UniformUpdateFrequency frequency, String name, IntSupplier value) {
        this.holder.uniform1i(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform1b(UniformUpdateFrequency frequency, String name, BooleanSupplier value) {
        this.holder.uniform1b(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform2f(UniformUpdateFrequency frequency, String name, Supplier<Vector2f> value) {
        this.holder.uniform2f(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform2i(UniformUpdateFrequency frequency, String name, Supplier<Vector2i> value) {
        this.holder.uniform2i(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform3f(UniformUpdateFrequency frequency, String name, Supplier<Vector3f> value) {
        this.holder.uniform3f(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform3i(UniformUpdateFrequency frequency, String name, Supplier<Vector3i> value) {
        this.holder.uniform3i(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniformTruncated3f(UniformUpdateFrequency frequency, String name, Supplier<Vector4f> value) {
        this.holder.uniformTruncated3f(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform3d(UniformUpdateFrequency frequency, String name, Supplier<Vector3d> value) {
        this.holder.uniform3d(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform4f(UniformUpdateFrequency frequency, String name, Supplier<Vector4f> value) {
        this.holder.uniform4f(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniform4fArray(UniformUpdateFrequency frequency, String name, Supplier<float[]> value) {
        this.holder.uniform4fArray(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniformMatrix(UniformUpdateFrequency frequency, String name, Supplier<Matrix4fc> value) {
        this.holder.uniformMatrix(frequency(frequency), name, value);
        return this;
    }

    public UniformHolder uniformMatrix3(UniformUpdateFrequency frequency, String name, Supplier<Matrix3fc> value) {
        this.holder.uniformMatrix3(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder uniformMatrixFromArray(UniformUpdateFrequency frequency, String name, Supplier<float[]> value) {
        this.holder.uniformMatrixFromArray(frequency(frequency), name, value);
        return this;
    }

    @Override
    public UniformHolder externallyManagedUniform(String name, UniformType type) {
        this.holder.externallyManagedUniform(name, org.polyfrost.polydium.iris.gl.uniform.UniformType.valueOf(type.name()));
        return this;
    }
}
