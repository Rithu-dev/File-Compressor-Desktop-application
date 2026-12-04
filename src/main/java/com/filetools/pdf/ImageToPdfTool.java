package com.filetools.pdf;

import com.filetools.FilePicker;
import com.filetools.Tool;
import com.filetools.compress.ImageUtil;
import com.filetools.compress.Quality;
import com.filetools.compress.Sizes;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Combine one or more images into a single PDF (reorderable). */
public class ImageToPdfTool implements Tool {

    @Override public String name() { return "Image to PDF"; }

    @Override public JComponent createPanel() { return new Panel(); }

    private static final Set<String> IMG_EXT = Set.of("jpg", "jpeg", "png", "bmp", "gif");

    private static class Panel extends JPanel {
        private final DefaultListModel<File> model = new DefaultListModel<>();
        private final JList<File> list = new JList<>(model);
        private final JComboBox<String> pageBox = new JComboBox<>(new String[]{
                "Match image shape", "A4 (auto orientation)"});
        private final JComboBox<String> qualityBox = new JComboBox<>(new String[]{
                "Original (no recompression)", "High quality (smaller)", "Medium quality (smaller)",
                "Low quality (smallest)"});
        private final JLabel status = new JLabel("Add images, then arrange their order.");
        private final JButton createBtn = new JButton("Create PDF...");

        Panel() {
            setLayout(new BorderLayout(10, 10));
            setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

            list.setCellRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> l, Object v, int i,
                                                              boolean sel, boolean focus) {
                    File f = (File) v;
                    return super.getListCellRendererComponent(l,
                            (i + 1) + ".  " + f.getName() + "   (" + Sizes.format(f.length()) + ")",
                            i, sel, focus);
                }
            });
            list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
            add(new JScrollPane(list), BorderLayout.CENTER);

            // buttons on the right
            JButton add = new JButton("Add images...");
            JButton remove = new JButton("Remove");
            JButton up = new JButton("Move up");
            JButton down = new JButton("Move down");
            JButton clear = new JButton("Clear all");
            add.addActionListener(e -> addImages());
            remove.addActionListener(e -> removeSelected());
            up.addActionListener(e -> move(-1));
            down.addActionListener(e -> move(1));
            clear.addActionListener(e -> { model.clear(); updateStatus(); });

            JPanel side = new JPanel(new GridLayout(0, 1, 6, 6));
            side.add(add); side.add(remove); side.add(up); side.add(down); side.add(clear);
            JPanel sideWrap = new JPanel(new BorderLayout());
            sideWrap.add(side, BorderLayout.NORTH);
            add(sideWrap, BorderLayout.EAST);

            // bottom: options + create
            JPanel opts = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
            opts.add(new JLabel("Page:"));
            opts.add(pageBox);
            opts.add(new JLabel("Image quality:"));
            opts.add(qualityBox);

            createBtn.addActionListener(e -> createPdf());
            JPanel bottom = new JPanel(new BorderLayout(8, 8));
            bottom.add(opts, BorderLayout.NORTH);
            bottom.add(status, BorderLayout.CENTER);
            bottom.add(createBtn, BorderLayout.EAST);
            add(bottom, BorderLayout.SOUTH);

            enableDrop();
            updateStatus();
        }

        private void enableDrop() {
            TransferHandler th = new TransferHandler() {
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
                        addFiles(files);
                        return true;
                    } catch (Exception ex) {
                        return false;
                    }
                }
            };
            setTransferHandler(th);
            list.setTransferHandler(th);
        }

        private void addImages() {
            File[] files = FilePicker.open(this, "Choose images", true,
                    "*.jpg;*.jpeg;*.png;*.bmp;*.gif");
            if (files.length > 0) addFiles(List.of(files));
        }

        private void addFiles(List<File> files) {
            int skipped = 0;
            for (File f : files) {
                String n = f.getName().toLowerCase(Locale.ROOT);
                int dot = n.lastIndexOf('.');
                String ext = dot >= 0 ? n.substring(dot + 1) : "";
                if (f.isFile() && IMG_EXT.contains(ext)) model.addElement(f);
                else skipped++;
            }
            updateStatus();
            if (skipped > 0) status.setText(status.getText() + "  (" + skipped + " non-image file(s) skipped)");
        }

        private void removeSelected() {
            int[] idx = list.getSelectedIndices();
            for (int i = idx.length - 1; i >= 0; i--) model.remove(idx[i]);
            updateStatus();
        }

        private void move(int delta) {
            int[] idx = list.getSelectedIndices();
            if (idx.length == 0) return;
            List<Integer> newSel = new ArrayList<>();
            if (delta < 0) {
                for (int i : idx) {
                    if (i + delta < 0) return;
                }
                for (int i : idx) {
                    File f = model.remove(i);
                    model.add(i + delta, f);
                    newSel.add(i + delta);
                }
            } else {
                for (int i : idx) {
                    if (i + delta >= model.size()) return;
                }
                for (int k = idx.length - 1; k >= 0; k--) {
                    int i = idx[k];
                    File f = model.remove(i);
                    model.add(i + delta, f);
                    newSel.add(i + delta);
                }
            }
            list.setSelectedIndices(newSel.stream().mapToInt(Integer::intValue).toArray());
        }

        private void updateStatus() {
            status.setText(model.isEmpty()
                    ? "Add images (or drag & drop them here), then arrange their order."
                    : model.size() + " image(s). Pages follow the order in the list.");
            createBtn.setEnabled(!model.isEmpty());
        }

        private void createPdf() {
            if (model.isEmpty()) return;
            File first = model.get(0);
            File out = FilePicker.save(this, first.getParentFile(), "images.pdf", "pdf");
            if (out == null) return;

            final List<File> files = new ArrayList<>();
            for (int i = 0; i < model.size(); i++) files.add(model.get(i));
            final boolean a4 = pageBox.getSelectedIndex() == 1;
            final Quality q = switch (qualityBox.getSelectedIndex()) {
                case 1 -> Quality.HIGH;
                case 2 -> Quality.MEDIUM;
                case 3 -> Quality.LOW;
                default -> null;
            };
            final File target = out;

            createBtn.setEnabled(false);
            status.setText("Creating PDF...");
            new SwingWorker<Long, Void>() {
                @Override
                protected Long doInBackground() throws Exception {
                    build(files, target, a4, q);
                    return target.length();
                }

                @Override
                protected void done() {
                    createBtn.setEnabled(true);
                    try {
                        status.setText("Saved " + target.getName() + " (" + Sizes.format(get()) + ")");
                    } catch (Exception ex) {
                        Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                        status.setText("Failed: " + c.getMessage());
                    }
                }
            }.execute();
        }

        private static void build(List<File> files, File out, boolean a4, Quality q) throws IOException {
            try (PDDocument doc = new PDDocument()) {
                for (File f : files) {
                    PDImageXObject img;
                    if (q == null) {
                        img = PDImageXObject.createFromFileByContent(f, doc);
                    } else {
                        BufferedImage src = ImageIO.read(f);
                        if (src == null) throw new IOException("Could not read image: " + f.getName());
                        BufferedImage rgb = ImageUtil.toRgb(src, q.settings.scale());
                        img = JPEGFactory.createFromImage(doc, rgb, q.settings.jpegQuality());
                    }
                    float iw = img.getWidth();
                    float ih = img.getHeight();

                    PDRectangle box;
                    float x, y, w, h;
                    if (a4) {
                        box = iw > ih ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                                      : PDRectangle.A4;
                        float margin = 24f;
                        float k = Math.min((box.getWidth() - 2 * margin) / iw,
                                           (box.getHeight() - 2 * margin) / ih);
                        w = iw * k;
                        h = ih * k;
                        x = (box.getWidth() - w) / 2;
                        y = (box.getHeight() - h) / 2;
                    } else {
                        float k = 842f / Math.max(iw, ih); // longest side = A4 length, keeps pages sane
                        w = iw * k;
                        h = ih * k;
                        box = new PDRectangle(w, h);
                        x = 0;
                        y = 0;
                    }
                    PDPage page = new PDPage(box);
                    doc.addPage(page);
                    try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                        cs.drawImage(img, x, y, w, h);
                    }
                }
                doc.save(out);
            }
        }
    }
}
