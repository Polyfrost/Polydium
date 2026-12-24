package org.polyfrost.polydium.compat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class IndigoConfigBackup {
    private IndigoConfigBackup() {
    }

    public static Path copyAside(Path file) throws IOException {
        Path copy = file.resolveSibling(file.getFileName() + ".malformed");

        for (int i = 1; Files.exists(copy); i++) {
            if (Files.mismatch(file, copy) == -1L)
                return copy;

            copy = file.resolveSibling(file.getFileName() + ".malformed." + i);
        }

        return Files.copy(file, copy);
    }
}
