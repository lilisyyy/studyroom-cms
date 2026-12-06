package com.studyroom.controller;

import com.studyroom.common.Result;
import com.studyroom.security.CurrentUser;
import com.studyroom.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/comment")
public class CommentController {

    @Autowired private CommentService commentService;
    @Autowired private CurrentUser currentUser;

    @PostMapping("/add")
    public Result<?> add(@RequestParam Long contentId,
                         @RequestParam String content,
                         @RequestParam(required = false, defaultValue = "0") Long parentId) {
        Long uid = currentUser.id();
        if (uid == null) return Result.fail(401, "请先登录");
        return commentService.add(contentId, uid, content, parentId);
    }

    @PostMapping("/status/{id}")
    public Result<?> status(@PathVariable Long id, @RequestParam Integer status) {
        if (!currentUser.isAdmin()) return Result.fail(403, "无权限操作");
        commentService.setStatus(id, status);
        return Result.ok(status == 1 ? "已放行" : "已隐藏");
    }

    @PostMapping("/delete/{id}")
    public Result<?> delete(@PathVariable Long id) {
        if (!currentUser.isAdmin()) return Result.fail(403, "无权限操作");
        commentService.delete(id);
        return Result.ok("删除成功");
    }
}
