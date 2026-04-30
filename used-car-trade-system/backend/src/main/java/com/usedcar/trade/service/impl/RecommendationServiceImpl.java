package com.usedcar.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.usedcar.trade.entity.BrowseLog;
import com.usedcar.trade.entity.Car;
import com.usedcar.trade.entity.CarStatus;
import com.usedcar.trade.mapper.BrowseLogMapper;
import com.usedcar.trade.mapper.CarMapper;
import com.usedcar.trade.service.RecommendationService;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    private final BrowseLogMapper browseLogMapper;
    private final CarMapper carMapper;

    @Override
    public List<Map<String, Object>> listRecommendations(Long currentUserId) {
        List<BrowseLog> logs = browseLogMapper.selectList(new LambdaQueryWrapper<BrowseLog>()
                .eq(BrowseLog::getUserId, currentUserId)
                .orderByDesc(BrowseLog::getCreatedAt)
                .last("limit 20"));
        Set<Long> viewedIds = new HashSet<>(logs.stream().map(BrowseLog::getCarId).toList());
        List<Car> viewedCars = viewedIds.isEmpty() ? List.of() : carMapper.selectBatchIds(viewedIds);
        String preferredBrand = viewedCars.stream()
                .collect(Collectors.groupingBy(Car::getBrand, Collectors.counting()))
                .entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);

        LambdaQueryWrapper<Car> wrapper = new LambdaQueryWrapper<Car>().eq(Car::getStatus, CarStatus.ON_SALE);
        if (preferredBrand != null) {
            wrapper.eq(Car::getBrand, preferredBrand);
        }

        List<Car> candidates = carMapper.selectList(wrapper.orderByDesc(Car::getCreatedAt).last("limit 6"));
        if (candidates.size() < 6) {
            candidates = carMapper.selectList(new LambdaQueryWrapper<Car>()
                    .eq(Car::getStatus, CarStatus.ON_SALE)
                    .orderByDesc(Car::getCreatedAt)
                    .last("limit 6"));
        }

        return candidates.stream()
                .filter(car -> !viewedIds.contains(car.getId()))
                .sorted(Comparator.comparing(Car::getCreatedAt).reversed())
                .limit(6)
                .map(car -> Map.<String, Object>of(
                        "id", car.getId(),
                        "title", car.getTitle(),
                        "brand", car.getBrand(),
                        "price", car.getPrice(),
                        "coverImage", car.getCoverImage(),
                        "reason", preferredBrand == null ? "最新上架车源" : "基于你偏好的品牌推荐"
                ))
                .toList();
    }
}
