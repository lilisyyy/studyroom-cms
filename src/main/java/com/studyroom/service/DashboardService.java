package com.studyroom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.entity.Content;
import com.studyroom.entity.Comment;
import com.studyroom.entity.QaKnowledge;
import com.studyroom.entity.Reservation;
import com.studyroom.entity.Seat;
import com.studyroom.mapper.CommentMapper;
import com.studyroom.mapper.QaKnowledgeMapper;
import com.studyroom.mapper.ReservationMapper;
import com.studyroom.mapper.SeatMapper;
import com.studyroom.service.intelligent.QualityScoreService;
import com.studyroom.service.intelligent.RecommendationService;
import com.studyroom.service.intelligent.SmartQAService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

/** 可视化大屏数据聚合服务 */
@Service
public class DashboardService {

    @Autowired private ReservationMapper reservationMapper;
    @Autowired private SeatMapper seatMapper;
    @Autowired private CommentMapper commentMapper;
    @Autowired private QaKnowledgeMapper qaMapper;
    @Autowired private ReservationService reservationService;
    @Autowired private ContentService contentService;
    @Autowired private CommentService commentService;
    @Autowired private SysUserService userService;
    @Autowired private SmartQAService qaService;
    @Autowired private RecommendationService recommendationService;

    public Map<String, Object> all() {
        Map<String, Object> data = new HashMap<>();

        // ===== KPI 指标 =====
        Map<String, Object> kpi = new HashMap<>();
        kpi.put("todayReservations", reservationService.countToday());
        kpi.put("totalReservations", reservationService.countAll());
        kpi.put("todayCheckIns", reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getReserveDate, LocalDate.now())
                .eq(Reservation::getStatus, "CHECKED_IN")));
        kpi.put("users", userService.countUsers());
        kpi.put("rooms", 4);
        kpi.put("seats", seatMapper.selectCount(null));
        kpi.put("contents", contentService.countPublished());
        kpi.put("pendingContents", contentService.countPending());
        kpi.put("comments", commentMapper.selectCount(null));
        kpi.put("warnings", commentService.countWarnings());
        List<Content> published = contentService.listPublished();
        double avg = published.stream()
                .filter(c -> c.getQualityScore() != null)
                .mapToDouble(c -> c.getQualityScore().doubleValue())
                .average().orElse(0);
        kpi.put("avgQuality", Math.round(avg * 10) / 10.0);
        data.put("kpi", kpi);

        // ===== 图表数据 =====
        data.put("reservationTrend", reservationService.trend7Days());
        data.put("roomUsage", reservationService.roomUsage());
        data.put("reservationStatus", reservationService.statusDistribution());
        data.put("contentCategories", contentService.categoryStats());
        data.put("sentiment", commentService.sentimentStats());
        data.put("sensitivity", commentService.sensitivityStats());
        data.put("commentTrend", commentService.trend7Days());

        // ===== 榜单与预警 =====
        data.put("topContents", contentService.topQuality(6));
        data.put("recommendContents", recommendationService.recommendForUser(2L, 5));
        data.put("warnings", commentService.listWarnings().stream().limit(6).toList());
        data.put("hotQuestions", qaService.hotQuestions(6));

        return data;
    }
}
