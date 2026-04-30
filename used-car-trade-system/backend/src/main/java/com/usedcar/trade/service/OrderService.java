package com.usedcar.trade.service;

import com.usedcar.trade.dto.InquiryCreateRequest;
import java.util.Map;

public interface OrderService {
    Map<String, Object> createInquiry(InquiryCreateRequest request, Long currentUserId);

    Map<String, Object> listMine(Long currentUserId);
}
