package com.telemedicina.MioMed.service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitingService {
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public enum ActionType {
        GENERAL_PUBLIC,
        HEAVY_UPLOAD,
        API_DATA
    }

    public Bucket resolveBucket(String key, ActionType type) {
        String cacheKey = key + "_" + type.name();
        return buckets.computeIfAbsent(cacheKey, k -> createNewBucket(type));
    }

    private Bucket createNewBucket(ActionType type) {
        Bandwidth limit;

        switch (type) {
            case HEAVY_UPLOAD:
                // 10 upload all'ora per utente
                limit = Bandwidth.classic(10, Refill.greedy(10, Duration.ofHours(1)));
                break;
            case API_DATA:
                // 50 richieste al minuto per navigazione
                limit = Bandwidth.classic(50, Refill.greedy(50, Duration.ofMinutes(1)));
                break;
            case GENERAL_PUBLIC:
            default:
                // 5 richieste al minuto per login/register
                limit = Bandwidth.classic(5, Refill.greedy(5, Duration.ofMinutes(1)));
                break;
        }

        return Bucket.builder().addLimit(limit).build();
    }
}