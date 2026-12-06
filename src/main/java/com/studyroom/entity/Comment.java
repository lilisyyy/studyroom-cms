package com.studyroom.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long contentId;
    private Long userId;
    private Long parentId;
    private String content;
    private Integer sensitiveLevel;
    private BigDecimal sentimentScore;
    private String sentimentLabel;
    private Integer status;
    private String warningReason;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
