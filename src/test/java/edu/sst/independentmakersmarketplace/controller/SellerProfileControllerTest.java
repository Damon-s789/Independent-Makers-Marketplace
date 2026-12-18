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

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.exception.BadRequestException;
import edu.sst.independentmakersmarketplace.exception.DuplicateEmailException;
import edu.sst.independentmakersmarketplace.exception.GlobalExceptionHandler;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SellerProfileController.class)
@Import(GlobalExceptionHandler.class)
class SellerProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerProfileService sellerProfileService;

    @Test
    void createReturns201WithResponseDto() throws Exception {
        SellerProfileResponse response = new SellerProfileResponse(
                1L, "Clay Studio", "clay@example.test", "Makes ceramic kitchenware", Set.of("ceramics"));
        when(sellerProfileService.create(any(SellerProfileCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/profiles")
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
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.makerCategories[0]").value("ceramics"));
    }

    @Test
    void createReturns400OnInvalidInput() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "",
                                  "email": "not-an-email"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.shopName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void createReturns409OnDuplicateEmail() throws Exception {
        when(sellerProfileService.create(any(SellerProfileCreateRequest.class)))
                .thenThrow(new DuplicateEmailException("A seller profile with email 'clay@example.test' already exists"));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio",
                                  "email": "clay@example.test",
                                  "shopDescription": "Desc",
                                  "makerCategories": ["ceramics"]
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void findAllReturns200List() throws Exception {
        when(sellerProfileService.findAll()).thenReturn(List.of(
                new SellerProfileResponse(1L, "Clay Studio", "clay@example.test", "Desc", Set.of("ceramics"))
        ));

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].shopName").value("Clay Studio"));
    }

    @Test
    void findByIdReturns404WhenMissing() throws Exception {
        when(sellerProfileService.findById(99L))
                .thenThrow(new ResourceNotFoundException("Seller profile not found with id: 99"));

        mockMvc.perform(get("/api/profiles/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void replaceReturns200() throws Exception {
        SellerProfileResponse updated = new SellerProfileResponse(
                1L, "Clay Studio Updated", "updated@example.test", "New desc", Set.of("pottery"));
        when(sellerProfileService.replace(eq(1L), any(SellerProfileReplaceRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Clay Studio Updated",
                                  "email": "updated@example.test",
                                  "shopDescription": "New desc",
                                  "makerCategories": ["pottery"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio Updated"));
    }

    @Test
    void patchPassesExplicitNullPresenceToServiceAndReturns400() throws Exception {
        when(sellerProfileService.patch(eq(1L), any(SellerProfilePatchRequest.class)))
                .thenThrow(new BadRequestException("shopName must not be null or blank"));

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(sellerProfileService).patch(eq(1L), argThat(req ->
                req.isShopNameProvided() && req.getShopName() == null && !req.isEmailProvided()));
    }

    @Test
    void searchByTagReturnsEmptyArrayWhenNoMatches() throws Exception {
        when(sellerProfileService.searchByTag("glassware")).thenReturn(List.of());

        mockMvc.perform(get("/api/profiles/search").param("tag", "glassware"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }
}
