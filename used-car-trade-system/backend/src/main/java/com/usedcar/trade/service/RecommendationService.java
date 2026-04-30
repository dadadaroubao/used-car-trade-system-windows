package com.usedcar.trade.service;

import java.util.List;
import java.util.Map;

public interface RecommendationService {
    List<Map<String, Object>> listRecommendations(Long currentUserId);
}
