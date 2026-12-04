package com.filetools.compress;

import java.io.File;
import java.util.List;

/** Add new FileCompressor implementations to this list. First match wins. */
public final class CompressorRegistry {
    private static final List<FileCompressor> COMPRESSORS = List.of(
            new ImageCompressor(),
            new PdfCompressor(),
            new OfficeCompressor()
    );
    private static final FileCompressor FALLBACK = new ZipCompressor();

    private CompressorRegistry() { }

    public static FileCompressor forFile(File f) {
        for (FileCompressor c : COMPRESSORS) if (c.supports(f)) return c;
        return FALLBACK;
    }
}
