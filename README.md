# File Toolkit (offline)

Desktop app (Java 17 + Swing + Apache PDFBox). Files never leave your computer.

## Features
- Compress: images, PDF, docx/pptx/xlsx (pictures inside are shrunk), any other file (lossless ZIP)
  - 3 presets with exact resulting size shown before saving
  - Custom target size (e.g. 50 KB): finds the best quality that fits
- Image to PDF: add many images, reorder, choose page style and quality

## Run (VS Code)
Install "Extension Pack for Java", open this folder, open App.java, press F5.

## Build a single runnable jar (needs Maven)
    mvn package
    java -jar target/file-toolkit-2.0.0.jar

## Extending
- New feature tab: implement `Tool`, register in `App.tools()`.
- New file type for Compress: implement `FileCompressor`, register in `CompressorRegistry`.
- Tune presets: `Quality.java`.
