package com.usedcar.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.usedcar.trade.common.BusinessException;
import com.usedcar.trade.dto.CarReviewRequest;
import com.usedcar.trade.entity.AuditLog;
import com.usedcar.trade.entity.Car;
import com.usedcar.trade.entity.CarStatus;
import com.usedcar.trade.entity.User;
import com.usedcar.trade.mapper.AuditLogMapper;
import com.usedcar.trade.mapper.CarMapper;
import com.usedcar.trade.mapper.UserMapper;
import com.usedcar.trade.service.AdminService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final CarMapper carMapper;
    private final AuditLogMapper auditLogMapper;
    private final UserMapper userMapper;

    @Override
    public List<Map<String, Object>> listPendingCars() {
        List<Car> cars = carMapper.selectList(new LambdaQueryWrapper<Car>()
                .eq(Car::getStatus, CarStatus.PENDING)
                .orderByAsc(Car::getCreatedAt));
        if (cars.isEmpty()) {
            return List.of();
        }

        Map<Long, User> sellerMap = userMapper.selectBatchIds(cars.stream().map(Car::getSellerId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(User::getId, item -> item));

        return cars.stream().map(car -> Map.of(
                "id", car.getId(),
                "title", car.getTitle(),
                "brand", car.getBrand(),
                "model", car.getModel(),
                "price", car.getPrice(),
                "createdAt", car.getCreatedAt(),
                "coverImage", car.getCoverImage(),
                "seller", Map.of(
                        "id", sellerMap.get(car.getSellerId()).getId(),
                        "nickname", sellerMap.get(car.getSellerId()).getNickname(),
                        "phone", sellerMap.get(car.getSellerId()).getPhone()
                )
        )).toList();
    }

    @Override
    @Transactional
    public Map<String, Object> reviewCar(Long carId, CarReviewRequest request, Long currentUserId) {
        Car car = carMapper.selectById(carId);
        if (car == null) {
            throw new BusinessException("车辆不存在");
        }
        if (car.getStatus() != CarStatus.PENDING) {
            throw new BusinessException("当前车辆不在待审核状态");
        }

        car.setStatus(request.isApproved() ? CarStatus.ON_SALE : CarStatus.REJECTED);
        car.setUpdatedAt(LocalDateTime.now());
        carMapper.updateById(car);

        AuditLog auditLog = new AuditLog();
        auditLog.setCarId(carId);
        auditLog.setAdminId(currentUserId);
        auditLog.setAction(request.isApproved() ? "APPROVE" : "REJECT");
        auditLog.setComment(request.getComment());
        auditLog.setCreatedAt(LocalDateTime.now());
        auditLogMapper.insert(auditLog);

        return Map.of("id", car.getId(), "status", car.getStatus().name());
    }
}
