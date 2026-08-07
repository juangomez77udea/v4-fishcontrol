package com.jcgj.fishControl.msvc_pond_register.controller;

import com.jcgj.fishControl.msvc_pond_register.dto.PondRegisterResponseDto;
import com.jcgj.fishControl.msvc_pond_register.entity.ProductionStage;
import com.jcgj.fishControl.msvc_pond_register.exception.*;
import com.jcgj.fishControl.msvc_pond_register.service.PondRegisterService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PondRegisterController.class)
class PondRegisterControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PondRegisterService pondRegisterService;

    private final PondRegisterResponseDto sampleResponse = PondRegisterResponseDto.builder()
            .id(1L)
            .pondId(2L)
            .stage(ProductionStage.ALEVINAJE)
            .date(LocalDate.of(2024, 5, 14))
            .mortality(3)
            .foodSuppliedGrams(1500.0)
            .build();

    @Test
    @WithMockUser
    void POST_createRegister_201() throws Exception {
        String body = """
                {
                    "pondId": 2,
                    "date": "2024-05-14",
                    "mortality": 3,
                    "foodSuppliedGrams": 1500.0
                }
                """;

        when(pondRegisterService.createDailyRegister(any())).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/pond-registers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.pondId").value(2))
                .andExpect(jsonPath("$.stage").value("ALEVINAJE"))
                .andExpect(jsonPath("$.mortality").value(3))
                .andExpect(jsonPath("$.foodSuppliedGrams").value(1500.0));
    }

    @Test
    @WithMockUser
    void POST_futureDate_400() throws Exception {
        String body = """
                {
                    "pondId": 2,
                    "date": "2099-01-01",
                    "mortality": 3,
                    "foodSuppliedGrams": 1500.0
                }
                """;

        mockMvc.perform(post("/api/pond-registers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void POST_negativeMortality_400() throws Exception {
        String body = """
                {
                    "pondId": 2,
                    "date": "2024-05-14",
                    "mortality": -1,
                    "foodSuppliedGrams": 1500.0
                }
                """;

        mockMvc.perform(post("/api/pond-registers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void POST_pondEmpty_422() throws Exception {
        String body = """
                {
                    "pondId": 2,
                    "date": "2024-05-14",
                    "mortality": 3,
                    "foodSuppliedGrams": 1500.0
                }
                """;

        when(pondRegisterService.createDailyRegister(any()))
                .thenThrow(new PondEmptyException("El estanque no tiene un lote activo asignado"));

        mockMvc.perform(post("/api/pond-registers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @WithMockUser
    void POST_pondsDown_503() throws Exception {
        String body = """
                {
                    "pondId": 2,
                    "date": "2024-05-14",
                    "mortality": 3,
                    "foodSuppliedGrams": 1500.0
                }
                """;

        when(pondRegisterService.createDailyRegister(any()))
                .thenThrow(new PondsServiceUnavailableException("No se pudo comunicar con el servicio de estanques"));

        mockMvc.perform(post("/api/pond-registers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    @WithMockUser
    void PATCH_weight_200() throws Exception {
        PondRegisterResponseDto withWeight = PondRegisterResponseDto.builder()
                .id(1L)
                .pondId(2L)
                .stage(ProductionStage.ALEVINAJE)
                .date(LocalDate.of(2024, 5, 14))
                .mortality(3)
                .foodSuppliedGrams(1500.0)
                .averageWeightGrams(85.5)
                .calculatedBiomassKg(34.2)
                .build();

        String body = """
                {
                    "averageWeightGrams": 85.5
                }
                """;

        when(pondRegisterService.updateWeight(eq(1L), any())).thenReturn(withWeight);

        mockMvc.perform(patch("/api/pond-registers/1/weight")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageWeightGrams").value(85.5))
                .andExpect(jsonPath("$.calculatedBiomassKg").value(34.2));
    }

    @Test
    @WithMockUser
    void PATCH_weight_zeroAnimals_422() throws Exception {
        String body = """
                {
                    "averageWeightGrams": 85.5
                }
                """;

        when(pondRegisterService.updateWeight(eq(1L), any()))
                .thenThrow(new NoBiomassCalculationException(
                        "No se puede calcular la biomasa: el estanque no tiene animales activos"));

        mockMvc.perform(patch("/api/pond-registers/1/weight")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @WithMockUser
    void GET_byId_200() throws Exception {
        when(pondRegisterService.getRegisterById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/pond-registers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser
    void GET_byId_404() throws Exception {
        when(pondRegisterService.getRegisterById(999L))
                .thenThrow(new PondRegisterNotFoundException("Registro no encontrado con ID: 999"));

        mockMvc.perform(get("/api/pond-registers/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser
    void GET_list_missingPondId_400() throws Exception {
        mockMvc.perform(get("/api/pond-registers"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void GET_list_invalidRange_400() throws Exception {
        when(pondRegisterService.getRegistersByPond(eq(1L), any(), any()))
                .thenThrow(new InvalidDateRangeException(
                        "La fecha de inicio no puede ser posterior a la fecha de fin"));

        mockMvc.perform(get("/api/pond-registers")
                        .param("pondId", "1")
                        .param("from", "2024-06-01")
                        .param("to", "2024-05-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void DELETE_204() throws Exception {
        mockMvc.perform(delete("/api/pond-registers/1")
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    void DELETE_404() throws Exception {
        doThrow(new PondRegisterNotFoundException("Registro no encontrado con ID: 999"))
                .when(pondRegisterService).deleteRegister(999L);

        mockMvc.perform(delete("/api/pond-registers/999")
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void noToken_401() throws Exception {
        mockMvc.perform(get("/api/pond-registers/1"))
                .andExpect(status().isUnauthorized());
    }
}
