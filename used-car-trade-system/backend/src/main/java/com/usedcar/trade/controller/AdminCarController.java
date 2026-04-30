package com.usedcar.trade.controller;

import com.usedcar.trade.common.ApiResponse;
import com.usedcar.trade.dto.CarReviewRequest;
import com.usedcar.trade.security.SecurityUtils;
import com.usedcar.trade.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/cars")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCarController {

    private final AdminService adminService;

    @GetMapping("/pending")
    public ApiResponse<List<Map<String, Object>>> pending() {
        return ApiResponse.success(adminService.listPendingCars());
    }

    @PostMapping("/{id}/review")
    public ApiResponse<Map<String, Object>> review(@PathVariable Long id, @Valid @RequestBody CarReviewRequest request) {
        return ApiResponse.success(adminService.reviewCar(id, request, SecurityUtils.getCurrentUserId()));
    }
}
