package com.filetools.compress;

public final class Sizes {
    private Sizes() { }

    public static String format(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format("%.1f KB", kb);
        return String.format("%.2f MB", kb / 1024.0);
    }

    /** e.g. "86% smaller" or "5% LARGER" */
    public static String delta(long original, long size) {
        if (original <= 0) return "";
        double saved = 100.0 * (original - size) / original;
        return saved >= 0 ? String.format("%.0f%% smaller", saved)
                          : String.format("%.0f%% LARGER", -saved);
    }
}
