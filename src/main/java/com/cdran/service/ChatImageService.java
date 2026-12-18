package com.cdran.service;

import com.cdran.exception.BusinessRuleException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Prepares a photo sent to the chatbot (Feature 21) so the AI provider can read it.
 * <ul>
 *   <li>Any image format Java can decode (JPEG, PNG, GIF, BMP, TIFF, ...) is accepted and turned into a JPEG of
 *       at most {@value #MAX_SIDE} px on the longest side: small upload to the AI, lower cost, same detail.</li>
 *   <li>WebP (Java cannot decode it, but the AI can) is passed through unchanged after a signature check.</li>
 *   <li>Anything else (not an image, or a format nobody here can read) is rejected with a friendly message.</li>
 * </ul>
 * The browser already shrinks photos before upload (chat/session.html); this is the server-side safety net.
 */
@Service
public class ChatImageService {

    /** Same as spring.servlet.multipart.max-file-size: anything bigger never reaches the application. */
    static final long MAX_UPLOAD_BYTES = 10L * 1024 * 1024;
    static final int MAX_SIDE = 1600;
    private static final float JPEG_QUALITY = 0.85f;

    /** Photo ready to send to the AI and to save: bytes, MIME type and file extension. */
    public record ChatImage(byte[] bytes, String mimeType, String extension) {
    }

    public ChatImage prepare(MultipartFile file) {
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new BusinessRuleException("image", "chat.error.imageSize");
        }
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase();
        if (!type.startsWith("image/")) {
            throw new BusinessRuleException("image", "chat.error.imageType");
        }
        byte[] original = readBytes(file);

        BufferedImage decoded = decode(original);
        if (decoded != null) {
            if ("image/jpeg".equals(type) && Math.max(decoded.getWidth(), decoded.getHeight()) <= MAX_SIDE) {
                return new ChatImage(original, "image/jpeg", ".jpg"); // already small: keep the original quality
            }
            return new ChatImage(toJpeg(decoded), "image/jpeg", ".jpg");
        }
        if (isWebp(original)) {
            return new ChatImage(original, "image/webp", ".webp");
        }
        throw new BusinessRuleException("image", "chat.error.imageType");
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BusinessRuleException("image", "chat.error.imageType");
        }
    }

    private static BufferedImage decode(byte[] bytes) {
        try {
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IOException | RuntimeException e) { // broken or unsupported file
            return null;
        }
    }

    /** WebP files start with "RIFF", 4 size bytes, then "WEBP". */
    static boolean isWebp(byte[] bytes) {
        return bytes.length > 12
                && Arrays.equals(Arrays.copyOfRange(bytes, 0, 4), "RIFF".getBytes(StandardCharsets.US_ASCII))
                && Arrays.equals(Arrays.copyOfRange(bytes, 8, 12), "WEBP".getBytes(StandardCharsets.US_ASCII));
    }

    /** Scales down to MAX_SIDE and encodes as JPEG. Transparent areas (PNG/GIF) become white, not black. */
    static byte[] toJpeg(BufferedImage source) {
        double scale = Math.min(1.0, (double) MAX_SIDE / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));

        BufferedImage rgb = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();

        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(JPEG_QUALITY);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(rgb, null, null), param);
        } catch (IOException e) {
            throw new BusinessRuleException("image", "chat.error.imageType");
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }
}
