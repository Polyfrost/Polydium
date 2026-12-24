package org.polyfrost.polydium.compat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class IndigoConfigBackup {
    private IndigoConfigBackup() {
    }

    /**
     * Copies the malformed config aside and clears what was partly loaded. Indigo catches the returned
     * IOException, keeps its defaults and then overwrites the file, so this rethrows the original error
     * when no copy could be made.
     */
    public static IOException recover(Properties properties, Path file, IllegalArgumentException error) {
        Path copy;

        try {
            copy = copyAside(file);
        } catch (IOException failure) {
            error.addSuppressed(failure);
            throw error;
        }

        properties.clear();
        return new IOException("Malformed Indigo config, using defaults. The broken file was copied to " + copy, error);
    }

    public static Path copyAside(Path file) throws IOException {
        Path copy = Files.createTempFile(file.toAbsolutePath().getParent(), file.getFileName() + ".", ".malformed");

        try {
            return Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Files.deleteIfExists(copy);
            throw e;
        }
    }
}
