package com.usedcar.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.usedcar.trade.common.BusinessException;
import com.usedcar.trade.common.PageResult;
import com.usedcar.trade.dto.CarCreateRequest;
import com.usedcar.trade.dto.CarUpdateRequest;
import com.usedcar.trade.entity.BrowseLog;
import com.usedcar.trade.entity.Car;
import com.usedcar.trade.entity.CarImage;
import com.usedcar.trade.entity.CarStatus;
import com.usedcar.trade.entity.Favorite;
import com.usedcar.trade.entity.TradeRecord;
import com.usedcar.trade.entity.TradeRecordStatus;
import com.usedcar.trade.entity.User;
import com.usedcar.trade.mapper.BrowseLogMapper;
import com.usedcar.trade.mapper.CarImageMapper;
import com.usedcar.trade.mapper.CarMapper;
import com.usedcar.trade.mapper.FavoriteMapper;
import com.usedcar.trade.mapper.TradeRecordMapper;
import com.usedcar.trade.mapper.UserMapper;
import com.usedcar.trade.security.SecurityUtils;
import com.usedcar.trade.service.CarService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class CarServiceImpl implements CarService {

    private final CarMapper carMapper;
    private final CarImageMapper carImageMapper;
    private final FavoriteMapper favoriteMapper;
    private final BrowseLogMapper browseLogMapper;
    private final UserMapper userMapper;
    private final TradeRecordMapper tradeRecordMapper;

    @Override
    public PageResult<Map<String, Object>> listCars(int page, int pageSize, String keyword, String brand,
                                                    BigDecimal minPrice, BigDecimal maxPrice, Integer minYear,
                                                    Integer maxYear, Integer maxMileage, String gearbox,
                                                    String fuelType, CarStatus status, Long currentUserId) {
        LambdaQueryWrapper<Car> wrapper = new LambdaQueryWrapper<>();

        if (SecurityUtils.isAdmin()) {
            if (status != null) {
                wrapper.eq(Car::getStatus, status);
            }
        } else {
            wrapper.eq(Car::getStatus, CarStatus.ON_SALE);
        }

        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(Car::getTitle, keyword)
                    .or().like(Car::getBrand, keyword)
                    .or().like(Car::getModel, keyword));
        }
        if (StringUtils.hasText(brand)) {
            wrapper.eq(Car::getBrand, brand);
        }
        if (minPrice != null) {
            wrapper.ge(Car::getPrice, minPrice);
        }
        if (maxPrice != null) {
            wrapper.le(Car::getPrice, maxPrice);
        }
        if (minYear != null) {
            wrapper.ge(Car::getRegYear, minYear);
        }
        if (maxYear != null) {
            wrapper.le(Car::getRegYear, maxYear);
        }
        if (maxMileage != null) {
            wrapper.le(Car::getMileage, maxMileage);
        }
        if (StringUtils.hasText(gearbox)) {
            wrapper.eq(Car::getGearbox, gearbox);
        }
        if (StringUtils.hasText(fuelType)) {
            wrapper.eq(Car::getFuelType, fuelType);
        }

        wrapper.orderByAsc(Car::getCreatedAt);
        Page<Car> result = carMapper.selectPage(Page.of(page, pageSize), wrapper);
        return new PageResult<>(page, pageSize, result.getTotal(), enrichCars(result.getRecords(), currentUserId, false));
    }

    @Override
    @Transactional
    public Map<String, Object> getCarDetail(Long carId, Long currentUserId) {
        Car car = carMapper.selectById(carId);
        if (car == null) {
            throw new BusinessException("车辆不存在");
        }

        boolean publicVisible = car.getStatus() == CarStatus.ON_SALE || car.getStatus() == CarStatus.SOLD;
        boolean canView = publicVisible || Objects.equals(car.getSellerId(), currentUserId) || SecurityUtils.isAdmin();
        if (!canView) {
            throw new BusinessException(4030, "无权查看该车辆");
        }

        if (currentUserId != null) {
            BrowseLog browseLog = new BrowseLog();
            browseLog.setUserId(currentUserId);
            browseLog.setCarId(carId);
            browseLog.setBehaviorType("DETAIL");
            browseLog.setCreatedAt(LocalDateTime.now());
            browseLogMapper.insert(browseLog);
        }

        return enrichCars(List.of(car), currentUserId, true).get(0);
    }

    @Override
    @Transactional
    public Map<String, Object> createCar(CarCreateRequest request, Long currentUserId) {
        Car car = new Car();
        car.setSellerId(currentUserId);
        car.setTitle(request.getTitle());
        car.setBrand(request.getBrand());
        car.setModel(request.getModel());
        car.setRegYear(request.getRegYear());
        car.setMileage(request.getMileage());
        car.setPrice(request.getPrice());
        car.setGearbox(request.getGearbox());
        car.setFuelType(request.getFuelType());
        car.setCity(request.getCity());
        car.setColor(request.getColor());
        car.setDescription(request.getDescription());
        car.setConditionInfo(request.getConditionInfo());
        car.setContactPhone(request.getContactPhone());
        car.setStatus(CarStatus.PENDING);
        car.setCoverImage(request.getImageUrls().get(0));
        car.setCreatedAt(LocalDateTime.now());
        car.setUpdatedAt(LocalDateTime.now());
        carMapper.insert(car);

        syncCarImages(car.getId(), request.getImageUrls());
        return Map.of("id", car.getId(), "status", car.getStatus().name());
    }

    @Override
    @Transactional
    public Map<String, Object> updateCar(Long carId, CarUpdateRequest request, Long currentUserId) {
        Car car = requireEditableCar(carId, currentUserId);
        car.setTitle(request.getTitle());
        car.setMileage(request.getMileage());
        car.setPrice(request.getPrice());
        car.setDescription(request.getDescription());
        car.setConditionInfo(request.getConditionInfo());
        car.setContactPhone(request.getContactPhone());
        car.setCoverImage(request.getImageUrls().get(0));
        if (!SecurityUtils.isAdmin() && car.getStatus() == CarStatus.REJECTED) {
            car.setStatus(CarStatus.PENDING);
        }
        car.setUpdatedAt(LocalDateTime.now());
        carMapper.updateById(car);

        syncCarImages(carId, request.getImageUrls());
        return Map.of("id", car.getId(), "status", car.getStatus().name());
    }

    @Override
    @Transactional
    public Map<String, Object> buyCar(Long carId, Long currentUserId) {
        Car car = carMapper.selectById(carId);
        if (car == null) {
            throw new BusinessException("车辆不存在");
        }
        if (Objects.equals(car.getSellerId(), currentUserId)) {
            throw new BusinessException("不能购买自己发布的车辆");
        }
        if (car.getStatus() != CarStatus.ON_SALE) {
            throw new BusinessException("当前车辆不可购买");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = carMapper.update(null, Wrappers.<Car>lambdaUpdate()
                .eq(Car::getId, carId)
                .eq(Car::getStatus, CarStatus.ON_SALE)
                .set(Car::getStatus, CarStatus.SOLD)
                .set(Car::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException("车辆已被购买或状态异常");
        }

        TradeRecord tradeRecord = new TradeRecord();
        tradeRecord.setCarId(carId);
        tradeRecord.setBuyerId(currentUserId);
        tradeRecord.setSellerId(car.getSellerId());
        tradeRecord.setDealPrice(car.getPrice());
        tradeRecord.setDealTime(now);
        tradeRecord.setStatus(TradeRecordStatus.SUCCESS);
        tradeRecord.setCreatedAt(now);
        tradeRecord.setUpdatedAt(now);
        tradeRecordMapper.insert(tradeRecord);

        return Map.of(
                "tradeRecordId", tradeRecord.getId(),
                "carId", carId,
                "status", CarStatus.SOLD.name()
        );
    }

    @Override
    public List<Map<String, Object>> listMyCars(Long currentUserId) {
        List<Car> cars = carMapper.selectList(new LambdaQueryWrapper<Car>()
                .eq(Car::getSellerId, currentUserId)
                .orderByDesc(Car::getCreatedAt));
        return enrichCars(cars, currentUserId, false);
    }

    @Override
    @Transactional
    public Map<String, Object> toggleFavorite(Long carId, Long currentUserId) {
        Car car = carMapper.selectById(carId);
        if (car == null || car.getStatus() != CarStatus.ON_SALE) {
            throw new BusinessException("车辆不存在或当前不可收藏");
        }

        Favorite favorite = favoriteMapper.selectOne(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, currentUserId)
                .eq(Favorite::getCarId, carId));

        boolean favorited;
        if (favorite == null) {
            Favorite entity = new Favorite();
            entity.setUserId(currentUserId);
            entity.setCarId(carId);
            entity.setCreatedAt(LocalDateTime.now());
            favoriteMapper.insert(entity);

            BrowseLog browseLog = new BrowseLog();
            browseLog.setUserId(currentUserId);
            browseLog.setCarId(carId);
            browseLog.setBehaviorType("FAVORITE");
            browseLog.setCreatedAt(LocalDateTime.now());
            browseLogMapper.insert(browseLog);
            favorited = true;
        } else {
            favoriteMapper.deleteById(favorite.getId());
            favorited = false;
        }
        return Map.of("favorited", favorited);
    }

    @Override
    public List<Map<String, Object>> listFavorites(Long currentUserId) {
        List<Favorite> favorites = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, currentUserId)
                .orderByDesc(Favorite::getCreatedAt));
        if (favorites.isEmpty()) {
            return List.of();
        }

        List<Long> carIds = favorites.stream().map(Favorite::getCarId).toList();
        List<Car> cars = carMapper.selectBatchIds(carIds);
        Map<Long, Integer> orderMap = new HashMap<>();
        for (int i = 0; i < carIds.size(); i++) {
            orderMap.put(carIds.get(i), i);
        }
        cars.sort((left, right) -> Integer.compare(
                orderMap.getOrDefault(left.getId(), Integer.MAX_VALUE),
                orderMap.getOrDefault(right.getId(), Integer.MAX_VALUE)
        ));
        return enrichCars(cars, currentUserId, false);
    }

    private Car requireEditableCar(Long carId, Long currentUserId) {
        Car car = carMapper.selectById(carId);
        if (car == null) {
            throw new BusinessException("车辆不存在");
        }
        boolean owner = Objects.equals(car.getSellerId(), currentUserId);
        if (!owner && !SecurityUtils.isAdmin()) {
            throw new BusinessException(4030, "只能修改自己发布的车辆");
        }
        if (car.getStatus() == CarStatus.SOLD) {
            throw new BusinessException("已成交车辆不能继续修改");
        }
        return car;
    }

    private void syncCarImages(Long carId, List<String> imageUrls) {
        carImageMapper.delete(new LambdaQueryWrapper<CarImage>().eq(CarImage::getCarId, carId));
        for (int i = 0; i < imageUrls.size(); i++) {
            CarImage image = new CarImage();
            image.setCarId(carId);
            image.setImageUrl(imageUrls.get(i));
            image.setSortOrder(i);
            image.setCreatedAt(LocalDateTime.now());
            carImageMapper.insert(image);
        }
    }

    private List<Map<String, Object>> enrichCars(List<Car> cars, Long currentUserId, boolean detailMode) {
        if (cars.isEmpty()) {
            return List.of();
        }

        Map<Long, User> sellerMap = userMapper.selectBatchIds(cars.stream().map(Car::getSellerId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(User::getId, item -> item));
        Map<Long, List<String>> imageMap = loadImageMap(cars);

        Set<Long> favoriteIds = Set.of();
        if (currentUserId != null) {
            favoriteIds = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                            .eq(Favorite::getUserId, currentUserId)
                            .in(Favorite::getCarId, cars.stream().map(Car::getId).toList()))
                    .stream()
                    .map(Favorite::getCarId)
                    .collect(Collectors.toSet());
        }

        Set<Long> finalFavoriteIds = favoriteIds;
        return cars.stream().map(car -> {
            User seller = sellerMap.get(car.getSellerId());
            boolean isOwner = currentUserId != null && Objects.equals(car.getSellerId(), currentUserId);
            boolean canEdit = (isOwner || SecurityUtils.isAdmin()) && car.getStatus() != CarStatus.SOLD;
            boolean canBuy = currentUserId != null && !isOwner && car.getStatus() == CarStatus.ON_SALE;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", car.getId());
            item.put("title", car.getTitle());
            item.put("brand", car.getBrand());
            item.put("model", car.getModel());
            item.put("regYear", car.getRegYear());
            item.put("mileage", car.getMileage());
            item.put("price", car.getPrice());
            item.put("gearbox", car.getGearbox());
            item.put("fuelType", car.getFuelType());
            item.put("city", car.getCity());
            item.put("color", car.getColor());
            item.put("description", car.getDescription());
            item.put("conditionInfo", StringUtils.hasText(car.getConditionInfo()) ? car.getConditionInfo() : car.getDescription());
            item.put("contactPhone", StringUtils.hasText(car.getContactPhone()) ? car.getContactPhone() : (seller == null ? "" : seller.getPhone()));
            item.put("status", car.getStatus().name());
            item.put("coverImage", car.getCoverImage());
            item.put("favorite", finalFavoriteIds.contains(car.getId()));
            item.put("isOwner", isOwner);
            item.put("canEdit", canEdit);
            item.put("canBuy", canBuy);
            item.put("createdAt", car.getCreatedAt());
            item.put("updatedAt", car.getUpdatedAt());

            Map<String, Object> sellerData = new LinkedHashMap<>();
            sellerData.put("id", seller == null ? null : seller.getId());
            sellerData.put("username", seller == null ? "" : seller.getUsername());
            sellerData.put("nickname", seller == null ? "" : seller.getNickname());
            sellerData.put("phone", seller == null ? "" : seller.getPhone());
            item.put("seller", sellerData);

            if (detailMode) {
                item.put("images", imageMap.getOrDefault(car.getId(), List.of()));
            }
            return item;
        }).toList();
    }

    private Map<Long, List<String>> loadImageMap(List<Car> cars) {
        List<Long> carIds = cars.stream().map(Car::getId).toList();
        List<CarImage> images = carImageMapper.selectList(new LambdaQueryWrapper<CarImage>()
                .in(CarImage::getCarId, carIds)
                .orderByAsc(CarImage::getSortOrder)
                .orderByAsc(CarImage::getId));
        Map<Long, List<String>> imageMap = new HashMap<>();
        for (CarImage image : images) {
            imageMap.computeIfAbsent(image.getCarId(), key -> new ArrayList<>()).add(image.getImageUrl());
        }
        for (Car car : cars) {
            imageMap.computeIfAbsent(car.getId(), key -> {
                if (StringUtils.hasText(car.getCoverImage())) {
                    return new ArrayList<>(List.of(car.getCoverImage()));
                }
                return new ArrayList<>();
            });
        }
        return imageMap;
    }
}
