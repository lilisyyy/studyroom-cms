package com.studyroom.service.intelligent;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 内容质量评分服务
 * 从标题、正文、结构、摘要、标签、封面、内容丰富度、敏感词八个维度综合打分（满分100）。
 */
@Service
public class QualityScoreService {

    /** 综合评分 */
    public double score(String title, String summary, String body, String tags, String cover) {
        Map<String, Double> d = detail(title, summary, body, tags, cover);
        return d.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    /** 各维度评分（可用于前端雷达图/明细展示） */
    public Map<String, Double> detail(String title, String summary, String body, String tags, String cover) {
        Map<String, Double> m = new LinkedHashMap<>();
        title = title == null ? "" : title.trim();
        summary = summary == null ? "" : summary.trim();
        body = body == null ? "" : body.trim();
        tags = tags == null ? "" : tags.trim();

        // 1. 标题质量 15分
        int t = title.length();
        m.put("标题规范", (double) (t >= 8 && t <= 40 ? 15 : (t >= 4 ? 10 : (t > 0 ? 5 : 0))));

        // 2. 正文篇幅 25分
        int b = body.length();
        m.put("内容充实", (double) (b >= 150 && b <= 3000 ? 25 : (b >= 80 ? 18 : (b >= 30 ? 10 : (b > 0 ? 4 : 0)))));

        // 3. 结构层次 12分
        int paragraphs = body.isEmpty() ? 0 : body.split("[\\r\\n]+").length;
        int sentences = count(body, '。') + count(body, '！') + count(body, '？') + count(body, '.');
        m.put("结构层次", (double) (paragraphs >= 3 ? 12 : (paragraphs >= 2 ? 8 : (paragraphs == 1 && sentences >= 3 ? 6 : 3))));

        // 4. 摘要完整度 10分
        m.put("摘要完整", (double) (summary.length() >= 15 ? 10 : (summary.length() >= 5 ? 6 : (summary.isEmpty() ? 0 : 3))));

        // 5. 标签相关性 10分
        int tagCount = tags.isEmpty() ? 0 : tags.split("[,，、]").length;
        m.put("标签丰富", (double) (tagCount >= 3 ? 10 : (tagCount == 2 ? 7 : (tagCount == 1 ? 4 : 0))));

        // 6. 配图 5分
        m.put("图文并茂", (cover != null && !cover.trim().isEmpty()) ? 5.0 : 0.0);

        // 7. 语言表现力 13分（标点、数据、长度多样性）
        int richness = 0;
        if (sentences >= 3) richness += 4;
        if (body.matches(".*\\d.*")) richness += 3;
        if (body.contains("：") || body.contains(":")) richness += 3;
        double uniqueRatio = body.isEmpty() ? 0 : (double) body.chars().distinct().count() / body.length();
        if (uniqueRatio > 0.25) richness += 3;
        m.put("表达丰富", (double) richness);

        // 8. 规范扣分 10分起评（满分10，按敏感词等级扣分）
        String all = title + summary + body;
        int level = 0;
        for (String w : new String[]{"垃圾", "傻逼", "广告", "加微信", "诈骗", "赌博", "色情", "私聊", "骗子", "差评"}) {
            if (all.contains(w)) level = Math.max(level, w.length() > 2 ? 2 : 1);
        }
        int norm = 10 - level * 4;
        m.put("规范合规", (double) Math.max(0, norm));

        return m;
    }

    private int count(String s, char c) {
        int n = 0;
        for (char x : s.toCharArray()) if (x == c) n++;
        return n;
    }
}
