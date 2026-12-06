package com.studyroom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.studyroom.common.Result;
import com.studyroom.entity.Content;
import com.studyroom.entity.ContentLike;
import com.studyroom.mapper.ContentLikeMapper;
import com.studyroom.mapper.ContentMapper;
import com.studyroom.service.intelligent.QualityScoreService;
import com.studyroom.service.intelligent.SensitiveWordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;

@Service
public class ContentService {

    @Autowired private ContentMapper contentMapper;
    @Autowired private ContentLikeMapper contentLikeMapper;
    @Autowired private SensitiveWordService sensitiveWordService;
    @Autowired private QualityScoreService qualityScoreService;

    /** 发布内容：自动敏感词检测 + 质量评分 + 智能审核分流 */
    public Result<Content> publish(Long userId, String title, String summary, String body,
                                   String category, String tags, String coverImage) {
        if (!StringUtils.hasText(title) || !StringUtils.hasText(body)) {
            return Result.fail("标题和正文不能为空");
        }
        int level = sensitiveWordService.maxLevel(title + " " + summary + " " + body);
        double score = qualityScoreService.score(title, summary, body, tags, coverImage);

        Content c = new Content();
        c.setUserId(userId);
        c.setTitle(title.trim());
        c.setSummary(summary);
        c.setContent(body);
        c.setCategory(category);
        c.setTags(tags);
        c.setCoverImage(coverImage);
        c.setQualityScore(BigDecimal.valueOf(score).setScale(2, java.math.RoundingMode.HALF_UP));
        c.setViewCount(0);
        c.setLikeCount(0);
        c.setCommentCount(0);

        if (level >= 2) {
            c.setStatus("PENDING");
            c.setReason("检测到等级" + level + "敏感词，需人工审核");
        } else if (score >= 60) {
            c.setStatus("PUBLISHED");
            c.setReason("智能审核通过，质量评分" + score);
        } else {
            c.setStatus("PENDING");
            c.setReason("质量评分低于60分，需人工复核");
        }
        contentMapper.insert(c);
        return Result.ok(c);
    }

    public Page<Content> pagePublished(int page, int size, String keyword, String category) {
        LambdaQueryWrapper<Content> qw = new LambdaQueryWrapper<Content>()
                .eq(Content::getStatus, "PUBLISHED");
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(Content::getTitle, keyword)
                    .or().like(Content::getSummary, keyword)
                    .or().like(Content::getTags, keyword));
        }
        if (StringUtils.hasText(category)) {
            qw.eq(Content::getCategory, category);
        }
        qw.orderByDesc(Content::getQualityScore, Content::getCreateTime);
        return contentMapper.selectPage(new Page<>(page, size), qw);
    }

    public List<Content> listPublished() {
        return contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .eq(Content::getStatus, "PUBLISHED")
                .orderByDesc(Content::getCreateTime));
    }

    public List<Content> listPending() {
        return contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .eq(Content::getStatus, "PENDING")
                .orderByAsc(Content::getCreateTime));
    }

    public List<Content> listAll() {
        return contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .orderByDesc(Content::getCreateTime));
    }

    public List<Content> listByUser(Long userId) {
        return contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .eq(Content::getUserId, userId)
                .orderByDesc(Content::getCreateTime));
    }

    public Content getById(Long id) {
        return contentMapper.selectById(id);
    }

    /** 查看详情并增加浏览量 */
    public Content view(Long id) {
        Content c = contentMapper.selectById(id);
        if (c != null) {
            c.setViewCount((c.getViewCount() == null ? 0 : c.getViewCount()) + 1);
            contentMapper.updateById(c);
        }
        return c;
    }

    public void audit(Long id, boolean pass, String reason) {
        Content c = contentMapper.selectById(id);
        if (c == null) return;
        c.setStatus(pass ? "PUBLISHED" : "REJECTED");
        c.setReason(reason);
        contentMapper.updateById(c);
    }

    /** 当前用户是否已点赞 */
    public boolean isLiked(Long contentId, Long userId) {
        if (userId == null || contentId == null) return false;
        return contentLikeMapper.selectCount(new LambdaQueryWrapper<ContentLike>()
                .eq(ContentLike::getUserId, userId)
                .eq(ContentLike::getContentId, contentId)) > 0;
    }

    /**
     * 点赞（一人一赞）：首次点赞写入记录并 +1，重复点赞不计数。
     * 返回 true=点赞成功，false=已点赞过。
     */
    public boolean like(Long id, Long userId) {
        if (userId == null || id == null) return false;
        if (isLiked(id, userId)) return false;
        Content c = contentMapper.selectById(id);
        if (c == null) return false;
        ContentLike like = new ContentLike();
        like.setUserId(userId);
        like.setContentId(id);
        like.setCreateTime(java.time.LocalDateTime.now());
        contentLikeMapper.insert(like);
        c.setLikeCount((c.getLikeCount() == null ? 0 : c.getLikeCount()) + 1);
        contentMapper.updateById(c);
        return true;
    }

    public void updateCommentCount(Long contentId, int delta) {
        Content c = contentMapper.selectById(contentId);
        if (c != null) {
            c.setCommentCount(Math.max(0, (c.getCommentCount() == null ? 0 : c.getCommentCount()) + delta));
            contentMapper.updateById(c);
        }
    }

    public void delete(Long id) {
        contentMapper.deleteById(id);
    }

    public long countPublished() {
        return contentMapper.selectCount(new LambdaQueryWrapper<Content>().eq(Content::getStatus, "PUBLISHED"));
    }

    public long countPending() {
        return contentMapper.selectCount(new LambdaQueryWrapper<Content>().eq(Content::getStatus, "PENDING"));
    }

    /** 内容分类分布（大屏用） */
    public List<Map<String, Object>> categoryStats() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Content c : contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .eq(Content::getStatus, "PUBLISHED").select(Content::getCategory))) {
            Map<String, Object> exist = result.stream()
                    .filter(m -> c.getCategory().equals(m.get("name"))).findFirst().orElse(null);
            if (exist != null) {
                exist.put("value", ((Integer) exist.get("value")) + 1);
            } else {
                Map<String, Object> m = new HashMap<>();
                m.put("name", c.getCategory());
                m.put("value", 1);
                result.add(m);
            }
        }
        return result;
    }

    /** 高质量内容 TOP N（大屏用） */
    public List<Content> topQuality(int n) {
        return contentMapper.selectList(new LambdaQueryWrapper<Content>()
                .eq(Content::getStatus, "PUBLISHED")
                .orderByDesc(Content::getQualityScore)
                .last("LIMIT " + n));
    }
}
