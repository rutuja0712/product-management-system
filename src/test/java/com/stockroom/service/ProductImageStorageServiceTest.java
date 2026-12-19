package com.stockroom.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.stockroom.exception.BusinessException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockMultipartFile;

class ProductImageStorageServiceTest {

    private JdbcTemplate jdbcTemplate;
    private ProductImageStorageService storageService;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:images;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS product_images");
        jdbcTemplate.execute("CREATE TABLE product_images ("
                + "id VARCHAR(36) PRIMARY KEY, content_type VARCHAR(32) NOT NULL, image_data BYTEA NOT NULL, "
                + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
        storageService = new ProductImageStorageService(jdbcTemplate, "uploads");
    }

    @Test
    void storesPngBytesInDatabaseAndReturnsPersistentImageEndpoint() throws IOException {
        byte[] expectedBytes = pngBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file", "../product.png", "text/plain", expectedBytes);

        String url = storageService.store(file);

        assertThat(url).matches("/api/images/[a-f0-9-]{36}");
        ProductImageStorageService.StoredImage stored = storageService.get(url.substring("/api/images/".length()));
        assertThat(stored.contentType()).isEqualTo("image/png");
        assertThat(stored.data()).containsExactly(expectedBytes);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM product_images", Integer.class)).isEqualTo(1);
    }

    @Test
    void rejectsFilesThatAreNotImages() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "product.png", "image/png", "not an image".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> storageService.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("valid JPEG or PNG");
    }

    @Test
    void rejectsImagesOverTheSizeLimit() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThatThrownBy(() -> storageService.store(file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("5 MB or smaller");
    }

    private byte[] pngBytes() throws IOException {
        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), "png", imageBytes);
        return imageBytes.toByteArray();
    }
}
