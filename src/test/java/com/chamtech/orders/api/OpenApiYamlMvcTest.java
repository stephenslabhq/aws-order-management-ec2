package com.chamtech.orders.api;

import com.chamtech.orders.customer.persistence.CustomerRepository;
import com.chamtech.orders.order.persistence.OrderRepository;
import com.chamtech.orders.product.persistence.ProductRepository;
import com.chamtech.orders.user.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.yaml.snakeyaml.Yaml;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiYamlMvcTest {

    private static final MediaType OPENAPI_YAML = MediaType.parseMediaType("application/vnd.oai.openapi");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;
    @MockitoBean
    private CustomerRepository customerRepository;
    @MockitoBean
    private ProductRepository productRepository;
    @MockitoBean
    private OrderRepository orderRepository;

    @Test
    void servesRealNonEmptyOpenApiYaml() throws Exception {
        String body = mockMvc.perform(get("/v3/api-docs.yaml")
                        .header("X-Correlation-ID", "trace-openapi-yaml"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(OPENAPI_YAML))
                .andExpect(header().string("X-Correlation-ID", "trace-openapi-yaml"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).isNotBlank();
        Object parsedDocument = new Yaml().load(body);
        assertThat(parsedDocument).isInstanceOf(Map.class);
        Map<?, ?> document = (Map<?, ?>) parsedDocument;
        assertThat(document.get("openapi")).isNotNull();
        assertThat(document.get("info")).isInstanceOf(Map.class);
        assertThat(document.get("paths")).isInstanceOf(Map.class);
        assertThat((Map<?, ?>) document.get("paths")).isNotEmpty();
    }
}
