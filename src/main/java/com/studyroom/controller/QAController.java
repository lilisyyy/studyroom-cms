package com.studyroom.controller;

import com.studyroom.common.Result;
import com.studyroom.service.intelligent.SmartQAService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/qa")
public class QAController {

    @Autowired private SmartQAService qaService;

    @PostMapping("/ask")
    public Result<?> ask(@RequestParam String question) {
        return Result.ok(qaService.ask(question));
    }

    @GetMapping("/hot")
    public Result<?> hot() {
        return Result.ok(qaService.hotQuestions(8));
    }

    /** 管理员刷新知识库缓存 */
    @PostMapping("/reload")
    public Result<?> reload() {
        qaService.reload();
        return Result.ok("知识库已刷新");
    }
}
