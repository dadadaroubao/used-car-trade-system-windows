package com.usedcar.trade.service;

import com.usedcar.trade.dto.PricePredictRequest;
import java.util.Map;

public interface PredictionService {
    Map<String, Object> predict(PricePredictRequest request);
}
