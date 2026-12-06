package com.studyroom.controller;

import com.studyroom.common.Result;
import com.studyroom.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired private DashboardService dashboardService;

    @GetMapping("/data")
    public Result<?> data() {
        return Result.ok(dashboardService.all());
    }
}
