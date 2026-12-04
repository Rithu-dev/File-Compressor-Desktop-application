package com.filetools.compress;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;

/** JPG/PNG/BMP/GIF -> optimized JPEG. */
public class ImageCompressor implements FileCompressor {
    private static final Set<String> EXT = Set.of("jpg", "jpeg", "png", "bmp", "gif");

    @Override public String description() { return "Image"; }
    @Override public boolean supports(File f) { return EXT.contains(FileCompressor.extensionOf(f)); }
    @Override public boolean isLossy() { return true; }
    @Override public String outputExtension(File input) { return "jpg"; }

    @Override
    public byte[] compress(File input, Settings s) throws IOException {
        BufferedImage src = ImageIO.read(input);
        if (src == null) throw new IOException("Could not read image: " + input.getName());
        return ImageUtil.writeJpeg(ImageUtil.scale(src, s.scale(), false), s.jpegQuality());
    }
}
