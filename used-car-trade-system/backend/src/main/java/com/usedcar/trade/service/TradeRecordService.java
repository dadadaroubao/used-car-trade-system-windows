package com.usedcar.trade.service;

import com.usedcar.trade.common.PageResult;
import java.time.LocalDate;
import java.util.Map;

public interface TradeRecordService {
    PageResult<Map<String, Object>> listMine(Long currentUserId, int page, int pageSize);

    PageResult<Map<String, Object>> listAdmin(int page, int pageSize, String buyerKeyword, String sellerKeyword,
                                              String brand, LocalDate startDate, LocalDate endDate);
}
