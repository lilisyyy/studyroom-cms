package com.studyroom.service.intelligent;

import com.studyroom.entity.QaKnowledge;
import com.studyroom.mapper.QaKnowledgeMapper;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 智能问答服务
 * 基于知识库 + 中文二元分词（Bigram）相似度匹配，知识库缓存于 Redis。
 */
@Service
public class SmartQAService {

    private static final String CACHE_KEY = "studyroom:qa:knowledge";

    @Value("${studyroom.qa-threshold:0.28}") private double threshold;

    @Autowired private QaKnowledgeMapper qaMapper;
    @Autowired private RedisTemplate<String, Object> redisTemplate;

    private volatile List<QaKnowledge> knowledge = new ArrayList<>();

    @PostConstruct
    public void init() {
        reload();
    }

    @SuppressWarnings("unchecked")
    public synchronized void reload() {
        List<QaKnowledge> list = null;
        try {
            Object cached = redisTemplate.opsForValue().get(CACHE_KEY);
            if (cached instanceof List) list = (List<QaKnowledge>) cached;
        } catch (Exception ignored) {}

        if (list == null || list.isEmpty()) {
            list = qaMapper.selectList(null);
            try {
                redisTemplate.opsForValue().set(CACHE_KEY, list, java.time.Duration.ofHours(6));
            } catch (Exception ignored) {}
        }
        knowledge = list;
    }

    /** 智能问答入口 */
    public QaResult ask(String question) {
        QaResult result = new QaResult();
        if (question == null || question.trim().isEmpty()) {
            result.setAnswer("请输入你想咨询的问题，例如：如何预约自习室？");
            return result;
        }
        String q = normalize(question);
        Set<String> qGrams = bigrams(q);

        List<Match> matches = new ArrayList<>();
        for (QaKnowledge k : knowledge) {
            Set<String> kGrams = bigrams(normalize(k.getQuestion() + k.getKeywords()));
            double sim = jaccard(qGrams, kGrams);
            // 关键词直接命中加权
            double kwBonus = 0;
            if (k.getKeywords() != null) {
                for (String kw : k.getKeywords().split("[,，]")) {
                    String key = kw.trim();
                    if (key.length() >= 2 && q.contains(key)) kwBonus += 0.06;
                }
            }
            matches.add(new Match(k, sim + Math.min(0.18, kwBonus)));
        }
        matches.sort((a, b) -> Double.compare(b.score, a.score));

        if (!matches.isEmpty() && matches.get(0).score >= threshold) {
            Match best = matches.get(0);
            QaKnowledge k = best.knowledge;
            result.setAnswer(k.getAnswer());
            result.setMatchedQuestion(k.getQuestion());
            result.setCategory(k.getCategory());
            result.setConfidence(Math.min(0.99, best.score));
            result.setHit(true);
            // 更新命中次数
            QaKnowledge upd = new QaKnowledge();
            upd.setId(k.getId());
            upd.setHitCount((k.getHitCount() == null ? 0 : k.getHitCount()) + 1);
            qaMapper.updateById(upd);
            k.setHitCount(upd.getHitCount());
        } else {
            result.setHit(false);
            result.setAnswer("抱歉，知识库中暂未找到完全匹配的问题。你可以试试下面这些常见问题，或联系管理员。");
        }
        result.setRelated(matches.stream().limit(3).map(m -> m.knowledge.getQuestion()).toList());
        return result;
    }

    /** 热门问题（大屏/首页用） */
    public List<QaKnowledge> hotQuestions(int n) {
        List<QaKnowledge> copy = new ArrayList<>(knowledge);
        copy.sort((a, b) -> Integer.compare(
                b.getHitCount() == null ? 0 : b.getHitCount(),
                a.getHitCount() == null ? 0 : a.getHitCount()));
        return copy.stream().limit(n).toList();
    }

    public List<QaKnowledge> listAll() {
        return new ArrayList<>(knowledge);
    }

    private String normalize(String s) {
        return s == null ? "" : s.replaceAll("[\\s\\p{Punct}\\u3000-\\u303F，。？！；：、（）《》]+", "").toLowerCase();
    }

    private Set<String> bigrams(String s) {
        Set<String> set = new HashSet<>();
        if (s.length() == 1) set.add(s);
        for (int i = 0; i < s.length() - 1; i++) set.add(s.substring(i, i + 2));
        return set;
    }

    private double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> inter = new HashSet<>(a);
        inter.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) inter.size() / union.size();
    }

    @Data
    private static class Match {
        private final QaKnowledge knowledge;
        private final double score;
    }

    @Data
    public static class QaResult {
        private boolean hit;
        private String answer;
        private String matchedQuestion;
        private String category;
        private double confidence;
        private List<String> related = new ArrayList<>();
    }
}
