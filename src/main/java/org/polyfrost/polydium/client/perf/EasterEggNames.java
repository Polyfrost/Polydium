package org.polyfrost.polydium.client.perf;

//? if < 26.4 {
import java.util.Optional;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.Unit;

public final class EasterEggNames {
    private EasterEggNames() {
    }

    public static boolean strippedEquals(FormattedText text, String target) {
        Matcher matcher = new Matcher(target);
        return text.visit(matcher).isEmpty() && matcher.finish();
    }

    static boolean isFormattingCode(char c) {
        return c >= '0' && c <= '9'
                || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F'
                || c >= 'k' && c <= 'o' || c >= 'K' && c <= 'O'
                || c == 'r' || c == 'R';
    }

    private static final class Matcher implements FormattedText.ContentConsumer<Unit> {
        private final String target;
        private int matched;
        private boolean pendingSection;

        private Matcher(String target) {
            this.target = target;
        }

        @Override
        public Optional<Unit> accept(String contents) {
            for (int i = 0, n = contents.length(); i < n; i++) {
                if (!this.feed(contents.charAt(i))) {
                    return FormattedText.STOP_ITERATION;
                }
            }
            return Optional.empty();
        }

        private boolean feed(char c) {
            if (this.pendingSection) {
                this.pendingSection = false;
                if (isFormattingCode(c)) {
                    return true;
                }
                if (!this.emit('§')) {
                    return false;
                }
            }
            if (c == '§') {
                this.pendingSection = true;
                return true;
            }
            return this.emit(c);
        }

        private boolean emit(char c) {
            if (this.matched >= this.target.length() || this.target.charAt(this.matched) != c) {
                return false;
            }
            this.matched++;
            return true;
        }

        private boolean finish() {
            if (this.pendingSection && !this.emit('§')) {
                return false;
            }
            return this.matched == this.target.length();
        }
    }
}
//?}
