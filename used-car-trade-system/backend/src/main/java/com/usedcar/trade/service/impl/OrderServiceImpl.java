package com.usedcar.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.usedcar.trade.common.BusinessException;
import com.usedcar.trade.dto.InquiryCreateRequest;
import com.usedcar.trade.entity.Car;
import com.usedcar.trade.entity.CarStatus;
import com.usedcar.trade.entity.InquiryOrder;
import com.usedcar.trade.entity.InquiryStatus;
import com.usedcar.trade.entity.User;
import com.usedcar.trade.mapper.CarMapper;
import com.usedcar.trade.mapper.InquiryOrderMapper;
import com.usedcar.trade.mapper.UserMapper;
import com.usedcar.trade.service.OrderService;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final InquiryOrderMapper inquiryOrderMapper;
    private final CarMapper carMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public Map<String, Object> createInquiry(InquiryCreateRequest request, Long currentUserId) {
        Car car = carMapper.selectById(request.getCarId());
        if (car == null || car.getStatus() != CarStatus.ON_SALE) {
            throw new BusinessException("车辆不存在或当前不可咨询");
        }
        if (car.getSellerId().equals(currentUserId)) {
            throw new BusinessException("不能咨询自己发布的车辆");
        }

        InquiryOrder order = new InquiryOrder();
        order.setCarId(car.getId());
        order.setBuyerId(currentUserId);
        order.setSellerId(car.getSellerId());
        order.setMessage(request.getMessage());
        order.setStatus(InquiryStatus.INIT);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        inquiryOrderMapper.insert(order);
        return Map.of("id", order.getId(), "status", order.getStatus().name());
    }

    @Override
    public Map<String, Object> listMine(Long currentUserId) {
        List<InquiryOrder> asBuyer = inquiryOrderMapper.selectList(new LambdaQueryWrapper<InquiryOrder>()
                .eq(InquiryOrder::getBuyerId, currentUserId)
                .orderByDesc(InquiryOrder::getCreatedAt));
        List<InquiryOrder> asSeller = inquiryOrderMapper.selectList(new LambdaQueryWrapper<InquiryOrder>()
                .eq(InquiryOrder::getSellerId, currentUserId)
                .orderByDesc(InquiryOrder::getCreatedAt));
        return Map.of("asBuyer", enrich(asBuyer), "asSeller", enrich(asSeller));
    }

    private List<Map<String, Object>> enrich(List<InquiryOrder> orders) {
        if (orders.isEmpty()) {
            return List.of();
        }

        Map<Long, Car> carMap = carMapper.selectBatchIds(orders.stream().map(InquiryOrder::getCarId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Car::getId, item -> item));
        Map<Long, User> userMap = userMapper.selectBatchIds(orders.stream()
                        .flatMap(item -> java.util.stream.Stream.of(item.getBuyerId(), item.getSellerId()))
                        .distinct()
                        .toList())
                .stream()
                .collect(Collectors.toMap(User::getId, item -> item));

        return orders.stream().map(order -> {
            Car car = carMap.get(order.getCarId());
            User buyer = userMap.get(order.getBuyerId());
            User seller = userMap.get(order.getSellerId());

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", order.getId());
            item.put("status", order.getStatus().name());
            item.put("message", order.getMessage());
            item.put("createdAt", order.getCreatedAt());
            item.put("car", Map.of(
                    "id", car.getId(),
                    "title", car.getTitle(),
                    "coverImage", car.getCoverImage(),
                    "price", car.getPrice()
            ));
            item.put("buyer", Map.of(
                    "id", buyer.getId(),
                    "nickname", buyer.getNickname(),
                    "phone", buyer.getPhone()
            ));
            item.put("seller", Map.of(
                    "id", seller.getId(),
                    "nickname", seller.getNickname(),
                    "phone", seller.getPhone()
            ));
            return item;
        }).toList();
    }
}
