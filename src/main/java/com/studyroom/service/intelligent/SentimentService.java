package com.studyroom.service.intelligent;

import com.studyroom.entity.SentimentWord;
import com.studyroom.mapper.SentimentWordMapper;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 评论情感分析服务
 * 情感词典缓存于 Redis，支持否定词翻转与程度副词加强。
 */
@Service
public class SentimentService {

    private static final String CACHE_KEY = "studyroom:sentiment:words";
    private static final Set<String> NEGATIONS = Set.of("不", "没", "别", "无");
    private static final Set<String> INTENSIFIERS = Set.of("很", "非常", "太", "超级", "特别", "极其");

    private volatile Map<String, Double> lexicon = new HashMap<>();

    @Autowired private SentimentWordMapper wordMapper;
    @Autowired private RedisTemplate<String, Object> redisTemplate;

    @PostConstruct
    public void init() {
        reload();
    }

    @SuppressWarnings("unchecked")
    public synchronized void reload() {
        Map<String, Double> dict = new HashMap<>();
        try {
            Map<Object, Object> cached = redisTemplate.opsForHash().entries(CACHE_KEY);
            if (cached != null && !cached.isEmpty()) {
                for (Map.Entry<Object, Object> e : cached.entrySet()) {
                    dict.put(String.valueOf(e.getKey()), Double.valueOf(String.valueOf(e.getValue())));
                }
            }
        } catch (Exception ignored) {}

        if (dict.isEmpty()) {
            List<SentimentWord> words = wordMapper.selectList(null);
            for (SentimentWord w : words) {
                if (w.getWord() != null && w.getScore() != null) {
                    dict.put(w.getWord(), w.getScore().doubleValue());
                }
            }
            // 内置兜底词典，保证数据库为空时仍可分析
            if (dict.isEmpty()) {
                dict.put("好", 1.0); dict.put("很好", 1.5); dict.put("喜欢", 1.5);
                dict.put("差", -1.5); dict.put("垃圾", -2.0); dict.put("失望", -1.8);
            }
            try {
                redisTemplate.opsForHash().putAll(CACHE_KEY, (Map) dict);
            } catch (Exception ignored) {}
        }
        lexicon = dict;
    }

    /** 分析文本情感 */
    public SentimentResult analyze(String text) {
        SentimentResult result = new SentimentResult();
        if (text == null || text.trim().isEmpty()) {
            result.setScore(0);
            result.setLabel("中性");
            return result;
        }
        double total = 0;
        List<String> hits = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            String best = null;
            double bestScore = 0;
            // 从长到短匹配，优先命中更长的情感词
            for (int len = Math.min(4, text.length() - i); len >= 1; len--) {
                String candidate = text.substring(i, i + len);
                Double s = lexicon.get(candidate);
                if (s != null) {
                    best = candidate;
                    bestScore = s;
                    break;
                }
            }
            if (best != null) {
                double score = bestScore;
                String prefix = text.substring(Math.max(0, i - 2), i);
                if (containsAny(prefix, NEGATIONS)) score = -score * 0.8;
                if (containsAny(prefix, INTENSIFIERS)) score = score * 1.5;
                total += score;
                hits.add(best);
                i += best.length();
            } else {
                i++;
            }
        }
        // 长文本取平均分，避免长评论分值虚高
        double score = hits.isEmpty() ? 0 : total / Math.sqrt(hits.size());
        result.setScore(round(score));
        result.setLabel(score > 0.3 ? "正向" : (score < -0.3 ? "负向" : "中性"));
        result.setHits(hits);
        return result;
    }

    private boolean containsAny(String s, Set<String> words) {
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    @Data
    public static class SentimentResult {
        private double score;
        private String label;
        private List<String> hits = new ArrayList<>();
    }
}
