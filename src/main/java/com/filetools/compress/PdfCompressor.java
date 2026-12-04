package com.filetools.compress;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSBase;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdfwriter.compress.CompressParameters;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.*;

/**
 * Shrinks PDFs by re-encoding embedded images as JPEG (lower quality / resolution)
 * and by compressing the PDF structure itself. Text and vector content is untouched.
 */
public class PdfCompressor implements FileCompressor {

    @Override public String description() { return "PDF document"; }
    @Override public boolean supports(File f) { return FileCompressor.extensionOf(f).equals("pdf"); }
    @Override public boolean isLossy() { return true; }
    @Override public String outputExtension(File input) { return "pdf"; }

    @Override
    public byte[] compress(File input, Settings s) throws IOException {
        try (PDDocument doc = Loader.loadPDF(input)) {
            Map<COSBase, PDImageXObject> done = new IdentityHashMap<>();
            Set<COSBase> visitedForms = Collections.newSetFromMap(new IdentityHashMap<>());
            for (PDPage page : doc.getPages()) {
                process(doc, page.getResources(), s, done, visitedForms);
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            doc.save(bos, CompressParameters.DEFAULT_COMPRESSION);
            return bos.toByteArray();
        }
    }

    private void process(PDDocument doc, PDResources res, Settings s,
                         Map<COSBase, PDImageXObject> done, Set<COSBase> forms) throws IOException {
        if (res == null) return;
        List<COSName> names = new ArrayList<>();
        for (COSName n : res.getXObjectNames()) names.add(n);

        for (COSName name : names) {
            PDXObject xo = res.getXObject(name);
            if (xo instanceof PDImageXObject old) {
                COSBase key = old.getCOSObject();
                if (!done.containsKey(key)) done.put(key, recompress(doc, old, s));
                PDImageXObject replacement = done.get(key);
                if (replacement != null) res.put(name, replacement);
            } else if (xo instanceof PDFormXObject form) {
                if (forms.add(form.getCOSObject())) process(doc, form.getResources(), s, done, forms);
            }
        }
    }

    /** Returns a smaller JPEG version of the image, or null to keep the original. */
    private PDImageXObject recompress(PDDocument doc, PDImageXObject old, Settings s) {
        try {
            if (old.isStencil() || old.getSoftMask() != null || old.getMask() != null) return null;
            BufferedImage src = old.getImage();
            BufferedImage rgb = ImageUtil.scale(src, s.scale(), false);
            PDImageXObject n = JPEGFactory.createFromImage(doc, rgb, s.jpegQuality());
            return rawSize(n) < rawSize(old) ? n : null;
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    private static long rawSize(PDImageXObject img) throws IOException {
        try (InputStream in = img.getCOSObject().createRawInputStream()) {
            return in.transferTo(OutputStream.nullOutputStream());
        }
    }
}
