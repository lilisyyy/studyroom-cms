package com.studyroom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.common.Result;
import com.studyroom.entity.Reservation;
import com.studyroom.entity.Seat;
import com.studyroom.entity.StudyRoom;
import com.studyroom.mapper.ReservationMapper;
import com.studyroom.mapper.SeatMapper;
import com.studyroom.mapper.StudyRoomMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    @Autowired private ReservationMapper reservationMapper;
    @Autowired private SeatMapper seatMapper;
    @Autowired private StudyRoomMapper roomMapper;
    @Autowired private SysUserService userService;
    @Autowired private StudyRoomService roomService;

    @Value("${studyroom.max-reserve-hours:4}") private int maxHours;
    @Value("${studyroom.check-in-grace:15}") private int graceMinutes;

    /** 创建预约：含座位状态、时间合法性与时段冲突检测 */
    public Result<Reservation> create(Long userId, Long seatId, LocalDate date, LocalTime start, LocalTime end) {
        if (date == null || start == null || end == null) {
            return Result.fail("请填写完整的预约信息");
        }
        if (date.isBefore(LocalDate.now())) {
            return Result.fail("不能预约过去的日期");
        }
        if (!end.isAfter(start)) {
            return Result.fail("结束时间必须晚于开始时间");
        }
        long hours = Duration.between(start, end).toMinutes() / 60;
        if (hours < 1) {
            return Result.fail("单次预约至少1小时");
        }
        if (hours > maxHours) {
            return Result.fail("单次预约不能超过" + maxHours + "小时");
        }

        Seat seat = seatMapper.selectById(seatId);
        if (seat == null || seat.getStatus() == null || seat.getStatus() != 1) {
            return Result.fail("该座位暂不可用");
        }

        // 时段冲突：已预约/已签到/已完成 且 时间段重叠
        Long conflict = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getSeatId, seatId)
                .eq(Reservation::getReserveDate, date)
                .in(Reservation::getStatus, Arrays.asList("PENDING", "CHECKED_IN", "COMPLETED"))
                .lt(Reservation::getStartTime, end)
                .gt(Reservation::getEndTime, start));
        if (conflict != null && conflict > 0) {
            return Result.fail("该座位在所选时段已被预约，请更换座位或时段");
        }

        StudyRoom room = roomMapper.selectById(seat.getRoomId());
        Reservation r = new Reservation();
        r.setUserId(userId);
        r.setSeatId(seatId);
        r.setRoomId(seat.getRoomId());
        r.setReserveDate(date);
        r.setStartTime(start);
        r.setEndTime(end);
        r.setStatus("PENDING");
        r.setFee(room != null && room.getPricePerHour() != null
                ? room.getPricePerHour().multiply(BigDecimal.valueOf(hours)) : BigDecimal.ZERO);
        reservationMapper.insert(r);
        return Result.ok("预约成功", r);
    }

    /** 签到 */
    public Result<?> checkIn(Long id, Long userId) {
        Reservation r = reservationMapper.selectById(id);
        if (r == null) return Result.fail("预约记录不存在");
        if (!r.getUserId().equals(userId)) return Result.fail("无权操作他人预约");
        if (!"PENDING".equals(r.getStatus())) return Result.fail("当前状态不可签到");
        LocalDate today = LocalDate.now();
        if (!today.equals(r.getReserveDate())) return Result.fail("仅在预约当天可以签到");
        LocalTime now = LocalTime.now();
        LocalTime earliest = r.getStartTime().minusMinutes(graceMinutes);
        if (now.isBefore(earliest) || now.isAfter(r.getEndTime())) {
            return Result.fail("签到时间应在 " + earliest + " 至 " + r.getEndTime() + " 之间");
        }
        r.setStatus("CHECKED_IN");
        r.setCheckInTime(LocalDateTime.now());
        reservationMapper.updateById(r);
        userService.addPoints(userId, 10);
        return Result.ok("签到成功，获得10积分");
    }

    /** 取消预约 */
    public Result<?> cancel(Long id, Long userId, boolean admin) {
        Reservation r = reservationMapper.selectById(id);
        if (r == null) return Result.fail("预约记录不存在");
        if (!admin && !r.getUserId().equals(userId)) return Result.fail("无权操作他人预约");
        if (!"PENDING".equals(r.getStatus())) return Result.fail("当前状态不可取消");
        r.setStatus("CANCELLED");
        reservationMapper.updateById(r);
        return Result.ok("已取消预约");
    }

    /** 定时任务：超时未签到自动置为 TIMEOUT，已签到且结束置为 COMPLETED */
    @Scheduled(fixedDelay = 600000, initialDelay = 30000)
    public void timeoutJob() {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        List<Reservation> list = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .in(Reservation::getStatus, Arrays.asList("PENDING", "CHECKED_IN"))
                .le(Reservation::getReserveDate, today));
        for (Reservation r : list) {
            boolean ended = r.getReserveDate().isBefore(today)
                    || !r.getEndTime().isAfter(now);
            if (!ended) continue;
            if ("PENDING".equals(r.getStatus())) {
                r.setStatus("TIMEOUT");
            } else {
                r.setStatus("COMPLETED");
                userService.addPoints(r.getUserId(), 5);
            }
            reservationMapper.updateById(r);
        }
    }

    public List<Reservation> listByUser(Long userId) {
        return reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getUserId, userId)
                .orderByDesc(Reservation::getReserveDate, Reservation::getStartTime));
    }

    public List<Reservation> listAll() {
        return reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .orderByDesc(Reservation::getCreateTime));
    }

    public Reservation getById(Long id) {
        return reservationMapper.selectById(id);
    }

    public long countToday() {
        return reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getReserveDate, LocalDate.now()));
    }

    public long countAll() {
        return reservationMapper.selectCount(null);
    }

    /** 近7天预约趋势 */
    public List<Map<String, Object>> trend7Days() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            Map<String, Object> m = new HashMap<>();
            m.put("date", d.toString().substring(5));
            m.put("value", reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getReserveDate, d)));
            result.add(m);
        }
        return result;
    }

    /** 各自习室预约量 */
    public List<Map<String, Object>> roomUsage() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (StudyRoom room : roomService.listAll()) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", room.getName().replace("自习室", ""));
            m.put("value", reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getRoomId, room.getId())));
            result.add(m);
        }
        return result;
    }

    /** 预约状态分布 */
    public List<Map<String, Object>> statusDistribution() {
        String[] statuses = {"PENDING", "CHECKED_IN", "COMPLETED", "CANCELLED", "TIMEOUT"};
        String[] labels = {"待签到", "已签到", "已完成", "已取消", "已超时"};
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < statuses.length; i++) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", labels[i]);
            m.put("value", reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getStatus, statuses[i])));
            result.add(m);
        }
        return result;
    }

    /** 查询某座位某日期的已占用时段（供前端置灰） */
    public List<Map<String, Object>> busySlots(Long seatId, LocalDate date) {
        List<Reservation> list = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getSeatId, seatId)
                .eq(Reservation::getReserveDate, date)
                .in(Reservation::getStatus, Arrays.asList("PENDING", "CHECKED_IN", "COMPLETED")));
        return list.stream().map(r -> {
            Map<String, Object> m = new HashMap<>();
            m.put("start", r.getStartTime().toString());
            m.put("end", r.getEndTime().toString());
            return m;
        }).collect(Collectors.toList());
    }
}
