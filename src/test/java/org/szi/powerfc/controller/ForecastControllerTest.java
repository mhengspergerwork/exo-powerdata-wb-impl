package org.szi.powerfc.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.szi.powerfc.dto.DataQuality;
import org.szi.powerfc.dto.ForecastDataPoint;
import org.szi.powerfc.dto.RetrievalForecastResponse;
import org.szi.powerfc.dto.IngestionResponse;
import org.szi.powerfc.service.ForecastIngestionService;
import org.szi.powerfc.service.ForecastRetrievalService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ForecastController.class)
@TestPropertySource(properties = {"app.data.dir=./test-data"})
public class ForecastControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ForecastIngestionService ingestionService;
    
    @MockitoBean
    private ForecastRetrievalService retrievalService;

    @TempDir
    Path tempDir;

    private ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws IOException {
        File cobDir = new File(tempDir.toFile(), "cob_total/20250325");
        cobDir.mkdirs();
        
        Map<String, Object> isolaEngines = new java.util.HashMap<>();
        isolaEngines.put("2025-03-25T00:00:00Z", 90.5);
        isolaEngines.put("2025-03-25T01:00:00Z", null);
        isolaEngines.put("2025-03-25T02:00:00Z", 91.2);
        
        List<Map<String, Object>> testData = List.of(
            Map.of(
                "asset", "Isola",
                "engines_all", isolaEngines
            ),
            Map.of(
                "asset", "Nendaz", 
                "engines_all", Map.of(
                    "2025-03-25T00:00:00Z", 13.2,
                    "2025-03-25T01:00:00Z", 13.4
                )
            )
        );
        
        File providerFile = new File(cobDir, "provider-A.json");
        objectMapper.writeValue(providerFile, testData);
    }

    @Test
    void testIngestForecastDataSuccess() throws Exception {
        IngestionResponse mockResponse = new IngestionResponse(5, 2, 0);
        when(ingestionService.ingestForecastData("20250325", "provider-A"))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/forecast/20250325")
                .param("provider", "provider-A"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.inserts").value(5))
                .andExpect(jsonPath("$.updates").value(2))
                .andExpect(jsonPath("$.deletes").value(0));
    }

    @Test
    void testIngestForecastDataFileNotFound() throws Exception {
        when(ingestionService.ingestForecastData(anyString(), anyString()))
                .thenThrow(new IOException("File not found"));

        mockMvc.perform(post("/forecast/20250326")
                .param("provider", "provider-X"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testIngestForecastDataInternalError() throws Exception {
        when(ingestionService.ingestForecastData(anyString(), anyString()))
                .thenThrow(new RuntimeException("Database error"));

        mockMvc.perform(post("/forecast/20250325")
                .param("provider", "provider-A"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void testMissingProviderParameter() throws Exception {
        mockMvc.perform(post("/forecast/20250325"))
                .andExpect(status().isBadRequest());
    }
    
    @Test
    void testGetForecastDataWithSpecificProvider() throws Exception {
        ZonedDateTime start = ZonedDateTime.parse("2025-03-25T00:00:00Z");
        ZonedDateTime end = ZonedDateTime.parse("2025-03-25T03:00:00Z");
        
        List<ForecastDataPoint> mockData = List.of(
            new ForecastDataPoint(ZonedDateTime.parse("2025-03-25T00:00:00Z"), 90.5, DataQuality.ORIGINAL),
            new ForecastDataPoint(ZonedDateTime.parse("2025-03-25T01:00:00Z"), 90.5, DataQuality.IMPUTED),
            new ForecastDataPoint(ZonedDateTime.parse("2025-03-25T02:00:00Z"), 91.2, DataQuality.ORIGINAL)
        );
        
        RetrievalForecastResponse mockResponse = new RetrievalForecastResponse("Isola", "20250325", "provider-A", mockData);
        
        when(retrievalService.getForecastData(eq("20250325"), eq("Isola"), any(ZonedDateTime.class), any(ZonedDateTime.class), eq("provider-A")))
                .thenReturn(mockResponse);
        
        mockMvc.perform(get("/forecast/20250325")
                .param("asset", "Isola")
                .param("start_datetime", "2025-03-25T00:00:00Z")
                .param("end_datetime", "2025-03-25T03:00:00Z")
                .param("provider", "provider-A"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.asset").value("Isola"))
                .andExpect(jsonPath("$.cob").value("20250325"))
                .andExpect(jsonPath("$.provider").value("provider-A"))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].powerMw").value(90.5))
                .andExpect(jsonPath("$.data[0].dataQuality").value("ORIGINAL"))
                .andExpect(jsonPath("$.data[1].dataQuality").value("IMPUTED"));
    }
    
    @Test
    void testGetForecastDataWithHierarchy() throws Exception {
        List<ForecastDataPoint> mockData = List.of(
            new ForecastDataPoint(ZonedDateTime.parse("2025-03-25T00:00:00Z"), 90.5, DataQuality.ORIGINAL),
            new ForecastDataPoint(ZonedDateTime.parse("2025-03-25T01:00:00Z"), 13.2, DataQuality.ORIGINAL)
        );
        
        RetrievalForecastResponse mockResponse = new RetrievalForecastResponse("Nendaz", "20250325", "hierarchy", mockData);
        
        when(retrievalService.getForecastData(eq("20250325"), eq("Nendaz"), any(ZonedDateTime.class), any(ZonedDateTime.class), isNull()))
                .thenReturn(mockResponse);
        
        mockMvc.perform(get("/forecast/20250325")
                .param("asset", "Nendaz")
                .param("start_datetime", "2025-03-25T00:00:00Z")
                .param("end_datetime", "2025-03-25T02:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.asset").value("Nendaz"))
                .andExpect(jsonPath("$.provider").value("hierarchy"))
                .andExpect(jsonPath("$.data.length()").value(2));
    }
    
    @Test
    void testGetForecastDataAssetNotFound() throws Exception {
        when(retrievalService.getForecastData(anyString(), anyString(), any(ZonedDateTime.class), any(ZonedDateTime.class), isNull()))
                .thenThrow(new IllegalArgumentException("Asset not found"));
        
        mockMvc.perform(get("/forecast/20250325")
                .param("asset", "NonExistent")
                .param("start_datetime", "2025-03-25T00:00:00Z")
                .param("end_datetime", "2025-03-25T02:00:00Z"))
                .andExpect(status().isBadRequest());
    }
    
    @Test
    void testGetForecastDataMissingRequiredParams() throws Exception {
        mockMvc.perform(get("/forecast/20250325")
                .param("asset", "Isola"))
                .andExpect(status().isBadRequest());
    }
}