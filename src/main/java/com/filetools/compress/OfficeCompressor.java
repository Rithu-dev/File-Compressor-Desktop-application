package com.filetools.compress;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * .docx / .pptx / .xlsx are ZIP files. We shrink the pictures inside (word/media, ppt/media, ...)
 * keeping each file's name and format, so the document still opens normally,
 * then re-zip everything at maximum compression.
 */
public class OfficeCompressor implements FileCompressor {
    private static final Set<String> EXT = Set.of("docx", "pptx", "xlsx");

    @Override public String description() { return "Office document (images inside are shrunk)"; }
    @Override public boolean supports(File f) { return EXT.contains(FileCompressor.extensionOf(f)); }
    @Override public boolean isLossy() { return true; }
    @Override public String outputExtension(File input) { return FileCompressor.extensionOf(input); }

    @Override
    public byte[] compress(File input, Settings s) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipInputStream zin = new ZipInputStream(new BufferedInputStream(new FileInputStream(input)));
             ZipOutputStream zout = new ZipOutputStream(bos)) {
            zout.setLevel(9);
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                String name = e.getName();
                ZipEntry ne = new ZipEntry(name);
                zout.putNextEntry(ne);
                if (!e.isDirectory()) {
                    byte[] data = zin.readAllBytes();
                    if (name.toLowerCase(Locale.ROOT).contains("/media/")) {
                        data = shrinkMedia(name.toLowerCase(Locale.ROOT), data, s);
                    }
                    zout.write(data);
                }
                zout.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    private byte[] shrinkMedia(String lowerName, byte[] data, Settings s) {
        try {
            boolean jpg = lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg");
            boolean png = lowerName.endsWith(".png");
            if (!jpg && !png) return data;
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(data));
            if (src == null) return data;
            byte[] out = jpg
                    ? ImageUtil.writeJpeg(ImageUtil.scale(src, s.scale(), false), s.jpegQuality())
                    : ImageUtil.writePng(ImageUtil.scale(src, s.scale(), true));
            return out.length < data.length ? out : data;
        } catch (Exception ex) {
            return data; // unreadable image (e.g. CMYK): keep as is
        }
    }
}
