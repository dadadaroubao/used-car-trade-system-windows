package com.usedcar.trade.controller;

import com.usedcar.trade.common.ApiResponse;
import com.usedcar.trade.dto.InquiryCreateRequest;
import com.usedcar.trade.security.SecurityUtils;
import com.usedcar.trade.service.OrderService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class InquiryController {

    private final OrderService orderService;

    @PostMapping("/inquiry")
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody InquiryCreateRequest request) {
        return ApiResponse.success(orderService.createInquiry(request, SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/mine")
    public ApiResponse<Map<String, Object>> mine() {
        return ApiResponse.success(orderService.listMine(SecurityUtils.getCurrentUserId()));
    }
}
