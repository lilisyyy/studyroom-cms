package com.studyroom.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notice")
public class Notice {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String content;
    private String type;
    private Long adminId;
    private Integer topFlag;
    private Integer viewCount;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
