package com.usedcar.trade.controller;

import com.usedcar.trade.common.ApiResponse;
import com.usedcar.trade.common.PageResult;
import com.usedcar.trade.dto.CarCreateRequest;
import com.usedcar.trade.dto.CarUpdateRequest;
import com.usedcar.trade.entity.CarStatus;
import com.usedcar.trade.security.SecurityUtils;
import com.usedcar.trade.service.CarService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cars")
@RequiredArgsConstructor
public class CarController {

    private final CarService carService;

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> listCars(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer minYear,
            @RequestParam(required = false) Integer maxYear,
            @RequestParam(required = false) Integer maxMileage,
            @RequestParam(required = false) String gearbox,
            @RequestParam(required = false) String fuelType,
            @RequestParam(required = false) CarStatus status) {
        return ApiResponse.success(carService.listCars(
                page, pageSize, keyword, brand, minPrice, maxPrice, minYear, maxYear, maxMileage,
                gearbox, fuelType, status, SecurityUtils.getCurrentUserIdOrNull()));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/mine")
    public ApiResponse<List<Map<String, Object>>> mine() {
        return ApiResponse.success(carService.listMyCars(SecurityUtils.getCurrentUserId()));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/favorites")
    public ApiResponse<List<Map<String, Object>>> favorites() {
        return ApiResponse.success(carService.listFavorites(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.success(carService.getCarDetail(id, SecurityUtils.getCurrentUserIdOrNull()));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody CarCreateRequest request) {
        return ApiResponse.success("创建成功", carService.createCar(request, SecurityUtils.getCurrentUserId()));
    }

    @PreAuthorize("isAuthenticated()")
    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable Long id, @Valid @RequestBody CarUpdateRequest request) {
        return ApiResponse.success("更新成功", carService.updateCar(id, request, SecurityUtils.getCurrentUserId()));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/buy")
    public ApiResponse<Map<String, Object>> buy(@PathVariable Long id) {
        return ApiResponse.success("购买成功", carService.buyCar(id, SecurityUtils.getCurrentUserId()));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/favorite")
    public ApiResponse<Map<String, Object>> toggleFavorite(@PathVariable Long id) {
        return ApiResponse.success(carService.toggleFavorite(id, SecurityUtils.getCurrentUserId()));
    }
}
