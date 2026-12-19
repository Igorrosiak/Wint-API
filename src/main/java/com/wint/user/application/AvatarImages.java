package com.wint.user.application;

import com.wint.shared.error.BusinessRuleException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.stereotype.Component;

/**
 * Normalizes uploaded profile photos. The upload is identified by its bytes (never by the
 * client's file name or content type), checked for size before decoding (decompression bombs),
 * cropped to a square, scaled down and re-encoded. Re-encoding drops all metadata, including
 * EXIF location, and anything smuggled inside a file that merely looks like an image.
 */
@Component
class AvatarImages {

  static final int SIZE = 400;
  private static final int MAX_SOURCE_PIXELS = 40_000_000;
  private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
  private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G'};

  record Avatar(byte[] content, String contentType, String extension) {
  }

  Avatar normalize(byte[] upload) {
    String format = formatOf(upload);
    BufferedImage source = decode(upload);
    BufferedImage square = cropAndScale(source, format.equals("png"));
    return new Avatar(encode(square, format), "image/" + (format.equals("png") ? "png" : "jpeg"), format);
  }

  private static String formatOf(byte[] upload) {
    if (startsWith(upload, JPEG)) {
      return "jpg";
    }
    if (startsWith(upload, PNG)) {
      return "png";
    }
    throw new BusinessRuleException("avatar.unsupported-type", "Upload a JPEG or PNG image");
  }

  private static BufferedImage decode(byte[] upload) {
    try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(upload))) {
      var readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) {
        throw new BusinessRuleException("avatar.unreadable", "The image could not be read");
      }
      ImageReader reader = readers.next();
      try {
        reader.setInput(input, true, true);
        if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_SOURCE_PIXELS) {
          throw new BusinessRuleException("avatar.too-large", "The image is too large");
        }
        return reader.read(0);
      } finally {
        reader.dispose();
      }
    } catch (IOException ex) {
      throw new BusinessRuleException("avatar.unreadable", "The image could not be read");
    }
  }

  private static BufferedImage cropAndScale(BufferedImage source, boolean keepAlpha) {
    int side = Math.min(source.getWidth(), source.getHeight());
    int x = (source.getWidth() - side) / 2;
    int y = (source.getHeight() - side) / 2;
    int target = Math.min(side, SIZE);
    BufferedImage result = new BufferedImage(target, target,
      keepAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
    Graphics2D graphics = result.createGraphics();
    try {
      graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      graphics.drawImage(source, 0, 0, target, target, x, y, x + side, y + side, null);
    } finally {
      graphics.dispose();
    }
    return result;
  }

  private static byte[] encode(BufferedImage image, String format) {
    try {
      ByteArrayOutputStream output = new ByteArrayOutputStream();
      ImageIO.write(image, format.equals("png") ? "png" : "jpeg", output);
      return output.toByteArray();
    } catch (IOException ex) {
      throw new IllegalStateException("Could not encode the avatar", ex);
    }
  }

  private static boolean startsWith(byte[] data, byte[] prefix) {
    return data.length >= prefix.length && Arrays.equals(data, 0, prefix.length, prefix, 0, prefix.length);
  }
}
