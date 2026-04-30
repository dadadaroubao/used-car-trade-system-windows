package com.usedcar.trade.service;

import com.usedcar.trade.dto.CarReviewRequest;
import java.util.List;
import java.util.Map;

public interface AdminService {
    List<Map<String, Object>> listPendingCars();

    Map<String, Object> reviewCar(Long carId, CarReviewRequest request, Long currentUserId);
}
