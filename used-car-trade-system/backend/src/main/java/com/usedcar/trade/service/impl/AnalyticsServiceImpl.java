package com.usedcar.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.usedcar.trade.entity.AnalyticsBrandDistribution;
import com.usedcar.trade.entity.AnalyticsMileageScatter;
import com.usedcar.trade.entity.AnalyticsPriceBucket;
import com.usedcar.trade.entity.AnalyticsYearTrend;
import com.usedcar.trade.entity.Car;
import com.usedcar.trade.entity.CarStatus;
import com.usedcar.trade.entity.InquiryOrder;
import com.usedcar.trade.entity.User;
import com.usedcar.trade.mapper.AnalyticsBrandDistributionMapper;
import com.usedcar.trade.mapper.AnalyticsMileageScatterMapper;
import com.usedcar.trade.mapper.AnalyticsPriceBucketMapper;
import com.usedcar.trade.mapper.AnalyticsYearTrendMapper;
import com.usedcar.trade.mapper.CarMapper;
import com.usedcar.trade.mapper.InquiryOrderMapper;
import com.usedcar.trade.mapper.UserMapper;
import com.usedcar.trade.service.AnalyticsService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private final AnalyticsBrandDistributionMapper analyticsBrandDistributionMapper;
    private final AnalyticsPriceBucketMapper analyticsPriceBucketMapper;
    private final AnalyticsYearTrendMapper analyticsYearTrendMapper;
    private final AnalyticsMileageScatterMapper analyticsMileageScatterMapper;
    private final CarMapper carMapper;
    private final UserMapper userMapper;
    private final InquiryOrderMapper inquiryOrderMapper;

    @Override
    public Map<String, Object> dashboard() {
        List<Car> saleCars = carMapper.selectList(new LambdaQueryWrapper<Car>()
                .eq(Car::getStatus, CarStatus.ON_SALE));
        List<User> users = userMapper.selectList(null);
        List<InquiryOrder> orders = inquiryOrderMapper.selectList(null);

        return Map.of(
                "overview", buildOverview(saleCars, users.size(), orders.size()),
                "brandDistribution", readBrandDistribution(saleCars),
                "priceDistribution", readPriceDistribution(saleCars),
                "yearTrend", readYearTrend(saleCars),
                "mileageScatter", readMileageScatter(saleCars),
                "cityDistribution", buildCityDistribution(saleCars),
                "fuelDistribution", buildFuelDistribution(saleCars),
                "gearboxDistribution", buildGearboxDistribution(saleCars),
                "brandPriceRanking", buildBrandPriceRanking(saleCars)
        );
    }

    private Map<String, Object> buildOverview(List<Car> saleCars, int userCount, int orderCount) {
        BigDecimal avgPrice = averagePrice(
                saleCars.stream().map(Car::getPrice).filter(Objects::nonNull).toList()
        );
        double avgMileage = saleCars.stream()
                .map(Car::getMileage)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0);

        String topBrand = saleCars.stream()
                .collect(Collectors.groupingBy(
                        car -> defaultLabel(car.getBrand(), "未标注品牌"),
                        Collectors.counting()
                ))
                .entrySet()
                .stream()
                .max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry::getKey))
                .map(Map.Entry::getKey)
                .orElse("--");

        String topCity = saleCars.stream()
                .collect(Collectors.groupingBy(
                        car -> defaultLabel(car.getCity(), "未知城市"),
                        Collectors.counting()
                ))
                .entrySet()
                .stream()
                .max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry::getKey))
                .map(Map.Entry::getKey)
                .orElse("--");

        return Map.of(
                "carCount", saleCars.size(),
                "userCount", userCount,
                "orderCount", orderCount,
                "avgPrice", avgPrice,
                "avgMileage", Math.round(avgMileage),
                "topBrand", topBrand,
                "topCity", topCity
        );
    }

    private List<Map<String, Object>> readBrandDistribution(List<Car> fallbackCars) {
        AnalyticsBrandDistribution latest = analyticsBrandDistributionMapper.selectOne(
                new LambdaQueryWrapper<AnalyticsBrandDistribution>()
                        .orderByDesc(AnalyticsBrandDistribution::getCreatedAt)
                        .orderByDesc(AnalyticsBrandDistribution::getBatchNo)
                        .last("limit 1"));
        if (latest != null) {
            return analyticsBrandDistributionMapper.selectList(new LambdaQueryWrapper<AnalyticsBrandDistribution>()
                            .eq(AnalyticsBrandDistribution::getBatchNo, latest.getBatchNo())
                            .orderByAsc(AnalyticsBrandDistribution::getSortOrder)
                            .orderByAsc(AnalyticsBrandDistribution::getBrand))
                    .stream()
                    .map(row -> Map.<String, Object>of(
                            "label", row.getBrand(),
                            "value", row.getVehicleCount()))
                    .toList();
        }

        return fallbackCars.stream()
                .collect(Collectors.groupingBy(
                        car -> defaultLabel(car.getBrand(), "未标注品牌"),
                        Collectors.counting()
                ))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .limit(12)
                .map(entry -> Map.<String, Object>of("label", entry.getKey(), "value", entry.getValue()))
                .toList();
    }

    private List<Map<String, Object>> readPriceDistribution(List<Car> fallbackCars) {
        AnalyticsPriceBucket latest = analyticsPriceBucketMapper.selectOne(
                new LambdaQueryWrapper<AnalyticsPriceBucket>()
                        .orderByDesc(AnalyticsPriceBucket::getCreatedAt)
                        .orderByDesc(AnalyticsPriceBucket::getBatchNo)
                        .last("limit 1"));
        if (latest != null) {
            return analyticsPriceBucketMapper.selectList(new LambdaQueryWrapper<AnalyticsPriceBucket>()
                            .eq(AnalyticsPriceBucket::getBatchNo, latest.getBatchNo())
                            .orderByAsc(AnalyticsPriceBucket::getSortOrder))
                    .stream()
                    .map(row -> Map.<String, Object>of(
                            "label", row.getBucketLabel(),
                            "value", row.getVehicleCount()))
                    .toList();
        }

        return List.of(
                Map.of("label", "5万以下", "value", countPriceRange(fallbackCars, null, new BigDecimal("50000"))),
                Map.of("label", "5万-10万", "value", countPriceRange(fallbackCars, new BigDecimal("50000"), new BigDecimal("100000"))),
                Map.of("label", "10万-15万", "value", countPriceRange(fallbackCars, new BigDecimal("100000"), new BigDecimal("150000"))),
                Map.of("label", "15万-20万", "value", countPriceRange(fallbackCars, new BigDecimal("150000"), new BigDecimal("200000"))),
                Map.of("label", "20万以上", "value", countPriceRange(fallbackCars, new BigDecimal("200000"), null))
        );
    }

    private long countPriceRange(List<Car> cars, BigDecimal minimum, BigDecimal maximum) {
        return cars.stream()
                .filter(car -> car.getPrice() != null)
                .filter(car -> minimum == null || car.getPrice().compareTo(minimum) >= 0)
                .filter(car -> maximum == null || car.getPrice().compareTo(maximum) < 0)
                .count();
    }

    private List<Map<String, Object>> readYearTrend(List<Car> fallbackCars) {
        AnalyticsYearTrend latest = analyticsYearTrendMapper.selectOne(
                new LambdaQueryWrapper<AnalyticsYearTrend>()
                        .orderByDesc(AnalyticsYearTrend::getCreatedAt)
                        .orderByDesc(AnalyticsYearTrend::getBatchNo)
                        .last("limit 1"));
        if (latest != null) {
            return analyticsYearTrendMapper.selectList(new LambdaQueryWrapper<AnalyticsYearTrend>()
                            .eq(AnalyticsYearTrend::getBatchNo, latest.getBatchNo())
                            .orderByAsc(AnalyticsYearTrend::getSortOrder)
                            .orderByAsc(AnalyticsYearTrend::getRegYear))
                    .stream()
                    .map(row -> Map.<String, Object>of(
                            "label", String.valueOf(row.getRegYear()),
                            "value", row.getVehicleCount(),
                            "avgPrice", row.getAvgPrice() == null ? BigDecimal.ZERO : row.getAvgPrice()))
                    .toList();
        }

        return fallbackCars.stream()
                .filter(car -> car.getRegYear() != null)
                .collect(Collectors.groupingBy(Car::getRegYear))
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> Map.<String, Object>of(
                        "label", String.valueOf(entry.getKey()),
                        "value", entry.getValue().size(),
                        "avgPrice", averagePrice(
                                entry.getValue().stream()
                                        .map(Car::getPrice)
                                        .filter(Objects::nonNull)
                                        .toList()
                        )))
                .toList();
    }

    private List<Map<String, Object>> readMileageScatter(List<Car> fallbackCars) {
        AnalyticsMileageScatter latest = analyticsMileageScatterMapper.selectOne(
                new LambdaQueryWrapper<AnalyticsMileageScatter>()
                        .orderByDesc(AnalyticsMileageScatter::getCreatedAt)
                        .orderByDesc(AnalyticsMileageScatter::getBatchNo)
                        .last("limit 1"));
        if (latest != null) {
            return analyticsMileageScatterMapper.selectList(new LambdaQueryWrapper<AnalyticsMileageScatter>()
                            .eq(AnalyticsMileageScatter::getBatchNo, latest.getBatchNo())
                            .orderByAsc(AnalyticsMileageScatter::getSortOrder))
                    .stream()
                    .map(row -> Map.<String, Object>of(
                            "name", row.getTitle(),
                            "brand", row.getBrand(),
                            "mileage", row.getMileage(),
                            "price", row.getPrice(),
                            "fuelType", normalizeFuelType(row.getFuelType()),
                            "city", defaultLabel(row.getCity(), "未知城市")))
                    .toList();
        }

        return fallbackCars.stream()
                .filter(car -> car.getPrice() != null && car.getMileage() != null)
                .sorted(Comparator.comparing(Car::getPrice).reversed())
                .limit(80)
                .map(car -> Map.<String, Object>of(
                        "name", defaultLabel(car.getTitle(), defaultLabel(car.getBrand(), "未命名车源")),
                        "brand", defaultLabel(car.getBrand(), "未标注品牌"),
                        "mileage", car.getMileage(),
                        "price", car.getPrice(),
                        "fuelType", normalizeFuelType(car.getFuelType()),
                        "city", defaultLabel(car.getCity(), "未知城市")))
                .toList();
    }

    private List<Map<String, Object>> buildCityDistribution(List<Car> cars) {
        return cars.stream()
                .collect(Collectors.groupingBy(
                        car -> defaultLabel(car.getCity(), "未知城市"),
                        Collectors.counting()
                ))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .limit(10)
                .map(entry -> Map.<String, Object>of(
                        "label", entry.getKey(),
                        "value", entry.getValue()))
                .toList();
    }

    private List<Map<String, Object>> buildFuelDistribution(List<Car> cars) {
        return cars.stream()
                .collect(Collectors.groupingBy(
                        car -> normalizeFuelType(car.getFuelType()),
                        Collectors.counting()
                ))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .map(entry -> Map.<String, Object>of(
                        "label", entry.getKey(),
                        "value", entry.getValue()))
                .toList();
    }

    private List<Map<String, Object>> buildGearboxDistribution(List<Car> cars) {
        return cars.stream()
                .collect(Collectors.groupingBy(
                        car -> normalizeGearbox(car.getGearbox()),
                        Collectors.counting()
                ))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
                .map(entry -> Map.<String, Object>of(
                        "label", entry.getKey(),
                        "value", entry.getValue()))
                .toList();
    }

    private List<Map<String, Object>> buildBrandPriceRanking(List<Car> cars) {
        return cars.stream()
                .filter(car -> car.getPrice() != null)
                .collect(Collectors.groupingBy(
                        car -> defaultLabel(car.getBrand(), "未标注品牌")
                ))
                .entrySet()
                .stream()
                .map(entry -> {
                    BigDecimal avgPrice = averagePrice(
                            entry.getValue().stream()
                                    .map(Car::getPrice)
                                    .filter(Objects::nonNull)
                                    .toList()
                    );
                    return Map.<String, Object>of(
                            "label", entry.getKey(),
                            "value", avgPrice,
                            "count", entry.getValue().size()
                    );
                })
                .sorted((left, right) -> ((BigDecimal) right.get("value")).compareTo((BigDecimal) left.get("value")))
                .limit(8)
                .toList();
    }

    private BigDecimal averagePrice(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    private String normalizeFuelType(Object rawValue) {
        if (rawValue == null) {
            return "未知能源";
        }
        String value = String.valueOf(rawValue).trim();
        if (value.isEmpty()) {
            return "未知能源";
        }

        Map<String, String> aliases = new LinkedHashMap<>();
        aliases.put("1", "燃油");
        aliases.put("2", "纯电");
        aliases.put("3", "混动");
        aliases.put("汽油", "燃油");
        aliases.put("燃油", "燃油");
        aliases.put("柴油", "燃油");
        aliases.put("纯电", "纯电");
        aliases.put("电动", "纯电");
        aliases.put("新能源", "纯电");
        aliases.put("插电混动", "混动");
        aliases.put("混动", "混动");
        aliases.put("油电混合", "混动");

        for (Map.Entry<String, String> entry : aliases.entrySet()) {
            if (value.equalsIgnoreCase(entry.getKey()) || value.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return value;
    }

    private String normalizeGearbox(String rawValue) {
        String value = defaultLabel(rawValue, "未标注变速箱");
        if (value.equals("未标注变速箱")) {
            return value;
        }
        String lowered = value.toLowerCase();
        if (lowered.contains("自动") || lowered.contains("at") || lowered.contains("dct") || lowered.contains("cvt")) {
            return "自动";
        }
        if (lowered.contains("手动") || lowered.contains("mt")) {
            return "手动";
        }
        if (lowered.contains("电动车单速") || lowered.contains("单速")) {
            return "单速";
        }
        return value;
    }

    private String defaultLabel(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }
}
