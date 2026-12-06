package com.studyroom.service.intelligent;

import com.studyroom.entity.SensitiveWord;
import com.studyroom.mapper.SensitiveWordMapper;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 敏感词分级检测（DFA 确定性有限自动机）
 * 词库优先从 Redis 缓存加载，缓存失效则从 MySQL 加载并回写 Redis。
 * 分级：1轻微 2中等 3严重
 */
@Service
public class SensitiveWordService {

    private static final String CACHE_KEY = "studyroom:sensitive:words";
    private static final Character END = '\u0000';

    /** DFA 词树 */
    private volatile Map<Character, Object> tree = new HashMap<>();
    /** 词 -> 等级 */
    private final Map<String, Integer> levelMap = new HashMap<>();
    /** 词 -> 分类 */
    private final Map<String, String> categoryMap = new HashMap<>();

    @Autowired private SensitiveWordMapper wordMapper;
    @Autowired private RedisTemplate<String, Object> redisTemplate;

    @PostConstruct
    public void init() {
        reload();
    }

    /** 重新加载词库（添加敏感词后调用） */
    @SuppressWarnings("unchecked")
    public synchronized void reload() {
        List<SensitiveWord> words = new ArrayList<>();
        // 1. 优先读 Redis 缓存
        try {
            Map<Object, Object> cached = redisTemplate.opsForHash().entries(CACHE_KEY);
            if (cached != null && !cached.isEmpty()) {
                for (Map.Entry<Object, Object> e : cached.entrySet()) {
                    SensitiveWord w = new SensitiveWord();
                    w.setWord(String.valueOf(e.getKey()));
                    w.setLevel(Integer.valueOf(String.valueOf(e.getValue())));
                    words.add(w);
                }
            }
        } catch (Exception ignored) {
            // Redis 不可用时降级为直接查库
        }
        // 2. 缓存为空则从数据库加载并回写
        if (words.isEmpty()) {
            words = wordMapper.selectList(null);
            try {
                Map<String, Object> map = new HashMap<>();
                for (SensitiveWord w : words) map.put(w.getWord(), w.getLevel());
                redisTemplate.opsForHash().putAll(CACHE_KEY, map);
            } catch (Exception ignored) {
                // Redis 不可用时不影响本地检测
            }
        }
        buildTree(words);
    }

    private void buildTree(List<SensitiveWord> words) {
        Map<Character, Object> newTree = new HashMap<>();
        levelMap.clear();
        categoryMap.clear();
        for (SensitiveWord w : words) {
            if (w.getWord() == null || w.getWord().isEmpty() || w.getLevel() == null) continue;
            levelMap.put(w.getWord(), w.getLevel());
            categoryMap.put(w.getWord(), w.getCategory());
            Map<Character, Object> node = newTree;
            for (char c : w.getWord().toCharArray()) {
                Object next = node.get(c);
                if (!(next instanceof Map)) {
                    next = new HashMap<Character, Object>();
                    node.put(c, next);
                }
                node = (Map<Character, Object>) next;
            }
            node.put(END, w.getLevel());
        }
        tree = newTree;
    }

    /** 添加敏感词并刷新词库 */
    public void addWord(String word, int level, String category) {
        SensitiveWord w = new SensitiveWord();
        w.setWord(word);
        w.setLevel(level);
        w.setCategory(category);
        wordMapper.insert(w);
        try {
            redisTemplate.opsForHash().put(CACHE_KEY, word, level);
        } catch (Exception ignored) {}
        reload();
    }

    /** 全量检测：返回命中的词/最高等级/打码后的文本 */
    @SuppressWarnings("unchecked")
    public WordCheckResult check(String text) {
        WordCheckResult result = new WordCheckResult();
        result.setMasked(text);
        if (text == null || text.isEmpty()) return result;

        char[] chars = text.toCharArray();
        char[] masked = Arrays.copyOf(chars, chars.length);
        Set<String> hits = new LinkedHashSet<>();
        int maxLevel = 0;
        Map<Character, Object> currentTree = tree;

        for (int i = 0; i < chars.length; i++) {
            Map<Character, Object> node = currentTree;
            int matchedEnd = -1;
            Integer matchedLevel = null;
            for (int j = i; j < chars.length; j++) {
                Object next = node.get(chars[j]);
                if (!(next instanceof Map)) break;
                node = (Map<Character, Object>) next;
                Object endVal = node.get(END);
                if (endVal instanceof Integer) {
                    matchedEnd = j;
                    matchedLevel = (Integer) endVal;
                }
            }
            if (matchedEnd >= 0) {
                String hit = new String(chars, i, matchedEnd - i + 1);
                hits.add(hit);
                maxLevel = Math.max(maxLevel, matchedLevel == null ? 0 : matchedLevel);
                for (int k = i; k <= matchedEnd; k++) masked[k] = '*';
                i = matchedEnd; // 跳过已检测部分
            }
        }
        result.setHits(new ArrayList<>(hits));
        result.setMaxLevel(maxLevel);
        result.setMasked(new String(masked));
        return result;
    }

    /** 只取最高敏感等级 */
    public int maxLevel(String text) {
        return check(text).getMaxLevel();
    }

    /** 敏感词总数 */
    public int wordCount() {
        return levelMap.size();
    }

    @Data
    public static class WordCheckResult {
        private int maxLevel;
        private List<String> hits = new ArrayList<>();
        private String masked;
    }
}
