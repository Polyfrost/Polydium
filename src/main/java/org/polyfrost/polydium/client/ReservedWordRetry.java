package org.polyfrost.polydium.client;

//? if >= 1.21.11 {
import org.lwjgl.util.shaderc.Shaderc;

import java.util.HashSet;
import java.util.Set;
import java.util.function.LongUnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReservedWordRetry {
    private static final Pattern RESERVED = Pattern.compile("'(\\w+)' : Reserved word");

    private ReservedWordRetry() {
    }

    public static long compile(final long options, final LongUnaryOperator compiler) {
        long first = compiler.applyAsLong(options);
        if (succeeded(first) || !reserved(first).find()) return first;

        long retryOptions = Shaderc.shaderc_compile_options_clone(options);
        try {
            Set<String> renamed = new HashSet<>();
            long result = first;
            while (true) {
                boolean retry = false;
                for (Matcher m = reserved(result); m.find(); ) {
                    if (renamed.add(m.group(1))) {
                        Shaderc.shaderc_compile_options_add_macro_definition(retryOptions, m.group(1), "polydium_" + m.group(1));
                        retry = true;
                    }
                }
                if (result != first) Shaderc.shaderc_result_release(result);
                if (!retry) return first;

                result = compiler.applyAsLong(retryOptions);
                if (succeeded(result)) {
                    Shaderc.shaderc_result_release(first);
                    return result;
                }
            }
        } finally {
            Shaderc.shaderc_compile_options_release(retryOptions);
        }
    }

    private static boolean succeeded(final long result) {
        return Shaderc.shaderc_result_get_compilation_status(result) == Shaderc.shaderc_compilation_status_success;
    }

    private static Matcher reserved(final long result) {
        return RESERVED.matcher(String.valueOf(Shaderc.shaderc_result_get_error_message(result)));
    }
}
//?}
