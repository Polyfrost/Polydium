package org.polyfrost.polydium.iris.shaderpack.include;

import java.nio.file.NoSuchFileException;

public class FileIncludeException extends NoSuchFileException {
	public FileIncludeException(String message) {
		super(message);
	}
}
