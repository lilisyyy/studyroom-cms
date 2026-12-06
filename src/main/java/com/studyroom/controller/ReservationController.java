package com.studyroom.controller;

import com.studyroom.common.Result;
import com.studyroom.security.CurrentUser;
import com.studyroom.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;

@RestController
@RequestMapping("/api/reservation")
public class ReservationController {

    @Autowired private ReservationService reservationService;
    @Autowired private CurrentUser currentUser;

    @PostMapping("/create")
    public Result<?> create(@RequestParam Long seatId,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime start,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime end) {
        Long uid = currentUser.id();
        if (uid == null) return Result.fail(401, "请先登录");
        return reservationService.create(uid, seatId, date, start, end);
    }

    @PostMapping("/checkIn/{id}")
    public Result<?> checkIn(@PathVariable Long id) {
        Long uid = currentUser.id();
        if (uid == null) return Result.fail(401, "请先登录");
        return reservationService.checkIn(id, uid);
    }

    @PostMapping("/cancel/{id}")
    public Result<?> cancel(@PathVariable Long id) {
        Long uid = currentUser.id();
        if (uid == null) return Result.fail(401, "请先登录");
        return reservationService.cancel(id, uid, currentUser.isAdmin());
    }

    @GetMapping("/busy")
    public Result<?> busy(@RequestParam Long seatId,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(reservationService.busySlots(seatId, date));
    }
}
