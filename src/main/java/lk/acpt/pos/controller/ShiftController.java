package lk.acpt.pos.controller;

import jakarta.validation.Valid;
import lk.acpt.pos.dto.request.CashMovementRequest;
import lk.acpt.pos.dto.request.ShiftCloseRequest;
import lk.acpt.pos.dto.request.ShiftOpenRequest;
import lk.acpt.pos.dto.response.ShiftResponse;
import lk.acpt.pos.service.ShiftService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftService shiftService;

    @GetMapping("/current")
    public ResponseEntity<ShiftResponse> getCurrentShift() {
        return shiftService.getCurrentShift()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/open")
    public ResponseEntity<ShiftResponse> openShift(@Valid @RequestBody ShiftOpenRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.openShift(request));
    }

    @PostMapping("/{id}/cash-movement")
    public ResponseEntity<ShiftResponse> addCashMovement(
            @PathVariable Long id,
            @Valid @RequestBody CashMovementRequest request
    ) {
        return ResponseEntity.ok(shiftService.addCashMovement(id, request));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<ShiftResponse> closeShift(
            @PathVariable Long id,
            @Valid @RequestBody ShiftCloseRequest request
    ) {
        return ResponseEntity.ok(shiftService.closeShift(id, request));
    }

    @GetMapping
    public ResponseEntity<List<ShiftResponse>> findAll(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long userId
    ) {
        return ResponseEntity.ok(shiftService.findAll(from, to, userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ShiftResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(shiftService.findById(id));
    }
}
