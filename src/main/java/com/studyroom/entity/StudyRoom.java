package com.studyroom.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("study_room")
public class StudyRoom {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String location;
    private String floor;
    private Integer capacity;
    private String description;
    private String coverImage;
    private String openTime;
    private String closeTime;
    private BigDecimal pricePerHour;
    private BigDecimal rating;
    private Integer status;
    private LocalDateTime createTime;
    @TableLogic
    private Integer deleted;
}
