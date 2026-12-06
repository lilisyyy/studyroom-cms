package com.studyroom.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("content_like")
public class ContentLike {
    @TableId
    private Long id;
    private Long userId;
    private Long contentId;
    private LocalDateTime createTime;
}
