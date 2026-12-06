package com.studyroom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.common.Result;
import com.studyroom.entity.Comment;
import com.studyroom.mapper.CommentMapper;
import com.studyroom.service.intelligent.SentimentService;
import com.studyroom.service.intelligent.SensitiveWordService;
import com.studyroom.service.intelligent.SentimentService.SentimentResult;
import com.studyroom.service.intelligent.SensitiveWordService.WordCheckResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
public class CommentService {

    @Autowired private CommentMapper commentMapper;
    @Autowired private SensitiveWordService sensitiveWordService;
    @Autowired private SentimentService sentimentService;
    @Autowired private ContentService contentService;

    /** 发表评论：自动敏感词分级检测 + 情感分析 + 预警判定 */
    public Result<Comment> add(Long contentId, Long userId, String text, Long parentId) {
        if (text == null || text.trim().isEmpty()) {
            return Result.fail("评论内容不能为空");
        }
        if (contentService.getById(contentId) == null) {
            return Result.fail("内容不存在");
        }

        WordCheckResult wordCheck = sensitiveWordService.check(text);
        SentimentResult sentiment = sentimentService.analyze(text);
        String display = wordCheck.getMasked();

        Comment c = new Comment();
        c.setContentId(contentId);
        c.setUserId(userId);
        c.setParentId(parentId == null ? 0L : parentId);
        c.setContent(display);
        c.setSensitiveLevel(wordCheck.getMaxLevel());
        c.setSentimentScore(BigDecimal.valueOf(sentiment.getScore()).setScale(2, java.math.RoundingMode.HALF_UP));
        c.setSentimentLabel(sentiment.getLabel());
        c.setStatus(1);

        List<String> reasons = new ArrayList<>();
        if (wordCheck.getMaxLevel() >= 2) {
            reasons.add("敏感词等级" + wordCheck.getMaxLevel() + "：" + String.join("、", wordCheck.getHits()));
        } else if (wordCheck.getMaxLevel() == 1 && !wordCheck.getHits().isEmpty()) {
            reasons.add("轻微敏感词：" + String.join("、", wordCheck.getHits()));
        }
        if (sentiment.getScore() <= -1.5) {
            reasons.add("强烈负面情感");
        }
        if (!reasons.isEmpty()) {
            c.setStatus(0);
            c.setWarningReason("原文：" + text + "；预警原因：" + String.join("；", reasons));
        }
        commentMapper.insert(c);
        contentService.updateCommentCount(contentId, 1);

        if (c.getStatus() == 0) {
            return Result.ok("评论已提交，系统检测到潜在风险，需审核后展示", c);
        }
        return Result.ok("评论发表成功", c);
    }

    public List<Comment> listByContent(Long contentId) {
        return commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getContentId, contentId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreateTime));
    }

    public List<Comment> listAll() {
        return commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .orderByDesc(Comment::getCreateTime));
    }

    public List<Comment> listWarnings() {
        return commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getStatus, 0)
                .orderByAsc(Comment::getCreateTime));
    }

    public long countWarnings() {
        return commentMapper.selectCount(new LambdaQueryWrapper<Comment>().eq(Comment::getStatus, 0));
    }

    public void setStatus(Long id, Integer status) {
        Comment c = commentMapper.selectById(id);
        if (c != null) {
            c.setStatus(status);
            commentMapper.updateById(c);
        }
    }

    public void delete(Long id) {
        Comment c = commentMapper.selectById(id);
        if (c != null) {
            contentService.updateCommentCount(c.getContentId(), -1);
        }
        commentMapper.deleteById(id);
    }

    /** 情感分布（大屏用） */
    public List<Map<String, Object>> sentimentStats() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String label : Arrays.asList("正向", "中性", "负向")) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", label);
            m.put("value", commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                    .eq(Comment::getSentimentLabel, label)));
            result.add(m);
        }
        return result;
    }

    /** 敏感等级分布（大屏用） */
    public List<Map<String, Object>> sensitivityStats() {
        List<Map<String, Object>> result = new ArrayList<>();
        String[] labels = {"无", "轻微", "中等", "严重"};
        for (int i = 0; i <= 3; i++) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", labels[i]);
            m.put("value", commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                    .eq(Comment::getSensitiveLevel, i)));
            result.add(m);
        }
        return result;
    }

    /** 评论数量趋势（近7天） */
    public List<Map<String, Object>> trend7Days() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String day = java.time.LocalDate.now().minusDays(i).toString();
            Map<String, Object> m = new HashMap<>();
            m.put("date", day.substring(5));
            m.put("value", commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                    .likeRight(Comment::getCreateTime, day)));
            result.add(m);
        }
        return result;
    }
}
