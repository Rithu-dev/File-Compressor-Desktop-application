package com.filetools;

import com.filetools.compress.CompressTool;
import com.filetools.pdf.ImageToPdfTool;

import javax.swing.*;
import java.util.List;

public class App {

    /** Register new features here. Each one becomes a tab. */
    private static List<Tool> tools() {
        return List.of(
                new CompressTool(),
                new ImageToPdfTool()
        );
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }

            JFrame frame = new JFrame("File Toolkit (100% offline)");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            JTabbedPane tabs = new JTabbedPane();
            for (Tool t : tools()) tabs.addTab(t.name(), t.createPanel());

            frame.add(tabs);
            frame.setSize(760, 560);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
