package com.stockroom.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockroom.model.Address;
import com.stockroom.model.AppUser;
import com.stockroom.model.Category;
import com.stockroom.model.CustomerOrder;
import com.stockroom.model.OrderItem;
import com.stockroom.model.OrderStatus;
import com.stockroom.model.Product;
import com.stockroom.model.Role;
import com.stockroom.model.RoleDefinition;
import com.stockroom.repo.AddressRepository;
import com.stockroom.repo.CategoryRepository;
import com.stockroom.repo.OrderItemRepository;
import com.stockroom.repo.OrderRepository;
import com.stockroom.repo.ProductRepository;
import com.stockroom.repo.RoleRepository;
import com.stockroom.repo.UserRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductRatingWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private UserRepository users;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private ProductRepository products;

    @Autowired
    private AddressRepository addresses;

    @Autowired
    private OrderRepository orders;

    @Autowired
    private OrderItemRepository orderItems;

    @Test
    void onlyDeliveredBuyersCanSubmitOneEditableRating() throws Exception {
        String unique = UUID.randomUUID().toString();
        RoleDefinition userRole = roles.findByName(Role.USER).orElseGet(() -> roles.save(new RoleDefinition(Role.USER)));
        AppUser buyer = new AppUser();
        buyer.name = "Rating Buyer";
        buyer.email = "rating-" + unique + "@example.com";
        buyer.password = "unused-test-password";
        buyer.role = userRole;
        buyer = users.saveAndFlush(buyer);

        Category category = new Category();
        category.name = "Rating " + unique;
        category = categories.saveAndFlush(category);

        Product product = new Product();
        product.name = "Verified item " + unique;
        product.description = "A product for rating tests.";
        product.price = new BigDecimal("25.00");
        product.stock = 3;
        product.active = true;
        product.category = category;
        product = products.saveAndFlush(product);

        Address address = new Address();
        address.user = buyer;
        address.line1 = "1 Test Lane";
        address.city = "Test City";
        address.country = "India";
        address = addresses.saveAndFlush(address);

        CustomerOrder order = new CustomerOrder();
        order.user = buyer;
        order.address = address;
        order.status = OrderStatus.PLACED;
        order.total = product.price;
        order = orders.saveAndFlush(order);

        OrderItem line = new OrderItem();
        line.order = order;
        line.product = product;
        line.productName = product.name;
        line.price = product.price;
        line.quantity = 1;
        orderItems.saveAndFlush(line);

        String ratingUrl = "/api/products/" + product.id + "/ratings";
        mockMvc.perform(post(ratingUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(ratingUrl)
                        .with(user(buyer.email).roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isForbidden());

        order.status = OrderStatus.DELIVERED;
        orders.saveAndFlush(order);
        mockMvc.perform(post(ratingUrl)
                        .with(user(buyer.email).roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(4.0))
                .andExpect(jsonPath("$.ratingCount").value(1))
                .andExpect(jsonPath("$.userRating").value(4))
                .andExpect(jsonPath("$.eligibleToRate").value(true));

        mockMvc.perform(post(ratingUrl)
                        .with(user(buyer.email).roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.ratingCount").value(1))
                .andExpect(jsonPath("$.userRating").value(5));

        mockMvc.perform(get(ratingUrl))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.ratingCount").value(1));

        mockMvc.perform(get("/shop"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(product.name)))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("5.0")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("(1)")));
    }
}
