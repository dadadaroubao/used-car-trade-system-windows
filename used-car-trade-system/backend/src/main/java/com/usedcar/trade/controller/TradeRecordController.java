package com.usedcar.trade.controller;

import com.usedcar.trade.common.ApiResponse;
import com.usedcar.trade.common.PageResult;
import com.usedcar.trade.security.SecurityUtils;
import com.usedcar.trade.service.TradeRecordService;
import java.time.LocalDate;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TradeRecordController {

    private final TradeRecordService tradeRecordService;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/api/cars/trade-records")
    public ApiResponse<PageResult<Map<String, Object>>> mine(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(tradeRecordService.listMine(SecurityUtils.getCurrentUserId(), page, pageSize));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/api/admin/trade-records")
    public ApiResponse<PageResult<Map<String, Object>>> admin(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String buyerKeyword,
            @RequestParam(required = false) String sellerKeyword,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(tradeRecordService.listAdmin(
                page, pageSize, buyerKeyword, sellerKeyword, brand, startDate, endDate));
    }
}
