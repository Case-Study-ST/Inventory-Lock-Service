package com.gsa.inventory.controller;

import com.gsa.inventory.dto.SeatLockRequest;
import com.gsa.inventory.service.SeatLockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seat-lock")
@RequiredArgsConstructor
@Tag(
        name = "Seat Lock API",
        description = "APIs for temporary seat reservation using Redis with TTL"
)
public class SeatLockController {

    private final SeatLockService service;

    @Operation(
            summary = "Reserve seats temporarily",
            description = """
                    Atomically reserves multiple seats for a show.
                    All seats are locked together or none.
                    Lock expires automatically after configured TTL.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Seats reserved successfully"),
            @ApiResponse(responseCode = "400",
                    description = "One or more seats already reserved",
                    content = @Content),
            @ApiResponse(responseCode = "500",
                    description = "Internal server error",
                    content = @Content)
    })
    @PostMapping("/reserve")
    public ResponseEntity<String> reserve(
            @Valid @RequestBody
            @Schema(description = "Seat reservation request")
            SeatLockRequest req) {

        service.reserveSeats(
                req.getShowId(),
                req.getSeatIds(),
                req.getSessionId()
        );

        return ResponseEntity.ok("Seats reserved successfully");
    }

    @Operation(
            summary = "Release reserved seats",
            description = """
                    Releases seat locks owned by the given session.
                    Only seats locked by the same session can be released.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Seats released successfully"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid request",
                    content = @Content)
    })
    @PostMapping("/release")
    public ResponseEntity<String> release(
            @Valid @RequestBody
            @Schema(description = "Seat release request")
            SeatLockRequest req) {

        service.releaseSeats(
                req.getShowId(),
                req.getSeatIds(),
                req.getSessionId()   // IMPORTANT FIX
        );

        return ResponseEntity.ok("Seats released successfully");
    }

    @Operation(
            summary = "Validate seat reservation",
            description = """
                    Checks whether seats are currently locked by the given session.
                    Used before payment confirmation.
                    """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Reservation is valid"),
            @ApiResponse(responseCode = "400",
                    description = "Reservation expired or invalid",
                    content = @Content)
    })
    @PostMapping("/validate")
    public ResponseEntity<String> validate(
            @Valid @RequestBody
            @Schema(description = "Seat validation request")
            SeatLockRequest req) {

        service.validateReservation(
                req.getShowId(),
                req.getSeatIds(),
                req.getSessionId()
        );

        return ResponseEntity.ok("Reservation is valid");
    }
}

