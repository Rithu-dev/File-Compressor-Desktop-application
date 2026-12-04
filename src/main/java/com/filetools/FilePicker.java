package com.filetools;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.Locale;

/**
 * Uses the operating system's NATIVE file dialog (on Windows: the normal Explorer dialog with
 * search box, type-ahead suggestions, Quick Access, recent files, etc.) instead of Swing's
 * old-style JFileChooser. Also remembers the last folder used.
 */
public final class FilePicker {
    private static final String OS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    private static final boolean WINDOWS = OS.contains("win");
    private static final boolean NATIVE_ASKS_OVERWRITE = WINDOWS || OS.contains("mac");
    private static File lastDir;

    private FilePicker() { }

    private static Frame frameOf(Component c) {
        Window w = (c == null) ? null : SwingUtilities.getWindowAncestor(c);
        return (w instanceof Frame f) ? f : null;
    }

    /**
     * @param windowsFilter e.g. "*.jpg;*.png" (only applied on Windows), or null for all files
     * @return chosen files, empty array if cancelled
     */
    public static File[] open(Component parent, String title, boolean multiple, String windowsFilter) {
        FileDialog d = new FileDialog(frameOf(parent), title, FileDialog.LOAD);
        d.setMultipleMode(multiple);
        if (lastDir != null) d.setDirectory(lastDir.getAbsolutePath());
        if (WINDOWS && windowsFilter != null) d.setFile(windowsFilter);
        d.setVisible(true);

        File[] files = d.getFiles();
        if (files == null || files.length == 0) return new File[0];
        lastDir = files[0].getParentFile();
        return files;
    }

    /**
     * @param ext extension (no dot) appended if the user typed a name without any extension
     * @return the chosen file, or null if cancelled / overwrite declined
     */
    public static File save(Component parent, File startDir, String suggestedName, String ext) {
        FileDialog d = new FileDialog(frameOf(parent), "Save as", FileDialog.SAVE);
        File start = (startDir != null) ? startDir : lastDir;
        if (start != null) d.setDirectory(start.getAbsolutePath());
        d.setFile(suggestedName);
        d.setVisible(true);

        if (d.getFile() == null) return null;
        String name = d.getFile();
        boolean appended = false;
        if (ext != null && !name.contains(".")) {
            name = name + "." + ext;
            appended = true;
        }
        File out = new File(d.getDirectory(), name);
        lastDir = out.getParentFile();

        // Windows/macOS dialogs already ask before overwriting; others (and our own added extension) don't.
        if (out.exists() && (!NATIVE_ASKS_OVERWRITE || appended)) {
            int r = JOptionPane.showConfirmDialog(parent, "Overwrite " + out.getName() + "?",
                    "Confirm", JOptionPane.YES_NO_OPTION);
            if (r != JOptionPane.YES_OPTION) return null;
        }
        return out;
    }
}
