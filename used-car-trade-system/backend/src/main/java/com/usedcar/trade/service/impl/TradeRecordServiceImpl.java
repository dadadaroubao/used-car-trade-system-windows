package com.usedcar.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.usedcar.trade.common.PageResult;
import com.usedcar.trade.entity.Car;
import com.usedcar.trade.entity.TradeRecord;
import com.usedcar.trade.entity.User;
import com.usedcar.trade.mapper.CarMapper;
import com.usedcar.trade.mapper.TradeRecordMapper;
import com.usedcar.trade.mapper.UserMapper;
import com.usedcar.trade.service.TradeRecordService;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class TradeRecordServiceImpl implements TradeRecordService {

    private final TradeRecordMapper tradeRecordMapper;
    private final CarMapper carMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<Map<String, Object>> listMine(Long currentUserId, int page, int pageSize) {
        Page<TradeRecord> result = tradeRecordMapper.selectPage(Page.of(page, pageSize), new LambdaQueryWrapper<TradeRecord>()
                .and(q -> q.eq(TradeRecord::getBuyerId, currentUserId).or().eq(TradeRecord::getSellerId, currentUserId))
                .orderByDesc(TradeRecord::getDealTime)
                .orderByDesc(TradeRecord::getId));
        return new PageResult<>(page, pageSize, result.getTotal(), enrich(result.getRecords()));
    }

    @Override
    public PageResult<Map<String, Object>> listAdmin(int page, int pageSize, String buyerKeyword, String sellerKeyword,
                                                     String brand, LocalDate startDate, LocalDate endDate) {
        LambdaQueryWrapper<TradeRecord> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(buyerKeyword)) {
            Set<Long> buyerIds = findUserIdsByKeyword(buyerKeyword);
            if (buyerIds.isEmpty()) {
                return new PageResult<>(page, pageSize, 0, List.of());
            }
            wrapper.in(TradeRecord::getBuyerId, buyerIds);
        }

        if (StringUtils.hasText(sellerKeyword)) {
            Set<Long> sellerIds = findUserIdsByKeyword(sellerKeyword);
            if (sellerIds.isEmpty()) {
                return new PageResult<>(page, pageSize, 0, List.of());
            }
            wrapper.in(TradeRecord::getSellerId, sellerIds);
        }

        if (StringUtils.hasText(brand)) {
            Set<Long> carIds = carMapper.selectList(new LambdaQueryWrapper<Car>().like(Car::getBrand, brand)).stream()
                    .map(Car::getId)
                    .collect(Collectors.toSet());
            if (carIds.isEmpty()) {
                return new PageResult<>(page, pageSize, 0, List.of());
            }
            wrapper.in(TradeRecord::getCarId, carIds);
        }

        if (startDate != null) {
            wrapper.ge(TradeRecord::getDealTime, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.lt(TradeRecord::getDealTime, endDate.plusDays(1).atStartOfDay());
        }

        Page<TradeRecord> result = tradeRecordMapper.selectPage(Page.of(page, pageSize),
                wrapper.orderByDesc(TradeRecord::getDealTime).orderByDesc(TradeRecord::getId));
        return new PageResult<>(page, pageSize, result.getTotal(), enrich(result.getRecords()));
    }

    private Set<Long> findUserIdsByKeyword(String keyword) {
        return userMapper.selectList(new LambdaQueryWrapper<User>().like(User::getUsername, keyword)).stream()
                .map(User::getId)
                .collect(Collectors.toSet());
    }

    private List<Map<String, Object>> enrich(List<TradeRecord> records) {
        if (records.isEmpty()) {
            return List.of();
        }
        Map<Long, Car> carMap = mapById(
                carMapper.selectBatchIds(records.stream().map(TradeRecord::getCarId).distinct().toList()),
                Car::getId
        );
        Map<Long, User> userMap = mapById(
                userMapper.selectBatchIds(records.stream()
                        .flatMap(item -> java.util.stream.Stream.of(item.getBuyerId(), item.getSellerId()))
                        .distinct()
                        .toList()),
                User::getId
        );

        return records.stream().map(record -> {
            Car car = carMap.get(record.getCarId());
            User buyer = userMap.get(record.getBuyerId());
            User seller = userMap.get(record.getSellerId());

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", record.getId());
            item.put("carId", record.getCarId());
            item.put("carTitle", car == null ? "" : car.getTitle());
            item.put("brand", car == null ? "" : car.getBrand());
            item.put("model", car == null ? "" : car.getModel());
            item.put("dealPrice", record.getDealPrice());
            item.put("buyerUsername", buyer == null ? "" : buyer.getUsername());
            item.put("sellerUsername", seller == null ? "" : seller.getUsername());
            item.put("dealTime", record.getDealTime());
            item.put("tradeStatus", record.getStatus().name());
            item.put("carStatus", car == null ? "" : car.getStatus().name());
            return item;
        }).toList();
    }

    private <T, K> Map<K, T> mapById(Collection<T> items, Function<T, K> keyFn) {
        return items.stream().filter(Objects::nonNull).collect(Collectors.toMap(keyFn, Function.identity()));
    }
}
