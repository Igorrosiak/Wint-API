package com.wint.resume.infrastructure;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/**
 * A top-to-bottom writer on A4 pages: wraps text to the page width and starts a new page when the
 * current one is full. Uses the PDF standard fonts, which every reader has, so nothing is embedded.
 */
final class PdfCanvas implements AutoCloseable {

  static final Color INK = new Color(17, 24, 39);
  static final Color MUTED = new Color(75, 85, 99);
  static final Color BRAND = new Color(55, 48, 163);

  private static final float MARGIN = 56;
  private static final float LEADING = 1.35f;

  private final PDDocument document = new PDDocument();
  private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
  private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
  private final float width = PDRectangle.A4.getWidth() - 2 * MARGIN;
  private PDPageContentStream page;
  private float y;

  PdfCanvas(String title, String author) throws IOException {
    document.getDocumentInformation().setTitle(title);
    document.getDocumentInformation().setAuthor(author);
    document.getDocumentInformation().setCreator("Wint");
    newPage();
  }

  /** Wrapped text; {@code indent} shifts it right, for bullets and nested lines. */
  void text(String text, float size, boolean strong, Color color, float indent) throws IOException {
    PDType1Font font = strong ? bold : regular;
    for (String paragraph : text.split("\\R")) {
      for (String line : wrap(PdfText.encodable(font, paragraph.strip()), font, size, width - indent)) {
        ensureRoom(size * LEADING);
        page.beginText();
        page.setFont(font, size);
        page.setNonStrokingColor(color);
        page.newLineAtOffset(MARGIN + indent, y - size);
        page.showText(line);
        page.endText();
        y -= size * LEADING;
      }
    }
  }

  /** A section title with a thin rule under it; never left alone at the bottom of a page. */
  void heading(String title) throws IOException {
    gap(10);
    ensureRoom(60);
    text(title.toUpperCase(java.util.Locale.ROOT), 11, true, BRAND, 0);
    page.setStrokingColor(BRAND);
    page.setLineWidth(0.6f);
    page.moveTo(MARGIN, y + 2);
    page.lineTo(MARGIN + width, y + 2);
    page.stroke();
    gap(6);
  }

  void gap(float points) {
    y -= points;
  }

  byte[] toBytes() throws IOException {
    page.close();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    document.save(out);
    return out.toByteArray();
  }

  @Override
  public void close() throws IOException {
    document.close();
  }

  private void ensureRoom(float height) throws IOException {
    if (y - height < MARGIN) {
      page.close();
      newPage();
    }
  }

  private void newPage() throws IOException {
    PDPage next = new PDPage(PDRectangle.A4);
    document.addPage(next);
    page = new PDPageContentStream(document, next);
    y = PDRectangle.A4.getHeight() - MARGIN;
  }

  /** Greedy word wrap by the font's real widths; a word longer than the line is cut. */
  private static List<String> wrap(String text, PDType1Font font, float size, float maxWidth) throws IOException {
    List<String> lines = new ArrayList<>();
    StringBuilder line = new StringBuilder();
    for (String word : text.split(" +")) {
      String candidate = line.isEmpty() ? word : line + " " + word;
      if (PdfText.width(font, candidate, size) <= maxWidth) {
        line = new StringBuilder(candidate);
        continue;
      }
      if (!line.isEmpty()) {
        lines.add(line.toString());
      }
      line = new StringBuilder(PdfText.cutToFit(font, word, size, maxWidth, lines));
    }
    lines.add(line.toString());
    return lines;
  }
}
