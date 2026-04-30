package com.usedcar.trade.controller;

import com.usedcar.trade.common.ApiResponse;
import com.usedcar.trade.security.SecurityUtils;
import com.usedcar.trade.service.RecommendationService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/me")
    public ApiResponse<List<Map<String, Object>>> mine() {
        return ApiResponse.success(recommendationService.listRecommendations(SecurityUtils.getCurrentUserId()));
    }
}
