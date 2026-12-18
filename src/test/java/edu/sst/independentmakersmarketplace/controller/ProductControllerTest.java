package edu.sst.independentmakersmarketplace.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.exception.BadRequestException;
import edu.sst.independentmakersmarketplace.exception.GlobalExceptionHandler;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.service.ProductService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void createReturns201WithOwnerId() throws Exception {
        ProductResponse response = new ProductResponse(
                10L, "Glazed tea mug", "Handmade blue stoneware mug", Set.of("drinkware"), 1L);
        when(productService.create(any(ProductCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": "Glazed tea mug",
                                  "description": "Handmade blue stoneware mug",
                                  "categoryTags": ["drinkware"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.productName").value("Glazed tea mug"))
                .andExpect(jsonPath("$.ownerId").value(1))
                .andExpect(jsonPath("$.categoryTags[0]").value("drinkware"));
    }

    @Test
    void createReturns400WhenOwnerIdMissingOrInvalid() throws Exception {
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": "",
                                  "ownerId": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.productName").exists())
                .andExpect(jsonPath("$.fieldErrors.ownerId").exists());
    }

    @Test
    void createReturns404WhenOwnerDoesNotExist() throws Exception {
        when(productService.create(any(ProductCreateRequest.class)))
                .thenThrow(new ResourceNotFoundException("Seller profile not found with id: 999"));

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": "Glazed tea mug",
                                  "description": "Handmade mug",
                                  "categoryTags": ["drinkware"],
                                  "ownerId": 999
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void findAllReturns200List() throws Exception {
        when(productService.findAll()).thenReturn(List.of(
                new ProductResponse(10L, "Glazed tea mug", "Desc", Set.of("drinkware"), 1L)
        ));

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].ownerId").value(1));
    }

    @Test
    void findByIdReturns404WhenMissing() throws Exception {
        when(productService.findById(55L))
                .thenThrow(new ResourceNotFoundException("Product not found with id: 55"));

        mockMvc.perform(get("/api/listings/55"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void replaceReturns200() throws Exception {
        ProductResponse updated = new ProductResponse(
                10L, "Stoneware Bowl", "Matte finish", Set.of("tableware"), 2L);
        when(productService.replace(eq(10L), any(ProductReplaceRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": "Stoneware Bowl",
                                  "description": "Matte finish",
                                  "categoryTags": ["tableware"],
                                  "ownerId": 2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(2));
    }

    @Test
    void patchHandlesEmptyCollectionAndOmittedFields() throws Exception {
        ProductResponse patched = new ProductResponse(
                10L, "Glazed tea mug", "Handmade blue stoneware mug", Set.of(), 1L);
        when(productService.patch(eq(10L), any(ProductPatchRequest.class))).thenReturn(patched);

        mockMvc.perform(patch("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryTags": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryTags").isEmpty());

        verify(productService).patch(eq(10L), argThat(req ->
                req.isCategoryTagsProvided()
                        && req.getCategoryTags() != null
                        && req.getCategoryTags().isEmpty()
                        && !req.isProductNameProvided()
                        && !req.isOwnerIdProvided()));
    }

    @Test
    void patchReturns400OnExplicitNullForRequiredField() throws Exception {
        when(productService.patch(eq(10L), any(ProductPatchRequest.class)))
                .thenThrow(new BadRequestException("productName must not be null or blank"));

        mockMvc.perform(patch("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productName": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void findByOwnerIdReturns404ForUnknownOwner() throws Exception {
        when(productService.findByOwnerId(888L))
                .thenThrow(new ResourceNotFoundException("Seller profile not found with id: 888"));

        mockMvc.perform(get("/api/listings/by-owner/888"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void searchByTagReturns200EmptyListWhenNoMatch() throws Exception {
        when(productService.searchByTag("ceramicware")).thenReturn(List.of());

        mockMvc.perform(get("/api/listings/search").param("tag", "ceramicware"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }
}
