package com.filetools.compress;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/** One implementation per file family. */
public interface FileCompressor {
    /** Short description shown in the UI, e.g. "PDF document". */
    String description();

    boolean supports(File file);

    /**
     * true  = can trade quality for size (presets + custom target size work).
     * false = lossless only (the result size is fixed).
     */
    boolean isLossy();

    /** Extension (no dot) of the output file. */
    String outputExtension(File input);

    /** Compress fully in memory, so the exact resulting size is known before saving. */
    byte[] compress(File input, Settings settings) throws IOException;

    static String extensionOf(File f) {
        String n = f.getName().toLowerCase(Locale.ROOT);
        int dot = n.lastIndexOf('.');
        return dot >= 0 ? n.substring(dot + 1) : "";
    }
}
