package com.stockroom.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserAdminControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void ensureProductImageTableExists() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS product_images ("
                + "id VARCHAR(36) PRIMARY KEY, content_type VARCHAR(32) NOT NULL, image_data BLOB NOT NULL, "
                + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
    }

    @Test
    void userManagementRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userManagementIsRestrictedToSuperAdmins() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void superAdminCanListUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(user("root").roles("SUPER_ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void productImageUploadRequiresAdminAccess() throws Exception {
        mockMvc.perform(multipart("/api/admin/images").file("file", new byte[0]))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(multipart("/api/admin/images")
                        .file("file", new byte[0])
                        .with(user("shopper").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminsCanUploadAndPubliclyRetrieveProductImages() throws Exception {
        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), "png", imageBytes);
        MockMultipartFile image = new MockMultipartFile(
                "file", "product.png", MediaType.IMAGE_PNG_VALUE, imageBytes.toByteArray());

        MvcResult uploadResult = mockMvc.perform(multipart("/api/admin/images")
                        .file(image)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isCreated())
                .andReturn();
        String imageUrl = objectMapper.readTree(uploadResult.getResponse().getContentAsByteArray())
                .get("url").asText();
        mockMvc.perform(get(imageUrl))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG));
    }

    @Test
    void shopAndAboutHaveSeparateNavigableRoutes() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("store"))
                .andExpect(model().attribute("page", "home"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "id=\"shop\" class=\"shop-section container-fluid\"")));

        mockMvc.perform(get("/shop"))
                .andExpect(status().isOk())
                .andExpect(view().name("store"))
                .andExpect(model().attribute("page", "shop"));

        mockMvc.perform(get("/about"))
                .andExpect(status().isOk())
                .andExpect(view().name("store"))
                .andExpect(model().attribute("page", "about"));
    }
}
