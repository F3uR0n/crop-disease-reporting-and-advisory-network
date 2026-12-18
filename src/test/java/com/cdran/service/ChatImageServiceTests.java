package com.cdran.service;

import com.cdran.TestImages;
import com.cdran.exception.BusinessRuleException;
import com.cdran.service.ChatImageService.ChatImage;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Chatbot photos: every common image format is accepted and made small; non-images are refused. */
class ChatImageServiceTests {

    private final ChatImageService service = new ChatImageService();

    @Test
    void largePngIsShrunkToJpeg() throws IOException {
        byte[] png = TestImages.png(TestImages.sharp(3000, 2000));

        ChatImage result = service.prepare(new MockMultipartFile("image", "leaf.png", "image/png", png));

        assertThat(result.mimeType()).isEqualTo("image/jpeg");
        assertThat(result.extension()).isEqualTo(".jpg");
        BufferedImage out = ImageIO.read(new ByteArrayInputStream(result.bytes()));
        assertThat(out.getWidth()).isEqualTo(ChatImageService.MAX_SIDE);
        assertThat(out.getHeight()).isEqualTo(1067);
    }

    @Test
    void bmpAndGifAreAccepted() throws IOException {
        for (String format : new String[] {"bmp", "gif"}) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            BufferedImage rgb = new BufferedImage(600, 400, BufferedImage.TYPE_INT_RGB);
            ImageIO.write(rgb, format, bytes);

            ChatImage result = service.prepare(new MockMultipartFile("image", "leaf." + format,
                    "image/" + format, bytes.toByteArray()));

            assertThat(result.mimeType()).as(format).isEqualTo("image/jpeg");
        }
    }

    @Test
    void smallJpegIsKeptUnchanged() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(TestImages.sharp(800, 600), "jpg", bytes);
        byte[] jpeg = bytes.toByteArray();

        ChatImage result = service.prepare(new MockMultipartFile("image", "leaf.jpg", "image/jpeg", jpeg));

        assertThat(result.bytes()).isEqualTo(jpeg);
    }

    @Test
    void webpIsPassedThrough() {
        byte[] webp = "RIFF\0\0\0\0WEBPVP8 fake-data".getBytes(StandardCharsets.ISO_8859_1);

        ChatImage result = service.prepare(new MockMultipartFile("image", "leaf.webp", "image/webp", webp));

        assertThat(result.mimeType()).isEqualTo("image/webp");
        assertThat(result.bytes()).isEqualTo(webp);
    }

    @Test
    void nonImageIsRejected() {
        MockMultipartFile pdf = new MockMultipartFile("image", "notes.pdf", "application/pdf", new byte[] {1, 2, 3});
        MockMultipartFile fakeImage = new MockMultipartFile("image", "x.png", "image/png", "hello".getBytes());

        assertThatThrownBy(() -> service.prepare(pdf)).isInstanceOf(BusinessRuleException.class)
                .hasMessage("chat.error.imageType");
        assertThatThrownBy(() -> service.prepare(fakeImage)).isInstanceOf(BusinessRuleException.class)
                .hasMessage("chat.error.imageType");
    }
}
