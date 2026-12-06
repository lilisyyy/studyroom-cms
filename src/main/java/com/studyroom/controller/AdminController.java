package com.studyroom.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.common.Result;
import com.studyroom.entity.Notice;
import com.studyroom.entity.StudyRoom;
import com.studyroom.entity.SensitiveWord;
import com.studyroom.mapper.NoticeMapper;
import com.studyroom.mapper.SensitiveWordMapper;
import com.studyroom.mapper.StudyRoomMapper;
import com.studyroom.security.CurrentUser;
import com.studyroom.service.NoticeService;
import com.studyroom.service.StudyRoomService;
import com.studyroom.service.SysUserService;
import com.studyroom.service.intelligent.SensitiveWordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired private CurrentUser currentUser;
    @Autowired private SysUserService userService;
    @Autowired private StudyRoomService roomService;
    @Autowired private NoticeService noticeService;
    @Autowired private SensitiveWordService sensitiveWordService;
    @Autowired private SensitiveWordMapper wordMapper;
    @Autowired private StudyRoomMapper roomMapper;

    private Result<?> guard() {
        return currentUser.isAdmin() ? null : Result.fail(403, "无权限操作");
    }

    @PostMapping("/user/status/{id}")
    public Result<?> userStatus(@PathVariable Long id, @RequestParam Integer status) {
        Result<?> g = guard(); if (g != null) return g;
        userService.updateStatus(id, status);
        return Result.ok();
    }

    @PostMapping("/room/save")
    public Result<?> roomSave(StudyRoom room) {
        Result<?> g = guard(); if (g != null) return g;
        roomService.save(room);
        return Result.ok("保存成功");
    }

    @PostMapping("/room/delete/{id}")
    public Result<?> roomDelete(@PathVariable Long id) {
        Result<?> g = guard(); if (g != null) return g;
        roomService.delete(id);
        return Result.ok("删除成功");
    }

    @PostMapping("/notice/add")
    public Result<?> noticeAdd(@RequestParam String title,
                                  @RequestParam String content,
                                  @RequestParam(required = false, defaultValue = "系统通知") String type,
                                  @RequestParam(required = false, defaultValue = "0") Integer topFlag) {
        Result<?> g = guard(); if (g != null) return g;
        Notice n = new Notice();
        n.setTitle(title); n.setContent(content); n.setType(type); n.setTopFlag(topFlag);
        n.setAdminId(currentUser.id()); n.setViewCount(0);
        noticeService.add(n);
        return Result.ok("公告发布成功");
    }

    @PostMapping("/notice/delete/{id}")
    public Result<?> noticeDelete(@PathVariable Long id) {
        Result<?> g = guard(); if (g != null) return g;
        noticeService.delete(id);
        return Result.ok("删除成功");
    }

    @PostMapping("/words/add")
    public Result<?> wordAdd(@RequestParam String word,
                                @RequestParam Integer level,
                                @RequestParam(required = false) String category) {
        Result<?> g = guard(); if (g != null) return g;
        if (word == null || word.trim().isEmpty()) return Result.fail("敏感词不能为空");
        if (level == null || level < 1 || level > 3) return Result.fail("等级必须为1-3");
        sensitiveWordService.addWord(word.trim(), level, category);
        return Result.ok("敏感词已添加，词库已刷新");
    }

    @GetMapping("/words/list")
    public Result<?> wordList() {
        Result<?> g = guard(); if (g != null) return g;
        List<SensitiveWord> list = wordMapper.selectList(new LambdaQueryWrapper<SensitiveWord>()
                .orderByDesc(SensitiveWord::getLevel, SensitiveWord::getId));
        return Result.ok(list);
    }

    @PostMapping("/words/check")
    public Result<?> wordCheck(@RequestParam String text) {
        return Result.ok(sensitiveWordService.check(text));
    }

    @GetMapping("/rooms")
    public Result<?> rooms() {
        return Result.ok(roomMapper.selectList(null));
    }
}
