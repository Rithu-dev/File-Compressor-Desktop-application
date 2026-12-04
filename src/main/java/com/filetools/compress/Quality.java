package com.filetools.compress;

/** The three presets. Tweak the numbers to taste. */
public enum Quality {
    HIGH("High quality", new Settings(0.85f, 1.00)),
    MEDIUM("Medium quality", new Settings(0.60f, 0.75)),
    LOW("Low quality (smallest)", new Settings(0.30f, 0.50));

    public final String label;
    public final Settings settings;

    Quality(String label, Settings settings) {
        this.label = label;
        this.settings = settings;
    }
}
