package com.wint.resume.infrastructure;

import java.io.IOException;
import java.util.List;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

/** Text measuring and the characters the standard fonts can draw (Latin-1, so Portuguese works). */
final class PdfText {

  private PdfText() {
  }

  /** The text with what the font cannot draw (emoji, other scripts) replaced by "?", and no control characters. */
  static String encodable(PDType1Font font, String text) {
    StringBuilder out = new StringBuilder(text.length());
    text.codePoints().forEach(codePoint -> out.append(drawable(font, codePoint) ? Character.toString(codePoint) : "?"));
    return out.toString();
  }

  static float width(PDType1Font font, String text, float size) throws IOException {
    return font.getStringWidth(text) / 1000 * size;
  }

  /** Adds whole lines of a too-long word to {@code lines}, and returns the part that fits on the next one. */
  static String cutToFit(PDType1Font font, String word, float size, float maxWidth, List<String> lines)
    throws IOException {
    String rest = word;
    while (width(font, rest, size) > maxWidth && rest.length() > 1) {
      int fits = rest.length() - 1;
      while (fits > 1 && width(font, rest.substring(0, fits), size) > maxWidth) {
        fits--;
      }
      lines.add(rest.substring(0, fits));
      rest = rest.substring(fits);
    }
    return rest;
  }

  private static boolean drawable(PDType1Font font, int codePoint) {
    if (Character.isISOControl(codePoint)) {
      return false;
    }
    try {
      font.encode(Character.toString(codePoint));
      return true;
    } catch (IllegalArgumentException | IOException ex) {
      return false;
    }
  }
}
