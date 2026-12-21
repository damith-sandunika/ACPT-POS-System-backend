package lk.acpt.pos.service;

import lk.acpt.pos.dto.request.CashMovementRequest;
import lk.acpt.pos.dto.request.ShiftCloseRequest;
import lk.acpt.pos.dto.request.ShiftOpenRequest;
import lk.acpt.pos.dto.response.ShiftResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ShiftService {

    Optional<ShiftResponse> getCurrentShift();

    ShiftResponse openShift(ShiftOpenRequest request);

    ShiftResponse addCashMovement(Long shiftId, CashMovementRequest request);

    ShiftResponse closeShift(Long shiftId, ShiftCloseRequest request);

    List<ShiftResponse> findAll(LocalDate from, LocalDate to, Long userId);

    ShiftResponse findById(Long id);
}
