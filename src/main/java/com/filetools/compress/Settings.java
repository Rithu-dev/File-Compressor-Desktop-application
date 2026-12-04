package com.filetools.compress;

/** How hard to compress: JPEG quality (0..1) and resolution scale (0..1]. */
public record Settings(float jpegQuality, double scale) {

    /**
     * Maps a single "level" t in [0,1] to settings. 0 = smallest possible, 1 = best quality.
     * Used by the custom-target-size search. Size grows (roughly) as t grows.
     */
    public static Settings ofLevel(double t) {
        t = Math.max(0, Math.min(1, t));
        float quality = (float) (0.05 + 0.90 * t);
        double scale = Math.min(1.0, 0.20 + 1.60 * t);
        return new Settings(quality, scale);
    }

    public String describe() {
        return String.format("image quality %d%%, resolution %d%%",
                Math.round(jpegQuality * 100), Math.round(scale * 100));
    }
}
