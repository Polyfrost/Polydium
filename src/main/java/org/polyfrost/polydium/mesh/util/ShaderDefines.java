package org.polyfrost.polydium.mesh.util;

//? if < 1.21.4 {
/*/^* Stand-in for the vanilla ShaderDefines, which only exists from 1.21.2 on. ^/
public final class ShaderDefines {
    private final String directives;

    private ShaderDefines(String directives) {
        this.directives = directives;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String asSourceDirectives() {
        return directives;
    }

    public static final class Builder {
        private final StringBuilder directives = new StringBuilder();

        public Builder define(String key) {
            directives.append("#define ").append(key).append('\n');
            return this;
        }

        public Builder define(String key, String value) {
            directives.append("#define ").append(key).append(' ').append(value).append('\n');
            return this;
        }

        public Builder define(String key, int value) {
            return define(key, String.valueOf(value));
        }

        public Builder define(String key, float value) {
            return define(key, String.valueOf(value));
        }

        public ShaderDefines build() {
            return new ShaderDefines(directives.toString());
        }
    }
}
*///?}
