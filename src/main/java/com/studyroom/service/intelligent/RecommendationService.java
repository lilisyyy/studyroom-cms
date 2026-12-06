package com.studyroom.service.intelligent;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.entity.Content;
import com.studyroom.entity.UserFavorite;
import com.studyroom.mapper.ContentMapper;
import com.studyroom.mapper.UserFavoriteMapper;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 内容推荐服务
 * 混合推荐：基于标签的协同过滤 + 内容质量 + 热度 + 时效
 */
@Service
public class RecommendationService {

    @Autowired private ContentMapper contentMapper;
    @Autowired private UserFavoriteMapper favoriteMapper;

    /** 收藏内容（同时作为推荐算法的行为数据） */
    public boolean favorite(Long userId, Long contentId) {
        List<UserFavorite> exist = favoriteMapper.selectList(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId).eq(UserFavorite::getContentId, contentId));
        if (!exist.isEmpty()) return false;
        UserFavorite f = new UserFavorite();
        f.setUserId(userId);
        f.setContentId(contentId);
        f.setCreateTime(java.time.LocalDateTime.now());
        favoriteMapper.insert(f);
        return true;
    }

    /** 为指定用户推荐内容 */
    public List<Content> recommendForUser(Long userId, int n) {
        List<Content> all = contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .eq(Content::getStatus, "PUBLISHED"));
        if (all.isEmpty()) return new ArrayList<>();

        Map<String, Double> interest = userInterest(userId, all);
        Set<Long> favorited = favoriteMapper.selectList(new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)).stream()
                .map(UserFavorite::getContentId).collect(Collectors.toSet());

        List<Scored> scored = new ArrayList<>();
        for (Content c : all) {
            if (favorited.contains(c.getId())) continue;
            if (userId != null && userId.equals(c.getUserId())) continue;
            double s = score(c, interest, null);
            scored.add(new Scored(c, s));
        }
        scored.sort((a, b) -> Double.compare(b.score, a.score));
        return scored.stream().limit(n).map(Scored::getContent).collect(Collectors.toList());
    }

    /** 相似内容推荐（内容详情页"猜你喜欢"） */
    public List<Content> recommendSimilar(Long contentId, int n) {
        Content target = contentMapper.selectById(contentId);
        if (target == null) return new ArrayList<>();
        Map<String, Double> interest = new HashMap<>();
        for (String tag : splitTags(target.getTags())) interest.put(tag, 1.0);
        if (target.getCategory() != null) interest.put("CAT:" + target.getCategory(), 1.0);

        List<Content> all = contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .eq(Content::getStatus, "PUBLISHED")
                .ne(Content::getId, contentId));
        List<Scored> scored = new ArrayList<>();
        for (Content c : all) scored.add(new Scored(c, score(c, interest, target)));
        scored.sort((a, b) -> Double.compare(b.score, a.score));
        return scored.stream().limit(n).map(Scored::getContent).collect(Collectors.toList());
    }

    /** 用户兴趣画像：来自收藏内容的标签（权重）+ 分类 */
    private Map<String, Double> userInterest(Long userId, List<Content> all) {
        Map<String, Double> interest = new HashMap<>();
        List<UserFavorite> favors = favoriteMapper.selectList(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId));
        Map<Long, Content> byId = all.stream().collect(Collectors.toMap(Content::getId, c -> c));
        for (UserFavorite f : favors) {
            Content c = byId.get(f.getContentId());
            if (c == null) continue;
            for (String tag : splitTags(c.getTags())) {
                interest.merge(tag, 1.0, Double::sum);
            }
            if (c.getCategory() != null) {
                interest.merge("CAT:" + c.getCategory(), 1.5, Double::sum);
            }
        }
        // 冷启动：无收藏时以全站高质量内容标签作为默认兴趣
        if (interest.isEmpty()) {
            all.stream().sorted((a, b) -> Double.compare(
                    b.getQualityScore().doubleValue(), a.getQualityScore().doubleValue()))
                    .limit(3).forEach(c -> {
                        for (String tag : splitTags(c.getTags())) interest.put(tag, 0.6);
                        if (c.getCategory() != null) interest.put("CAT:" + c.getCategory(), 0.8);
                    });
        }
        // 归一化
        double max = interest.values().stream().max(Double::compare).orElse(1.0);
        if (max > 0) interest.replaceAll((k, v) -> v / max);
        return interest;
    }

    /** 综合打分 */
    private double score(Content c, Map<String, Double> interest, Content target) {
        double s = 0;
        Set<String> tags = splitTags(c.getTags());
        double tagScore = 0;
        for (String t : tags) tagScore += interest.getOrDefault(t, 0.0);
        if (!tags.isEmpty()) tagScore /= tags.size();
        s += Math.min(1.0, tagScore) * 45;

        if (c.getCategory() != null) {
            s += interest.getOrDefault("CAT:" + c.getCategory(), 0.0) * 20;
        }
        if (target != null && c.getCategory() != null && c.getCategory().equals(target.getCategory())) {
            s += 10;
        }
        double q = c.getQualityScore() == null ? 0 : c.getQualityScore().doubleValue();
        s += q * 0.15;
        int popularity = (c.getViewCount() == null ? 0 : c.getViewCount())
                + (c.getLikeCount() == null ? 0 : c.getLikeCount()) * 3;
        s += Math.min(10, Math.log1p(popularity) * 1.6);
        // 时效性：30天内递减
        if (c.getCreateTime() != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(c.getCreateTime(), java.time.LocalDateTime.now());
            s += Math.max(0, 10 - Math.max(0, days) / 3.0);
        }
        return s;
    }

    private Set<String> splitTags(String tags) {
        if (tags == null || tags.trim().isEmpty()) return new HashSet<>();
        return Arrays.stream(tags.split("[,，、]"))
                .map(String::trim).filter(t -> !t.isEmpty()).collect(Collectors.toSet());
    }

    @Data
    private static class Scored {
        private final Content content;
        private final double score;
    }
}
