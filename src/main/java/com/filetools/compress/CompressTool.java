package com.filetools.compress;

import com.filetools.FilePicker;
import com.filetools.Tool;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class CompressTool implements Tool {

    @Override public String name() { return "Compress"; }

    @Override public JComponent createPanel() { return new CompressPanel(); }

    private static class CompressPanel extends JPanel {
        private File selected;
        private FileCompressor compressor;
        private final Map<Quality, byte[]> presetResults = new EnumMap<>(Quality.class);
        private byte[] customResult;
        private byte[] losslessResult;

        private final Map<Quality, JRadioButton> presetRadios = new EnumMap<>(Quality.class);
        private final JRadioButton rbCustom = new JRadioButton("Custom target size:");
        private final JRadioButton rbLossless = new JRadioButton("Lossless");
        private final JTextField targetField = new JTextField("50", 6);
        private final JComboBox<String> unitBox = new JComboBox<>(new String[]{"KB", "MB"});
        private final JButton calcBtn = new JButton("Calculate");
        private final JLabel customInfo = new JLabel(" ");
        private final JPanel customRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        private final JLabel losslessNote = new JLabel(" ");

        private final JLabel fileLabel = new JLabel("No file selected (click Browse or drop any file here)");
        private final JLabel originalLabel = new JLabel(" ");
        private final JLabel status = new JLabel(" ");
        private final JProgressBar progress = new JProgressBar();
        private final JButton browseBtn = new JButton("Browse...");
        private final JButton saveBtn = new JButton("Compress & Save...");

        CompressPanel() {
            setLayout(new BorderLayout(10, 10));
            setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

            // top: file selection
            browseBtn.addActionListener(e -> browse());
            JPanel top = new JPanel(new BorderLayout(8, 4));
            top.add(browseBtn, BorderLayout.WEST);
            top.add(fileLabel, BorderLayout.CENTER);
            top.add(originalLabel, BorderLayout.SOUTH);
            add(top, BorderLayout.NORTH);

            // center: options
            JPanel options = new JPanel();
            options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));
            options.setBorder(BorderFactory.createTitledBorder(
                    "Choose quality (the resulting size is shown before saving)"));

            ButtonGroup group = new ButtonGroup();
            for (Quality q : Quality.values()) {
                JRadioButton rb = styled(new JRadioButton(q.label));
                rb.setEnabled(false);
                group.add(rb);
                presetRadios.put(q, rb);
                options.add(rb);
            }
            styled(rbCustom);
            rbCustom.setEnabled(false);
            group.add(rbCustom);
            customRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            customRow.add(rbCustom);
            customRow.add(targetField);
            customRow.add(unitBox);
            customRow.add(calcBtn);
            calcBtn.setEnabled(false);
            calcBtn.addActionListener(e -> calculateCustom());
            options.add(customRow);
            customInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
            customInfo.setBorder(BorderFactory.createEmptyBorder(2, 30, 8, 8));
            options.add(customInfo);

            styled(rbLossless);
            rbLossless.setEnabled(false);
            group.add(rbLossless);
            options.add(rbLossless);
            losslessNote.setAlignmentX(Component.LEFT_ALIGNMENT);
            losslessNote.setBorder(BorderFactory.createEmptyBorder(2, 30, 8, 8));
            options.add(losslessNote);
            rbLossless.setVisible(false);
            losslessNote.setVisible(false);

            presetRadios.get(Quality.MEDIUM).setSelected(true);
            add(options, BorderLayout.CENTER);

            // bottom
            progress.setVisible(false);
            saveBtn.setEnabled(false);
            saveBtn.addActionListener(e -> save());
            JPanel bottom = new JPanel(new BorderLayout(8, 8));
            bottom.add(status, BorderLayout.NORTH);
            bottom.add(progress, BorderLayout.CENTER);
            bottom.add(saveBtn, BorderLayout.EAST);
            add(bottom, BorderLayout.SOUTH);

            enableFileDrop();
        }

        private static JRadioButton styled(JRadioButton rb) {
            rb.setFont(rb.getFont().deriveFont(14f));
            rb.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            rb.setAlignmentX(Component.LEFT_ALIGNMENT);
            return rb;
        }

        private void enableFileDrop() {
            setTransferHandler(new TransferHandler() {
                @Override
                public boolean canImport(TransferSupport s) {
                    return s.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
                }

                @Override
                @SuppressWarnings("unchecked")
                public boolean importData(TransferSupport s) {
                    try {
                        List<File> files = (List<File>) s.getTransferable()
                                .getTransferData(DataFlavor.javaFileListFlavor);
                        if (!files.isEmpty()) loadFile(files.get(0));
                        return true;
                    } catch (Exception ex) {
                        return false;
                    }
                }
            });
        }

        private void browse() {
            File[] f = FilePicker.open(this, "Choose a file to compress", false, null);
            if (f.length > 0) loadFile(f[0]);
        }

        private void busy(boolean b, String msg) {
            progress.setVisible(b);
            progress.setIndeterminate(b);
            calcBtn.setEnabled(!b && selected != null && compressor != null && compressor.isLossy());
            saveBtn.setEnabled(!b && hasResults());
            status.setText(msg);
        }

        private boolean hasResults() {
            return !presetResults.isEmpty() || losslessResult != null || customResult != null;
        }

        // ---------------------------------------------------------------- load + presets

        private void loadFile(File f) {
            if (!f.isFile()) {
                JOptionPane.showMessageDialog(this, "Please choose a file (not a folder).");
                return;
            }
            selected = f;
            compressor = CompressorRegistry.forFile(f);
            presetResults.clear();
            customResult = null;
            losslessResult = null;
            final boolean lossy = compressor.isLossy();

            presetRadios.values().forEach(rb -> rb.setVisible(lossy));
            customRow.setVisible(lossy);
            customInfo.setVisible(lossy);
            customInfo.setText(" ");
            rbCustom.setEnabled(false);
            rbLossless.setVisible(!lossy);
            losslessNote.setVisible(!lossy);

            fileLabel.setText(f.getName() + "   [" + compressor.description() + "]");
            originalLabel.setText("Original size: " + Sizes.format(f.length()));
            presetRadios.forEach((q, rb) -> {
                rb.setEnabled(false);
                rb.setText(q.label + "  —  calculating...");
            });
            rbLossless.setText("Lossless  —  calculating...");
            rbLossless.setEnabled(false);
            losslessNote.setText(" ");
            busy(true, "Calculating resulting sizes...");

            final File file = f;
            final FileCompressor comp = compressor;
            new SwingWorker<List<byte[]>, Void>() {
                @Override
                protected List<byte[]> doInBackground() throws Exception {
                    List<byte[]> out = new ArrayList<>();
                    if (comp.isLossy()) {
                        for (Quality q : Quality.values()) out.add(comp.compress(file, q.settings));
                    } else {
                        out.add(comp.compress(file, Quality.HIGH.settings));
                    }
                    return out;
                }

                @Override
                protected void done() {
                    if (file != selected) return; // user chose another file meanwhile
                    try {
                        List<byte[]> r = get();
                        long original = file.length();
                        if (comp.isLossy()) {
                            Quality[] qs = Quality.values();
                            for (int i = 0; i < qs.length; i++) {
                                byte[] d = r.get(i);
                                presetResults.put(qs[i], d);
                                JRadioButton rb = presetRadios.get(qs[i]);
                                rb.setText(String.format("%s  —  %s  (%s)", qs[i].label,
                                        Sizes.format(d.length), Sizes.delta(original, d.length)));
                                rb.setEnabled(true);
                            }
                            long distinct = presetResults.values().stream().map(b -> b.length).distinct().count();
                            busy(false, distinct == 1
                                    ? "Note: no compressible images were found, so all levels give the same size."
                                    : "Ready. These sizes are exact, not estimates.");
                        } else {
                            losslessResult = r.get(0);
                            rbLossless.setText(String.format("Lossless ZIP  —  %s  (%s)",
                                    Sizes.format(losslessResult.length), Sizes.delta(original, losslessResult.length)));
                            rbLossless.setEnabled(true);
                            rbLossless.setSelected(true);
                            losslessNote.setText("<html>Plain files can only be compressed losslessly, so the size can't be<br>"
                                    + "chosen freely. Already-compressed files (zip, mp4, ...) won't shrink.</html>");
                            busy(false, "Ready. This size is exact, not an estimate.");
                        }
                    } catch (Exception ex) {
                        busy(false, "Failed: " + errorMessage(ex));
                    }
                }
            }.execute();
        }

        // ---------------------------------------------------------------- custom target

        private long parseTarget() {
            try {
                double v = Double.parseDouble(targetField.getText().trim().replace(',', '.'));
                if (v <= 0) return -1;
                return (long) (v * (unitBox.getSelectedIndex() == 0 ? 1024 : 1024 * 1024));
            } catch (NumberFormatException e) {
                return -1;
            }
        }

        private void calculateCustom() {
            if (selected == null || compressor == null) return;
            final long target = parseTarget();
            if (target <= 0) {
                customInfo.setText("Enter a valid number, e.g. 50");
                return;
            }
            final File file = selected;
            final FileCompressor comp = compressor;
            customInfo.setText("Searching...");
            busy(true, "Searching for the best quality that fits " + Sizes.format(target) + "...");

            new SwingWorker<TargetSizeSearch.Result, Void>() {
                @Override
                protected TargetSizeSearch.Result doInBackground() throws Exception {
                    return TargetSizeSearch.find(comp, file, target);
                }

                @Override
                protected void done() {
                    if (file != selected) return;
                    try {
                        TargetSizeSearch.Result r = get();
                        customResult = r.data();
                        String sz = Sizes.format(r.data().length);
                        if (!r.reached()) {
                            customInfo.setText("<html>Can't reach " + Sizes.format(target)
                                    + ". Smallest possible: <b>" + sz + "</b> (" + r.settings().describe()
                                    + ").<br>Try a larger target.</html>");
                            rbCustom.setText("Custom target (smallest possible):");
                        } else if (r.alreadyBelow()) {
                            customInfo.setText("<html>Best quality already fits: <b>" + sz + "</b> ("
                                    + r.settings().describe() + ")</html>");
                            rbCustom.setText("Custom target size:");
                        } else {
                            customInfo.setText("<html>Result: <b>" + sz + "</b> for target "
                                    + Sizes.format(target) + " (" + r.settings().describe() + ")</html>");
                            rbCustom.setText("Custom target size:");
                        }
                        rbCustom.setEnabled(true);
                        rbCustom.setSelected(true);
                        busy(false, "Ready. The saved file will be exactly " + sz + ".");
                    } catch (Exception ex) {
                        customInfo.setText(" ");
                        busy(false, "Failed: " + errorMessage(ex));
                    }
                }
            }.execute();
        }

        // ---------------------------------------------------------------- save

        private byte[] chosenData() {
            if (rbCustom.isSelected() && customResult != null) return customResult;
            if (!compressor.isLossy()) return losslessResult;
            for (Map.Entry<Quality, JRadioButton> e : presetRadios.entrySet()) {
                if (e.getValue().isSelected()) return presetResults.get(e.getKey());
            }
            return presetResults.get(Quality.MEDIUM);
        }

        private void save() {
            if (selected == null || !hasResults()) return;
            byte[] data = chosenData();
            if (data == null) return;

            String base = selected.getName();
            int dot = base.lastIndexOf('.');
            if (dot > 0) base = base.substring(0, dot);

            String ext = compressor.outputExtension(selected);
            File out = FilePicker.save(this, selected.getParentFile(), base + "-compressed." + ext, ext);
            if (out == null) return;
            try {
                Files.write(out.toPath(), data);
                status.setText("Saved " + out.getName() + " (" + Sizes.format(data.length) + ")");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Could not save: " + errorMessage(ex),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        private static String errorMessage(Exception ex) {
            Throwable c = ex.getCause() != null ? ex.getCause() : ex;
            return c instanceof OutOfMemoryError
                    ? "file too large for available memory"
                    : String.valueOf(c.getMessage());
        }
    }
}
