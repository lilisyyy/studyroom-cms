package com.studyroom.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sentiment_word")
public class SentimentWord {
    @TableId
    private Long id;
    private String word;
    private BigDecimal score;
    private LocalDateTime createTime;
}
