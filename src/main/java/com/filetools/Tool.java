package com.filetools;

import javax.swing.JComponent;

/** Every feature (Compress, Image to PDF, ...) implements this and becomes a tab. */
public interface Tool {
    String name();
    JComponent createPanel();
}
