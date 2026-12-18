package org.szi.powerfc.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.szi.powerfc.dto.RetrievalForecastResponse;
import org.szi.powerfc.dto.IngestionResponse;
import org.szi.powerfc.service.ForecastIngestionService;
import org.szi.powerfc.service.ForecastRetrievalService;

import java.io.IOException;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/forecast")
@Tag(name = "Forecast Controller", description = "API endpoints for managing power forecast data")
public class ForecastController {
    
    @Autowired
    private ForecastIngestionService ingestionService;
    
    @Autowired
    private ForecastRetrievalService retrievalService;
    
    @PostMapping("/{cob}")
    @Operation(summary = "Ingest forecast data", 
               description = "Ingests forecast data for a specific close of business date and provider")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully ingested forecast data",
                    content = @Content(mediaType = "application/json", 
                                     schema = @Schema(implementation = IngestionResponse.class))),
        @ApiResponse(responseCode = "400", description = "Bad request - invalid parameters or file format"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<IngestionResponse> ingestForecastData(
            @Parameter(description = "Close of business date (e.g., 20250325)", required = true)
            @PathVariable String cob,
            @Parameter(description = "Provider name (e.g., provider-A)", required = true)
            @RequestParam String provider) {
        
        try {
            IngestionResponse response = ingestionService.ingestForecastData(cob, provider);
            return ResponseEntity.ok(response);
        } catch (IOException | IllegalArgumentException | DateTimeParseException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
    
    @GetMapping("/{cob}")
    @Operation(summary = "Retrieve forecast data", 
               description = "Retrieves forecast data for a specific asset within a date range")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved forecast data",
                    content = @Content(mediaType = "application/json", 
                                     schema = @Schema(implementation = RetrievalForecastResponse.class))),
        @ApiResponse(responseCode = "400", description = "Bad request - invalid parameters or date format"),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<RetrievalForecastResponse> getForecastData(
            @Parameter(description = "Close of business date (e.g., 20250325)", required = true)
            @PathVariable String cob,
            @Parameter(description = "Asset identifier (e.g Nendaz)", required = true)
            @RequestParam String asset,
            @Parameter(description = "Start date and time in ISO format (e.g. 2025-03-27T00:00:00Z)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime start_datetime,
            @Parameter(description = "End date and time in ISO format (e.g. 2025-03-28T00:00:00Z)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime end_datetime,
            @Parameter(description = "Optional provider filter")
            @RequestParam(required = false) String provider) {
        
        try {
            RetrievalForecastResponse response = retrievalService.getForecastData(cob, asset, start_datetime, end_datetime, provider);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}