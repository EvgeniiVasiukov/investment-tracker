package com.investmenttracker.controller;

import com.investmenttracker.dto.ErrorResponse;
import com.investmenttracker.dto.PriceDto;
import com.investmenttracker.service.PriceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/prices")
@Tag(
        name = "Market Prices",
        description = "Operations for retrieving market prices"
)
public class PriceController {
    private final PriceService priceService;

    public PriceController(PriceService priceService) {
        this.priceService = priceService;
    }

    @GetMapping("/{ticker}")
    @Operation(
            summary = "Get market price",
            description = "Retrieves the current market price for the specified ticker"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Market pricensuccessfully received",
                    content = @Content(
                            mediaType = "applicsation/json",
                            schema = @Schema(implementation = PriceDto.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Requested market data not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "503",
                    description = "Market data provider failure",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    public PriceDto getPrice(
            @PathVariable("ticker")
            @Parameter(
                    description = "Financial instrument ticker symbol",
                    example = "AAPL",
                    required = true
            ) String ticker) {
        return priceService.getPrice(ticker);
    }
}
