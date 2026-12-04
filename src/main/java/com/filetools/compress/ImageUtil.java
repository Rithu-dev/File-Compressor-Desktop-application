package com.filetools.compress;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Shared image helpers used by the image, PDF, Office and Image-to-PDF code. */
public final class ImageUtil {
    private ImageUtil() { }

    /** Scale an image. alpha=false flattens onto white (needed for JPEG). */
    public static BufferedImage scale(BufferedImage src, double scale, boolean alpha) {
        int tw = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int th = Math.max(1, (int) Math.round(src.getHeight() * scale));
        BufferedImage cur = src;
        if (scale < 1.0) {
            // step down by halves first: much better quality than one big jump
            while (cur.getWidth() / 2 >= tw && cur.getHeight() / 2 >= th) {
                cur = draw(cur, cur.getWidth() / 2, cur.getHeight() / 2, alpha);
            }
        }
        return draw(cur, tw, th, alpha);
    }

    public static BufferedImage toRgb(BufferedImage src, double scale) {
        return scale(src, scale, false);
    }

    private static BufferedImage draw(BufferedImage src, int w, int h, boolean alpha) {
        BufferedImage out = new BufferedImage(w, h,
                alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            if (!alpha) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, w, h);
            }
            g.drawImage(src, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    public static byte[] writeJpeg(BufferedImage rgb, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             ImageOutputStream ios = ImageIO.createImageOutputStream(bos)) {
            ImageWriteParam p = writer.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(quality);
            p.setProgressiveMode(ImageWriteParam.MODE_DEFAULT);
            writer.setOutput(ios);
            writer.write(null, new IIOImage(rgb, null, null), p);
            ios.flush();
            return bos.toByteArray();
        } finally {
            writer.dispose();
        }
    }

    public static byte[] writePng(BufferedImage img) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", bos);
        return bos.toByteArray();
    }
}
