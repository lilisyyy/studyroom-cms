package com.studyroom.controller;

import com.studyroom.common.Result;
import com.studyroom.security.CurrentUser;
import com.studyroom.service.ContentService;
import com.studyroom.service.intelligent.RecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/content")
public class ContentController {

    @Autowired private ContentService contentService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private CurrentUser currentUser;

    @PostMapping("/publish")
    public Result<?> publish(@RequestParam String title,
                             @RequestParam(required = false) String summary,
                             @RequestParam String content,
                             @RequestParam(required = false) String category,
                             @RequestParam(required = false) String tags,
                             @RequestParam(required = false) String coverImage) {
        Long uid = currentUser.id();
        if (uid == null) return Result.fail(401, "请先登录");
        return contentService.publish(uid, title, summary, content, category, tags, coverImage);
    }

    @PostMapping("/audit/{id}")
    public Result<?> audit(@PathVariable Long id,
                              @RequestParam boolean pass,
                              @RequestParam(required = false) String reason) {
        if (!currentUser.isAdmin()) return Result.fail(403, "无权限操作");
        contentService.audit(id, pass, reason);
        return Result.ok(pass ? "审核通过" : "已驳回");
    }

    @PostMapping("/like/{id}")
    public Result<?> like(@PathVariable Long id) {
        Long uid = currentUser.id();
        if (uid == null) return Result.fail(401, "请先登录后再点赞");
        boolean ok = contentService.like(id, uid);
        com.studyroom.entity.Content c = contentService.getById(id);
        int count = c == null || c.getLikeCount() == null ? 0 : c.getLikeCount();
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("liked", ok);
        data.put("count", count);
        return Result.ok(ok ? "点赞成功" : "你已经点赞过了", data);
    }

    /** 查询当前登录用户是否已点赞该内容（未登录返回 false） */
    @GetMapping("/liked/{id}")
    public Result<?> liked(@PathVariable Long id) {
        Long uid = currentUser.id();
        return Result.ok(contentService.isLiked(id, uid));
    }

    @PostMapping("/favorite/{id}")
    public Result<?> favorite(@PathVariable Long id) {
        Long uid = currentUser.id();
        if (uid == null) return Result.fail(401, "请先登录");
        boolean ok = recommendationService.favorite(uid, id);
        return ok ? Result.ok("收藏成功，推荐已更新") : Result.ok("已收藏过该内容");
    }

    @PostMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        if (!currentUser.isAdmin()) return Result.fail(403, "无权限操作");
        contentService.delete(id);
        return Result.ok("删除成功");
    }
}
