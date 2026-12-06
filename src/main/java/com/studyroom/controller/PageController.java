package com.studyroom.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.studyroom.entity.*;
import com.studyroom.security.CurrentUser;
import com.studyroom.service.*;
import com.studyroom.service.intelligent.QualityScoreService;
import com.studyroom.service.intelligent.RecommendationService;
import com.studyroom.service.intelligent.SmartQAService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/** 页面路由控制器 */
@Controller
public class PageController {

    @Autowired private StudyRoomService roomService;
    @Autowired private ReservationService reservationService;
    @Autowired private ContentService contentService;
    @Autowired private CommentService commentService;
    @Autowired private NoticeService noticeService;
    @Autowired private SysUserService userService;
    @Autowired private CurrentUser currentUser;
    @Autowired private RecommendationService recommendationService;
    @Autowired private SmartQAService qaService;
    @Autowired private QualityScoreService qualityScoreService;
    @Autowired private com.studyroom.service.intelligent.SensitiveWordService sensitiveWordService;

    @GetMapping({"/", "/index"})
    public String index(Model model) {
        model.addAttribute("rooms", roomService.listOpen());
        model.addAttribute("notices", noticeService.listTop(6));
        Long uid = currentUser.id();
        List<Content> recommended = uid == null
                ? contentService.topQuality(4)
                : recommendationService.recommendForUser(uid, 4);
        model.addAttribute("recommends", recommended);
        model.addAttribute("hotQuestions", qaService.hotQuestions(5));
        model.addAttribute("stats", Map.of(
                "rooms", roomService.listOpen().size(),
                "contents", contentService.countPublished(),
                "users", userService.countUsers(),
                "reservations", reservationService.countAll()));
        model.addAttribute("user", currentUser.get());
        return "index";
    }

    @GetMapping("/rooms")
    public String rooms(Model model) {
        model.addAttribute("rooms", roomService.listAll());
        model.addAttribute("user", currentUser.get());
        return "rooms";
    }

    @GetMapping("/room/{id}")
    public String roomDetail(@PathVariable Long id, Model model) {
        StudyRoom room = roomService.getById(id);
        if (room == null) return "redirect:/rooms";
        model.addAttribute("room", room);
        model.addAttribute("seats", roomService.seatsOfRoom(id));
        model.addAttribute("today", LocalDate.now().toString());
        model.addAttribute("user", currentUser.get());
        return "room-detail";
    }

    @GetMapping("/content")
    public String contentList(@RequestParam(required = false) String keyword,
                              @RequestParam(required = false) String category,
                              @RequestParam(defaultValue = "1") int page, Model model) {
        Page<Content> pageData = contentService.pagePublished(page, 9, keyword, category);
        model.addAttribute("page", pageData);
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", category);
        model.addAttribute("categories", Arrays.asList("考研交流", "学习笔记", "经验分享", "问题反馈", "生活随笔", "生活健康"));
        model.addAttribute("recommends", contentService.topQuality(5));
        model.addAttribute("user", currentUser.get());
        return "content-list";
    }

    @GetMapping("/content/publish")
    public String publishPage(Model model) {
        model.addAttribute("user", currentUser.get());
        return "content-publish";
    }

    @GetMapping("/content/{id}")
    public String contentDetail(@PathVariable Long id, Model model) {
        Content c = contentService.view(id);
        if (c == null) return "redirect:/content";
        model.addAttribute("content", c);
        model.addAttribute("author", userService.getById(c.getUserId()));
        model.addAttribute("comments", commentService.listByContent(id));
        model.addAttribute("userMap", userMap());
        model.addAttribute("similar", recommendationService.recommendSimilar(id, 5));
        model.addAttribute("qualityDetail", qualityScoreService.detail(
                c.getTitle(), c.getSummary(), c.getContent(), c.getTags(), c.getCoverImage()));
        model.addAttribute("user", currentUser.get());
        return "content-detail";
    }

    @GetMapping("/qa")
    public String qa(Model model) {
        model.addAttribute("hotQuestions", qaService.hotQuestions(8));
        model.addAttribute("user", currentUser.get());
        return "qa";
    }

    @GetMapping("/notice")
    public String notices(Model model) {
        model.addAttribute("notices", noticeService.listAll());
        model.addAttribute("user", currentUser.get());
        return "notice-list";
    }

    @GetMapping("/notice/{id}")
    public String noticeDetail(@PathVariable Long id, Model model) {
        model.addAttribute("notice", noticeService.getById(id));
        model.addAttribute("user", currentUser.get());
        return "notice-detail";
    }

    @GetMapping("/my/reservations")
    public String myReservations(Model model) {
        Long uid = currentUser.id();
        model.addAttribute("list", uid == null ? List.of() : reservationService.listByUser(uid));
        model.addAttribute("rooms", roomService.listAll());
        model.addAttribute("roomMap", roomMap());
        model.addAttribute("user", currentUser.get());
        return "my-reservations";
    }

    @GetMapping("/my/content")
    public String myContent(Model model) {
        Long uid = currentUser.id();
        model.addAttribute("list", uid == null ? List.of() : contentService.listByUser(uid));
        model.addAttribute("user", currentUser.get());
        return "my-content";
    }

    @GetMapping("/my/profile")
    public String profile(Model model) {
        SysUser u = currentUser.get();
        model.addAttribute("user", u);
        if (u != null) {
            model.addAttribute("reservationCount", reservationService.listByUser(u.getId()).size());
            model.addAttribute("contentCount", contentService.listByUser(u.getId()).size());
        }
        return "profile";
    }

    // ===== 管理后台 =====
    @GetMapping("/admin")
    public String adminIndex(Model model) {
        model.addAttribute("user", currentUser.get());
        model.addAttribute("pending", contentService.listPending());
        model.addAttribute("warnings", commentService.listWarnings());
        return "admin/index";
    }

    @GetMapping("/admin/content")
    public String adminContent(Model model) {
        model.addAttribute("list", contentService.listAll());
        model.addAttribute("userMap", userMap());
        model.addAttribute("user", currentUser.get());
        return "admin/content";
    }

    @GetMapping("/admin/comments")
    public String adminComments(Model model) {
        model.addAttribute("list", commentService.listAll());
        model.addAttribute("userMap", userMap());
        model.addAttribute("user", currentUser.get());
        return "admin/comments";
    }

    @GetMapping("/admin/words")
    public String adminWords(Model model) {
        model.addAttribute("stats", sensitiveWordService.wordCount());
        model.addAttribute("user", currentUser.get());
        return "admin/words";
    }

    @GetMapping("/admin/reservations")
    public String adminReservations(Model model) {
        model.addAttribute("list", reservationService.listAll());
        model.addAttribute("userMap", userMap());
        model.addAttribute("roomMap", roomMap());
        model.addAttribute("user", currentUser.get());
        return "admin/reservations";
    }

    @GetMapping("/admin/system")
    public String adminSystem(Model model) {
        model.addAttribute("users", userService.listUsers());
        model.addAttribute("rooms", roomService.listAll());
        model.addAttribute("notices", noticeService.listAll());
        model.addAttribute("user", currentUser.get());
        return "admin/system";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("user", currentUser.get());
        return "dashboard";
    }

    private Map<Long, String> userMap() {
        Map<Long, String> map = new HashMap<>();
        for (SysUser u : userService.listUsers()) map.put(u.getId(),
                u.getRealName() == null ? u.getUsername() : u.getRealName());
        return map;
    }

    private Map<Long, String> roomMap() {
        Map<Long, String> map = new HashMap<>();
        for (StudyRoom r : roomService.listAll()) map.put(r.getId(), r.getName());
        return map;
    }
}
