package com.usedcar.trade.service;

import com.usedcar.trade.common.PageResult;
import com.usedcar.trade.dto.CarCreateRequest;
import com.usedcar.trade.dto.CarUpdateRequest;
import com.usedcar.trade.entity.CarStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface CarService {
    PageResult<Map<String, Object>> listCars(int page, int pageSize, String keyword, String brand, BigDecimal minPrice,
                                             BigDecimal maxPrice, Integer minYear, Integer maxYear, Integer maxMileage,
                                             String gearbox, String fuelType, CarStatus status, Long currentUserId);

    Map<String, Object> getCarDetail(Long carId, Long currentUserId);

    Map<String, Object> createCar(CarCreateRequest request, Long currentUserId);

    Map<String, Object> updateCar(Long carId, CarUpdateRequest request, Long currentUserId);

    Map<String, Object> buyCar(Long carId, Long currentUserId);

    List<Map<String, Object>> listMyCars(Long currentUserId);

    Map<String, Object> toggleFavorite(Long carId, Long currentUserId);

    List<Map<String, Object>> listFavorites(Long currentUserId);
}
