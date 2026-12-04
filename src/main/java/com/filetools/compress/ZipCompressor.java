package com.filetools.compress;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Fallback for ANY other file (txt, csv, doc, xls, json, ...): lossless ZIP. */
public class ZipCompressor implements FileCompressor {
    @Override public String description() { return "Any other file (lossless ZIP)"; }
    @Override public boolean supports(File f) { return true; }
    @Override public boolean isLossy() { return false; }
    @Override public String outputExtension(File input) { return "zip"; }

    @Override
    public byte[] compress(File input, Settings s) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(bos)) {
            z.setLevel(Deflater.BEST_COMPRESSION);
            z.putNextEntry(new ZipEntry(input.getName()));
            Files.copy(input.toPath(), z);
            z.closeEntry();
        }
        return bos.toByteArray();
    }
}
