package edu.sst.independentmakersmarketplace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.service.ProductService;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MarketplacePostgreSqlIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
        sellerProfileRepository.deleteAll();
    }

    @Test
    void sampleWorkflowEndToEndAgainstPostgres() throws Exception {
        MvcResult sellerResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio",
                                  "email": "clay@example.test",
                                  "shopDescription": "Makes ceramic kitchenware",
                                  "makerCategories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andReturn();

        SellerProfileResponse createdSeller = objectMapper.readValue(
                sellerResult.getResponse().getContentAsString(), SellerProfileResponse.class);

        MvcResult productResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": "Glazed tea mug",
                                  "description": "Handmade blue stoneware mug",
                                  "categoryTags": ["drinkware"],
                                  "ownerId": %d
                                }
                                """.formatted(createdSeller.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.productName").value("Glazed tea mug"))
                .andExpect(jsonPath("$.ownerId").value(createdSeller.id()))
                .andReturn();

        ProductResponse createdProduct = objectMapper.readValue(
                productResult.getResponse().getContentAsString(), ProductResponse.class);

        mockMvc.perform(get("/api/profiles/{id}", createdSeller.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"));

        mockMvc.perform(get("/api/listings/{id}", createdProduct.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("Glazed tea mug"))
                .andExpect(jsonPath("$.ownerId").value(createdSeller.id()));

        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(createdSeller.id()));

        mockMvc.perform(get("/api/listings/search").param("tag", "drinkware"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(createdProduct.id()))
                .andExpect(jsonPath("$[0].ownerId").value(createdSeller.id()));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", createdSeller.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ownerId").value(createdSeller.id()));
    }

    @Test
    void tagSearchIsCaseInsensitiveExactWordAndDistinct() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Mixed Case Ceramics",
                                  "email": "mixed@example.test",
                                  "shopDescription": "Hand-thrown pottery",
                                  "makerCategories": ["CERAMICS", "pottery"]
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Partial Word Shop",
                                  "email": "partial@example.test",
                                  "shopDescription": "Ceramicware shop",
                                  "makerCategories": ["ceramicware"]
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].shopName").value("Mixed Case Ceramics"));

        mockMvc.perform(get("/api/profiles/search").param("tag", "glassblowing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void oneSellerCanOwnMultipleProductsAndUnknownOwnerReturns404() throws Exception {
        SellerProfileResponse seller = createSeller("Multi Shop", "multi@example.test");

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": "Tea Mug",
                                  "description": "Blue mug",
                                  "categoryTags": ["DRINKWARE"],
                                  "ownerId": %d
                                }
                                """.formatted(seller.id())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": "Soup Bowl",
                                  "description": "Deep bowl",
                                  "categoryTags": ["tableware"],
                                  "ownerId": %d
                                }
                                """.formatted(seller.id())))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", seller.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/listings/search").param("tag", "drinkware"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].productName").value("Tea Mug"));

        mockMvc.perform(get("/api/listings/by-owner/999999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": "Orphan Item",
                                  "description": "No owner",
                                  "categoryTags": ["misc"],
                                  "ownerId": 999999
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailReturns409AndPatchSemanticsWorkEndToEnd() throws Exception {
        SellerProfileResponse seller = createSeller("Clay Studio", "clay@example.test");

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Duplicate Studio",
                                  "email": "CLAY@EXAMPLE.TEST",
                                  "shopDescription": "Duplicate",
                                  "makerCategories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/profiles/{id}", seller.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": null
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", seller.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio Renovated"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio Renovated"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.shopDescription").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.makerCategories[0]").value("ceramics"));

        mockMvc.perform(patch("/api/profiles/{id}", seller.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "makerCategories": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.makerCategories").isEmpty())
                .andExpect(jsonPath("$.shopName").value("Clay Studio Renovated"));

        mockMvc.perform(put("/api/profiles/{id}", seller.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio Final",
                                  "email": "final@example.test",
                                  "shopDescription": "Replaced description",
                                  "makerCategories": ["stoneware"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio Final"))
                .andExpect(jsonPath("$.email").value("final@example.test"))
                .andExpect(jsonPath("$.makerCategories[0]").value("stoneware"));
    }

    @Test
    void recordsPersistAcrossApplicationRestart() {
        try (PostgreSQLContainer pg = new PostgreSQLContainer(DockerImageName.parse("postgres:16-alpine"))) {
            pg.start();

            String[] commonArgs = {
                    "--server.port=0",
                    "--spring.datasource.url=" + pg.getJdbcUrl(),
                    "--spring.datasource.username=" + pg.getUsername(),
                    "--spring.datasource.password=" + pg.getPassword(),
                    "--spring.jpa.hibernate.ddl-auto=update"
            };

            Long sellerId;
            Long productId;
            try (ConfigurableApplicationContext firstContext =
                         new SpringApplicationBuilder(IndependentMakersMarketplaceApplication.class)
                                 .run(commonArgs)) {
                SellerProfileService sellerService = firstContext.getBean(SellerProfileService.class);
                ProductService productService = firstContext.getBean(ProductService.class);

                SellerProfileResponse seller = sellerService.create(
                        new edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest(
                                "Clay Studio",
                                "clay@example.test",
                                "Makes ceramic kitchenware",
                                java.util.Set.of("ceramics")
                        ));
                ProductResponse product = productService.create(
                        new edu.sst.independentmakersmarketplace.dto.ProductCreateRequest(
                                "Glazed tea mug",
                                "Handmade blue stoneware mug",
                                java.util.Set.of("drinkware"),
                                seller.id()
                        ));
                sellerId = seller.id();
                productId = product.id();
            }

            try (ConfigurableApplicationContext restartedContext =
                         new SpringApplicationBuilder(IndependentMakersMarketplaceApplication.class)
                                 .run(commonArgs)) {
                SellerProfileService sellerService = restartedContext.getBean(SellerProfileService.class);
                ProductService productService = restartedContext.getBean(ProductService.class);

                SellerProfileResponse reloadedSeller = sellerService.findById(sellerId);
                ProductResponse reloadedProduct = productService.findById(productId);

                assertThat(reloadedSeller.shopName()).isEqualTo("Clay Studio");
                assertThat(reloadedSeller.makerCategories()).containsExactly("ceramics");
                assertThat(reloadedProduct.productName()).isEqualTo("Glazed tea mug");
                assertThat(reloadedProduct.ownerId()).isEqualTo(sellerId);
            }
        }
    }

    private SellerProfileResponse createSeller(String shopName, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "%s",
                                  "email": "%s",
                                  "shopDescription": "Makes ceramic kitchenware",
                                  "makerCategories": ["ceramics"]
                                }
                                """.formatted(shopName, email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(result.getResponse().getContentAsString(), SellerProfileResponse.class);
    }
}
