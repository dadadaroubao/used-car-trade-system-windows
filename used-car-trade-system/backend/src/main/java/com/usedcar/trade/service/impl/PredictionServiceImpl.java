package com.usedcar.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.usedcar.trade.dto.PricePredictRequest;
import com.usedcar.trade.entity.Car;
import com.usedcar.trade.entity.CarStatus;
import com.usedcar.trade.entity.PricePrediction;
import com.usedcar.trade.mapper.CarMapper;
import com.usedcar.trade.mapper.PricePredictionMapper;
import com.usedcar.trade.service.PredictionService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PredictionServiceImpl implements PredictionService {

    private final PricePredictionMapper pricePredictionMapper;
    private final CarMapper carMapper;

    @Override
    public Map<String, Object> predict(PricePredictRequest request) {
        List<PricePrediction> brandPredictions = pricePredictionMapper.selectList(new LambdaQueryWrapper<PricePrediction>()
                .eq(PricePrediction::getBrand, request.getBrand())
                .orderByDesc(PricePrediction::getCreatedAt));
        List<Car> comparableCars = findComparableCars(request);

        List<PricePrediction> predictions = brandPredictions.stream()
                .filter(item -> Objects.equals(item.getModel(), request.getModel()))
                .toList();
        if (predictions.isEmpty()) {
            predictions = brandPredictions;
        }

        if (!predictions.isEmpty()) {
            PricePrediction best = predictions.stream()
                    .min(Comparator.comparingInt(item -> matchScore(item, request)))
                    .orElse(predictions.get(0));

            BigDecimal adjustedPrice = adjustPredictedPrice(best, request, comparableCars);
            String basis = Objects.equals(best.getModel(), request.getModel())
                    ? "Spark MLlib 同品牌同车型历史结果 + 配置校正"
                    : "Spark MLlib 同品牌历史结果 + 配置校正";

            return Map.of(
                    "predictedPrice", adjustedPrice,
                    "confidence", best.getConfidenceScore(),
                    "source", best.getSource(),
                    "basis", basis,
                    "peers", predictions.size()
            );
        }

        List<Car> peers = comparableCars.isEmpty()
                ? carMapper.selectList(new LambdaQueryWrapper<Car>()
                .eq(Car::getBrand, request.getBrand())
                .eq(Car::getStatus, CarStatus.ON_SALE))
                : comparableCars;
        BigDecimal average = peers.isEmpty()
                ? BigDecimal.valueOf(120000)
                : peers.stream().map(Car::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(peers.size()), 2, RoundingMode.HALF_UP);

        int yearOffset = Math.max(0, 2026 - request.getRegYear());
        BigDecimal adjusted = average
                .subtract(BigDecimal.valueOf(yearOffset).multiply(BigDecimal.valueOf(4500)))
                .subtract(BigDecimal.valueOf(request.getMileage()).multiply(BigDecimal.valueOf(0.08)))
                .add(configurationAdjustment(request, peers))
                .max(BigDecimal.valueOf(15000))
                .setScale(2, RoundingMode.HALF_UP);

        return Map.of(
                "predictedPrice", adjusted,
                "confidence", BigDecimal.valueOf(0.61),
                "source", "fallback",
                "basis", "品牌/车型均价 + 年限/里程/配置校正",
                "peers", peers.size()
        );
    }

    private List<Car> findComparableCars(PricePredictRequest request) {
        List<Car> exactCars = carMapper.selectList(new LambdaQueryWrapper<Car>()
                .eq(Car::getBrand, request.getBrand())
                .eq(Car::getModel, request.getModel())
                .eq(Car::getStatus, CarStatus.ON_SALE));
        if (!exactCars.isEmpty()) {
            return exactCars;
        }
        return carMapper.selectList(new LambdaQueryWrapper<Car>()
                .eq(Car::getBrand, request.getBrand())
                .eq(Car::getStatus, CarStatus.ON_SALE));
    }

    private int matchScore(PricePrediction item, PricePredictRequest request) {
        int score = 0;
        if (!Objects.equals(item.getModel(), request.getModel())) {
            score += 120;
        }
        score += Math.abs(item.getRegYear() - request.getRegYear()) * 12;
        score += Math.abs(item.getMileage() - request.getMileage()) / 2000;
        return score;
    }

    private BigDecimal adjustPredictedPrice(PricePrediction best, PricePredictRequest request, List<Car> comparableCars) {
        int yearDiff = request.getRegYear() - best.getRegYear();
        int mileageDiff = request.getMileage() - best.getMileage();

        BigDecimal adjusted = best.getPredictedPrice()
                .add(BigDecimal.valueOf(yearDiff).multiply(BigDecimal.valueOf(4500)))
                .subtract(BigDecimal.valueOf(mileageDiff).multiply(BigDecimal.valueOf(0.08)))
                .add(configurationAdjustment(request, comparableCars));

        return adjusted.max(BigDecimal.valueOf(15000)).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal configurationAdjustment(PricePredictRequest request, List<Car> comparableCars) {
        if (!comparableCars.isEmpty()) {
            BigDecimal baseAverage = averagePrice(comparableCars);
            List<Car> configCars = comparableCars.stream()
                    .filter(car -> Objects.equals(car.getGearbox(), request.getGearbox()))
                    .filter(car -> Objects.equals(car.getFuelType(), request.getFuelType()))
                    .toList();
            if (!configCars.isEmpty()) {
                BigDecimal configAverage = averagePrice(configCars);
                return configAverage.subtract(baseAverage).multiply(BigDecimal.valueOf(0.45)).setScale(2, RoundingMode.HALF_UP);
            }
        }

        BigDecimal heuristic = BigDecimal.ZERO;
        if ("自动".equals(request.getGearbox())) {
            heuristic = heuristic.add(BigDecimal.valueOf(1800));
        } else if ("手动".equals(request.getGearbox())) {
            heuristic = heuristic.subtract(BigDecimal.valueOf(1800));
        }

        if ("纯电".equals(request.getFuelType())) {
            heuristic = heuristic.add(BigDecimal.valueOf(9000));
        } else if ("混动".equals(request.getFuelType())) {
            heuristic = heuristic.add(BigDecimal.valueOf(4500));
        } else if ("柴油".equals(request.getFuelType())) {
            heuristic = heuristic.subtract(BigDecimal.valueOf(2500));
        }
        return heuristic;
    }

    private BigDecimal averagePrice(List<Car> cars) {
        return cars.stream()
                .map(Car::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(cars.size()), 2, RoundingMode.HALF_UP);
    }
}
