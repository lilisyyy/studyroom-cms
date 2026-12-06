package com.studyroom;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 自习室预约服务系统启动类
 */
@SpringBootApplication
@MapperScan("com.studyroom.mapper")
@EnableScheduling
public class StudyRoomApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudyRoomApplication.class, args);
        System.out.println("\n==============================================");
        System.out.println("  自习室预约服务系统 启动成功!");
        System.out.println("  访问地址: http://localhost:8080");
        System.out.println("  管理后台: http://localhost:8080/admin");
        System.out.println("  可视化大屏: http://localhost:8080/dashboard");
        System.out.println("==============================================\n");
    }
}
