package com.studyroom.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("content")
public class Content {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String title;
    private String summary;
    private String content;
    private String category;
    private String tags;
    private String coverImage;
    private String status;
    private BigDecimal qualityScore;
    private Integer viewCount;
    private Integer likeCount;
    private Integer commentCount;
    private String reason;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
