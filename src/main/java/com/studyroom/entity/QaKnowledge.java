package com.studyroom.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("qa_knowledge")
public class QaKnowledge {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String question;
    private String answer;
    private String keywords;
    private String category;
    private Integer hitCount;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
