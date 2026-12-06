-- ============================================================
-- 自习室预约服务系统 数据库初始化脚本
-- MySQL 8.x / 字符集 utf8mb4
-- 默认账号：admin / <your-password> （管理员）， student / <your-password> （普通用户）
-- 密码均为 BCrypt 加密后的 <your-password>
-- ============================================================

CREATE DATABASE IF NOT EXISTS studyroom DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE studyroom;

-- ---------------------------- 用户表 ----------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt密码',
    real_name   VARCHAR(50)  DEFAULT NULL COMMENT '姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    email       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像',
    role        VARCHAR(20)  DEFAULT 'USER' COMMENT 'USER普通用户 ADMIN管理员',
    status      TINYINT      DEFAULT 1 COMMENT '1正常 0禁用',
    points      INT          DEFAULT 0 COMMENT '积分',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    deleted     TINYINT      DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ---------------------------- 自习室表 ----------------------------
DROP TABLE IF EXISTS study_room;
CREATE TABLE study_room (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(100) NOT NULL COMMENT '自习室名称',
    location       VARCHAR(100) COMMENT '位置',
    floor          VARCHAR(20)  COMMENT '楼层',
    capacity       INT          DEFAULT 0 COMMENT '座位数',
    description    TEXT         COMMENT '简介',
    cover_image    VARCHAR(255) COMMENT '封面图',
    open_time      VARCHAR(10)  DEFAULT '07:00',
    close_time     VARCHAR(10)  DEFAULT '23:00',
    price_per_hour DECIMAL(6,2) DEFAULT 0.00 COMMENT '每小时费用',
    rating         DECIMAL(3,2) DEFAULT 5.00 COMMENT '评分',
    status         TINYINT      DEFAULT 1 COMMENT '1开放 0维护中',
    create_time    DATETIME     DEFAULT CURRENT_TIMESTAMP,
    deleted        TINYINT      DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自习室表';

-- ---------------------------- 座位表 ----------------------------
DROP TABLE IF EXISTS seat;
CREATE TABLE seat (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_id     BIGINT  NOT NULL COMMENT '自习室ID',
    seat_no     VARCHAR(20) NOT NULL COMMENT '座位编号',
    window_seat TINYINT DEFAULT 0 COMMENT '是否靠窗',
    has_socket  TINYINT DEFAULT 1 COMMENT '是否有插座',
    status      TINYINT DEFAULT 1 COMMENT '1可用 0不可用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='座位表';

-- ---------------------------- 预约表 ----------------------------
DROP TABLE IF EXISTS reservation;
CREATE TABLE reservation (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT NOT NULL,
    room_id       BIGINT NOT NULL,
    seat_id       BIGINT NOT NULL,
    reserve_date  DATE   NOT NULL COMMENT '预约日期',
    start_time    TIME   NOT NULL COMMENT '开始时间',
    end_time      TIME   NOT NULL COMMENT '结束时间',
    status        VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING已预约 CHECKED_IN已签到 COMPLETED已完成 CANCELLED已取消 TIMEOUT已超时',
    check_in_time DATETIME DEFAULT NULL COMMENT '签到时间',
    fee           DECIMAL(8,2) DEFAULT 0.00 COMMENT '费用',
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted       TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约表';

-- ---------------------------- 内容表 ----------------------------
DROP TABLE IF EXISTS content;
CREATE TABLE content (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT NOT NULL COMMENT '作者',
    title         VARCHAR(200) NOT NULL COMMENT '标题',
    summary       VARCHAR(500) COMMENT '摘要',
    content       TEXT COMMENT '正文',
    category      VARCHAR(30) COMMENT '分类',
    tags          VARCHAR(200) COMMENT '标签，逗号分隔',
    cover_image   VARCHAR(255) COMMENT '封面',
    status        VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING待审核 PUBLISHED已发布 REJECTED已驳回',
    quality_score DECIMAL(5,2) DEFAULT 0.00 COMMENT '质量评分0-100',
    view_count    INT DEFAULT 0,
    like_count    INT DEFAULT 0,
    comment_count INT DEFAULT 0,
    reason        VARCHAR(255) COMMENT '审核说明',
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区内容表';

-- ---------------------------- 评论表 ----------------------------
DROP TABLE IF EXISTS comment;
CREATE TABLE comment (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    content_id      BIGINT NOT NULL,
    user_id         BIGINT NOT NULL,
    parent_id       BIGINT DEFAULT 0 COMMENT '父评论ID，0表示主评论',
    content         VARCHAR(500) NOT NULL COMMENT '评论内容',
    sensitive_level TINYINT DEFAULT 0 COMMENT '0无 1轻微 2中等 3严重',
    sentiment_score DECIMAL(5,2) DEFAULT 0.00 COMMENT '情感分值，正数为正向',
    sentiment_label VARCHAR(20) DEFAULT '中性' COMMENT '正向/中性/负向',
    status          TINYINT DEFAULT 1 COMMENT '1正常显示 0预警隐藏',
    warning_reason  VARCHAR(255) COMMENT '预警原因',
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- ---------------------------- 敏感词表 ----------------------------
DROP TABLE IF EXISTS sensitive_word;
CREATE TABLE sensitive_word (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    word        VARCHAR(50) NOT NULL COMMENT '敏感词',
    level       TINYINT NOT NULL COMMENT '1轻微 2中等 3严重',
    category    VARCHAR(30) COMMENT '分类：辱骂/广告/违法/低俗',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感词库';

-- ---------------------------- 情感词典表 ----------------------------
DROP TABLE IF EXISTS sentiment_word;
CREATE TABLE sentiment_word (
    id     BIGINT AUTO_INCREMENT PRIMARY KEY,
    word   VARCHAR(50) NOT NULL,
    score  DECIMAL(5,2) NOT NULL COMMENT '正向分值>0 负向<0',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='情感词典';

-- ---------------------------- 公告表 ----------------------------
DROP TABLE IF EXISTS notice;
CREATE TABLE notice (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(200) NOT NULL,
    content     TEXT,
    type        VARCHAR(30) DEFAULT '系统通知',
    admin_id    BIGINT,
    top_flag    TINYINT DEFAULT 0 COMMENT '是否置顶',
    view_count  INT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告表';

-- ---------------------------- 收藏表（推荐算法数据源） ----------------------------
DROP TABLE IF EXISTS user_favorite;
CREATE TABLE user_favorite (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    content_id  BIGINT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_content (user_id, content_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收藏表';

-- ---------------------------- 用户点赞表（一人一赞） ----------------------------
DROP TABLE IF EXISTS content_like;
CREATE TABLE content_like (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL COMMENT '点赞用户',
    content_id  BIGINT NOT NULL COMMENT '被点赞内容',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_content_like (user_id, content_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户点赞表（一人一赞）';

-- ---------------------------- 智能问答知识库 ----------------------------
DROP TABLE IF EXISTS qa_knowledge;
CREATE TABLE qa_knowledge (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    question   VARCHAR(300) NOT NULL COMMENT '标准问题',
    answer     TEXT NOT NULL COMMENT '答案',
    keywords   VARCHAR(300) COMMENT '关键词，逗号分隔',
    category   VARCHAR(30) COMMENT '分类',
    hit_count  INT DEFAULT 0 COMMENT '命中次数',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted    TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能问答知识库';

-- ============================================================
-- 初始化数据
-- 统一密码哈希（<your-password>）：$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS
-- ============================================================

INSERT INTO sys_user (username,password,real_name,phone,email,role,points,create_time) VALUES
('admin','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','系统管理员','13800000000','admin@studyroom.cn','ADMIN',0,'2026-09-01 09:00:00'),
('student','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','李明','13800000001','liming@example.com','USER',320,'2026-09-05 10:20:00'),
('xiaoyu','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','小雨','13800000002','xiaoyu@example.com','USER',180,'2026-09-08 14:30:00'),
('zhangsan','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','张三','13800000003','zhangsan@example.com','USER',560,'2026-09-12 08:15:00'),
('lisi','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','李思','13800000004','lisi@example.com','USER',90,'2026-09-18 16:45:00'),
('wangwu','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','王五','13800000005','wangwu@example.com','USER',240,'2026-09-22 11:05:00'),
('zhaoliu','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','赵六','13800000006','zhaoliu@example.com','USER',75,'2026-10-02 09:40:00'),
('sunqi','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','孙七','13800000007','sunqi@example.com','USER',410,'2026-10-10 13:25:00'),
('zhouba','$2b$10$J/F9Ss6/t4hTjESoYnklx.wE1mCYt3AsrLBeWpHFLeeeu88oBMnhS','周八','13800000008','zhouba@example.com','USER',130,'2026-10-21 18:10:00');

INSERT INTO study_room (name,location,floor,capacity,description,open_time,close_time,price_per_hour,rating,status) VALUES
('静心自习室A区','图书馆三层东侧','3F',20,'安静独立座位，配备护眼台灯与插座，适合深度专注学习。','07:00','23:00',3.00,4.90,1),
('研途自习室B区','图书馆四层西侧','4F',16,'考研专属区域，座位间距大，提供免费储物柜。','07:30','23:30',4.00,4.80,1),
('轻享咖啡自习室','创业园一楼','1F',12,'咖啡香气陪伴，双人讨论位与单人位混合，适合小组学习。','09:00','22:00',6.00,4.60,1),
('静谧夜读空间','学生活动中心二层','2F',16,'开放至深夜，靠窗观景座位，配备静音地毯。','08:00','24:00',2.50,4.70,1);

-- 座位：A区20个、B区16个、C区12个、D区16个，共64个
INSERT INTO seat (room_id,seat_no,window_seat,has_socket,status)
SELECT 1, CONCAT('A-', LPAD(n,2,'0')), IF(n%5=0,1,0), IF(n%7=0,0,1), IF(n=19,0,1) FROM (
SELECT 1 n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15 UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19 UNION ALL SELECT 20) t;

INSERT INTO seat (room_id,seat_no,window_seat,has_socket,status)
SELECT 2, CONCAT('B-', LPAD(n,2,'0')), IF(n%4=0,1,0), 1, 1 FROM (
SELECT 1 n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8
UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15 UNION ALL SELECT 16) t;

INSERT INTO seat (room_id,seat_no,window_seat,has_socket,status)
SELECT 3, CONCAT('C-', LPAD(n,2,'0')), IF(n%3=0,1,0), 1, IF(n=12,0,1) FROM (
SELECT 1 n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6
UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12) t;

INSERT INTO seat (room_id,seat_no,window_seat,has_socket,status)
SELECT 4, CONCAT('D-', LPAD(n,2,'0')), IF(n%4=1,1,0), IF(n%6=0,0,1), 1 FROM (
SELECT 1 n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6
UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12
UNION ALL SELECT 13 UNION ALL SELECT 14 UNION ALL SELECT 15 UNION ALL SELECT 16) t;

-- 预约记录（近一周）
INSERT INTO reservation (user_id,room_id,seat_id,reserve_date,start_time,end_time,status,check_in_time,fee,create_time) VALUES
(2,1,1,'2026-11-18','08:00','11:00','COMPLETED','2026-11-18 07:58:00',9.00,'2026-11-17 20:10:00'),
(3,2,21,'2026-11-18','14:00','17:00','COMPLETED','2026-11-18 13:55:00',12.00,'2026-11-17 21:30:00'),
(4,3,38,'2026-11-18','19:00','21:00','COMPLETED','2026-11-18 18:52:00',12.00,'2026-11-18 08:20:00'),
(5,1,2,'2026-11-19','09:00','12:00','COMPLETED','2026-11-19 08:56:00',9.00,'2026-11-18 19:15:00'),
(6,4,53,'2026-11-19','18:00','22:00','COMPLETED','2026-11-19 17:50:00',10.00,'2026-11-18 22:05:00'),
(7,2,22,'2026-11-19','10:00','13:00','CANCELLED',NULL,0.00,'2026-11-19 07:30:00'),
(8,1,3,'2026-11-20','08:30','11:30','COMPLETED','2026-11-20 08:28:00',9.00,'2026-11-19 18:40:00'),
(9,3,39,'2026-11-20','14:00','16:00','TIMEOUT',NULL,0.00,'2026-11-20 11:20:00'),
(2,4,54,'2026-11-20','19:00','22:00','COMPLETED','2026-11-20 18:55:00',7.50,'2026-11-20 12:10:00'),
(3,1,4,'2026-11-21','09:00','12:00','COMPLETED','2026-11-21 08:59:00',9.00,'2026-11-20 20:00:00'),
(4,2,23,'2026-11-21','13:00','16:00','COMPLETED','2026-11-21 12:54:00',12.00,'2026-11-20 21:15:00'),
(5,3,40,'2026-11-21','18:00','20:00','CANCELLED',NULL,0.00,'2026-11-21 09:30:00'),
(6,1,5,'2026-11-22','08:00','10:00','COMPLETED','2026-11-22 07:56:00',6.00,'2026-11-21 19:25:00'),
(7,4,55,'2026-11-22','14:00','18:00','COMPLETED','2026-11-22 13:58:00',10.00,'2026-11-21 22:10:00'),
(8,2,24,'2026-11-22','19:00','21:00','TIMEOUT',NULL,0.00,'2026-11-22 15:40:00'),
(9,1,6,'2026-11-23','09:30','12:30','CHECKED_IN','2026-11-23 09:26:00',9.00,'2026-11-22 20:30:00'),
(2,3,41,'2026-11-23','14:00','17:00','COMPLETED','2026-11-23 13:57:00',18.00,'2026-11-22 21:45:00'),
(3,4,56,'2026-11-23','19:00','22:00','COMPLETED','2026-11-23 18:50:00',7.50,'2026-11-23 08:15:00'),
(4,1,7,'2026-11-24','08:00','11:00','PENDING',NULL,0.00,'2026-11-23 19:20:00'),
(5,2,25,'2026-11-24','13:00','16:00','PENDING',NULL,0.00,'2026-11-23 20:05:00'),
(6,3,42,'2026-11-24','18:00','20:00','PENDING',NULL,0.00,'2026-11-23 21:30:00'),
(7,1,8,'2026-11-24','10:00','12:00','PENDING',NULL,0.00,'2026-11-24 07:40:00'),
(8,4,57,'2026-11-25','09:00','13:00','PENDING',NULL,0.00,'2026-11-24 08:10:00'),
(9,2,26,'2026-11-25','14:00','17:00','PENDING',NULL,0.00,'2026-11-24 08:25:00');

-- 社区内容
INSERT INTO content (user_id,title,summary,content,category,tags,status,quality_score,view_count,like_count,comment_count,create_time) VALUES
(2,'考研数学冲刺阶段自习规划分享','最后60天如何高效安排数学复习，结合本人的三次模考经验。','首先是时间安排，每天上午留给数学，安静的自习室能显著提升效率。我把错题按题型分类，每天复盘两类。其次是节奏，每50分钟休息10分钟，避免长时间疲劳。最后要重视真题，近十年真题至少做三遍。','考研交流','考研,数学,复习规划','PUBLISHED',92.50,856,128,18,'2026-11-10 09:20:00'),
(3,'自习室选座小技巧：靠窗真的更专注吗','实测四个自习室的靠窗与内侧座位，记录了一周的学习效率。','靠窗座位光线好，但下午容易晒；内侧座位更安静，适合需要深度思考的任务。建议根据时间段选择：上午靠窗，下午内侧。另外插座位置很关键，带电脑的同学优先选带插座的座位。','经验分享','选座,自习室,效率','PUBLISHED',86.30,623,94,12,'2026-11-11 14:05:00'),
(4,'英语阅读每日精读方法笔记','外刊精读的具体步骤与笔记模板分享。','第一步通读全文不查词，标记不懂的长难句；第二步逐段分析句子结构；第三步整理生词本；第四步复述文章大意。坚持一个月，阅读速度有明显提升。','学习笔记','英语,阅读,精读','PUBLISHED',88.70,512,76,9,'2026-11-12 10:35:00'),
(5,'预约系统使用常见问题汇总','整理了同学们最常问的预约相关问题。','预约后可在个人中心查看记录；迟到超过15分钟视为超时；如需取消请在开始前2小时操作；签到需在座位进行。更多问题可以使用智能问答助手。','问题反馈','预约,帮助,常见问题','PUBLISHED',79.20,1204,65,22,'2026-11-13 16:40:00'),
(6,'四六级听力提分的一个月实践','每天30分钟精听，一个月后的变化。','材料选择真题听力，先泛听一遍做题，再逐句精听，把听不清的地方反复跟读。坚持下来正确率从55%提升到78%。关键是每天都要听，不要中断。','学习笔记','英语,听力,四六级','PUBLISHED',84.60,438,58,7,'2026-11-14 11:15:00'),
(7,'自习室学习氛围体验：四个区域对比','从噪音、光线、插座、人流四个维度评价。','A区最安静，适合深度工作；B区考研氛围浓，大家都很拼；C区有咖啡，适合讨论；D区开放晚，适合夜猫子。综合来看，写论文选A区，刷题选B区。','经验分享','自习室,环境,测评','PUBLISHED',81.40,367,43,6,'2026-11-15 09:50:00'),
(8,'拖延症自救：我是如何用番茄钟坚持100天的','从每天学2小时到8小时的心路历程。','核心不是意志力，而是降低启动成本。把任务拆成25分钟能完成的小块，完成后给自己小奖励。记录每天的专注时长，看到累积数字会形成正反馈。','经验分享','拖延,番茄钟,习惯','PUBLISHED',90.10,934,156,25,'2026-11-16 20:30:00'),
(9,'线性代数期末速成复习提纲','三小时梳理线代核心考点。','行列式、矩阵、向量、线性方程组、特征值、二次型，六大模块。每个模块先记定义，再记定理，最后做两道典型题。重点关注矩阵秩与方程组解的关系。','学习笔记','线代,期末,复习','PUBLISHED',76.80,289,37,4,'2026-11-17 15:25:00'),
(2,'脾虚调理的三个生活小习惯','分享一些日常调理脾胃的实用方法。','规律饮食，少吃生冷；适当运动，饭后散步；保持情绪舒畅。这些习惯看似简单，坚持下来效果明显。','生活健康','健康,饮食,调理','PENDING',0.00,0,0,0,'2026-11-22 10:10:00'),
(3,'周末短途自驾路线推荐','适合放松的两日游路线分享。','第一天出发走沿海公路，沿途有几个观景台；第二天上午逛古镇，下午返程。路况很好，适合新手。','生活随笔','自驾,旅行,周末','PENDING',0.00,0,0,0,'2026-11-23 14:45:00'),
(4,'关于自习室占座现象的一点建议','希望和大家讨论占座问题。','最近发现有些座位长时间无人却放着书本，建议增加签到确认机制，超过时间自动释放座位。','问题反馈','占座,建议,管理','PENDING',0.00,0,0,0,'2026-11-24 08:05:00'),
(5,'关于预约规则的广告推广内容','加微信领取考试资料，全网最低价。','加微信领取考试资料，全网最低价，需要的私聊。','经验分享','广告','REJECTED',0.00,0,0,0,'2026-11-24 09:12:00');

-- 评论（含正常、敏感、情感预警样本）
INSERT INTO comment (content_id,user_id,parent_id,content,sensitive_level,sentiment_score,sentiment_label,status,warning_reason,create_time) VALUES
(1,3,0,'写得太好了，正是我需要的！',0,1.80,'正向',1,NULL,'2026-11-10 12:00:00'),
(1,4,1,'谢谢支持，一起加油',0,1.20,'正向',1,NULL,'2026-11-10 12:30:00'),
(1,5,0,'这个方法不错，我试试看',0,1.20,'正向',1,NULL,'2026-11-11 09:10:00'),
(1,6,0,'内容有点水，没什么干货',1,-1.20,'负向',1,'轻微敏感词：水贴','2026-11-11 15:20:00'),
(2,4,0,'靠窗确实容易晒，深有同感',0,0.80,'正向',1,NULL,'2026-11-11 16:00:00'),
(2,5,0,'垃圾内容，浪费时间',2,-2.00,'负向',0,'敏感词等级2：垃圾；情感负向','2026-11-11 18:40:00'),
(2,7,0,'请问插座在哪个位置？',0,0.00,'中性',1,NULL,'2026-11-12 08:20:00'),
(3,2,0,'笔记模板能分享一下吗',0,0.00,'中性',1,NULL,'2026-11-12 11:30:00'),
(3,8,0,'非常有用，已收藏',0,1.60,'正向',1,NULL,'2026-11-12 13:15:00'),
(4,6,0,'请问超时了还能签到吗',0,0.00,'中性',1,NULL,'2026-11-13 17:00:00'),
(4,9,0,'加微信领取资料，私聊我',2,0.00,'中性',0,'敏感词等级2：加微信、私聊','2026-11-13 19:30:00'),
(5,3,0,'坚持一个月真的有效，亲测',0,1.40,'正向',1,NULL,'2026-11-14 12:00:00'),
(5,4,0,'有点难坚持，但我试试',0,0.20,'正向',1,NULL,'2026-11-14 14:20:00'),
(6,7,0,'B区氛围确实很好',0,1.10,'正向',1,NULL,'2026-11-15 10:00:00'),
(6,8,0,'座位太少了，每次都抢不到',0,-1.00,'负向',1,NULL,'2026-11-15 11:45:00'),
(7,2,0,'太棒了，这个方法我要试试',0,1.80,'正向',1,NULL,'2026-11-16 21:00:00'),
(7,5,0,'不错不错，很有启发',0,1.30,'正向',1,NULL,'2026-11-17 09:30:00'),
(7,9,0,'骗子吧，哪有这么夸张',2,-2.00,'负向',0,'敏感词等级2：骗子；情感负向','2026-11-17 10:15:00'),
(8,3,0,'线代提纲很清晰，谢谢',0,1.50,'正向',1,NULL,'2026-11-17 16:40:00'),
(8,6,0,'差评，讲得太简单了',1,-1.80,'负向',1,'轻微敏感词：差评','2026-11-18 08:10:00'),
(1,7,0,'学到了很多，感谢分享',0,1.50,'正向',1,NULL,'2026-11-19 09:00:00'),
(2,8,0,'环境确实不错，推荐',0,1.30,'正向',1,NULL,'2026-11-20 14:00:00'),
(3,9,0,'一般般吧，没什么特别的',0,-0.30,'负向',1,NULL,'2026-11-21 11:00:00'),
(7,4,0,'这个习惯我也想养成',0,1.00,'正向',1,NULL,'2026-11-22 16:30:00'),
(1,5,0,'非常实用，已经按这个计划执行了',0,1.70,'正向',1,NULL,'2026-11-23 10:20:00');

-- 敏感词库（分级：1轻微 2中等 3严重）
INSERT INTO sensitive_word (word,level,category) VALUES
('垃圾',1,'辱骂'),('无聊',1,'辱骂'),('水贴',1,'低俗'),('划水',1,'低俗'),('摆烂',1,'低俗'),('摸鱼',1,'低俗'),('烦死',1,'辱骂'),('差评',1,'辱骂'),('坑人',1,'辱骂'),('骗人',1,'辱骂'),
('傻逼',2,'辱骂'),('蠢货',2,'辱骂'),('白痴',2,'辱骂'),('滚蛋',2,'辱骂'),('混蛋',2,'辱骂'),('去死',2,'辱骂'),('骗子',2,'辱骂'),('广告',2,'广告'),('加微信',2,'广告'),('私聊',2,'广告'),('兼职刷单',2,'广告'),('优惠券',2,'广告'),('代写',2,'广告'),('刷赞',2,'广告'),
('诈骗',3,'违法'),('赌博',3,'违法'),('色情',3,'违法'),('毒品',3,'违法'),('暴力',3,'违法'),('洗钱',3,'违法'),('传销',3,'违法'),('套现',3,'违法'),('违禁品',3,'违法'),('仇恨言论',3,'违法');

-- 情感词典
INSERT INTO sentiment_word (word,score) VALUES
('好',1.0),('很好',1.5),('优秀',2.0),('棒',1.5),('太棒',2.0),('满意',1.8),('推荐',1.5),('方便',1.2),('安静',1.2),('干净',1.3),
('舒服',1.3),('有帮助',1.5),('认真',1.0),('高效',1.3),('赞',1.5),('喜欢',1.5),('不错',1.2),('整洁',1.2),('温馨',1.2),('靠谱',1.4),
('实用',1.4),('清晰',1.2),('感谢',1.3),('谢谢',1.1),('有效',1.3),('宝藏',1.6),('爱了',1.8),('突破',1.2),('提分',1.2),('加油',1.0),
('差',-1.5),('差评',-2.0),('糟糕',-2.0),('垃圾',-2.0),('吵',-1.3),('脏',-1.5),('失望',-1.8),('坑',-1.5),('无聊',-1.2),('烦',-1.2),
('慢',-1.0),('挤',-1.0),('坏',-1.5),('后悔',-1.6),('骗',-2.0),('难用',-1.5),('不方便',-1.3),('破',-1.3),('烂',-1.8),('气',-1.2),
('一般',-0.5),('浪费',-1.5),('抢不到',-1.0),('水',-1.0);

-- 公告
INSERT INTO notice (title,content,type,admin_id,top_flag,view_count,create_time) VALUES
('关于自习室预约系统上线运行的通知','各位同学，自习室预约服务系统现已正式上线，欢迎大家使用。系统支持在线选座、签到、评价与内容分享。','系统通知',1,1,2356,'2026-09-01 10:00:00'),
('图书馆自习室开放时间调整公告','为配合图书馆改造，四层研途自习室开放时间调整为07:30至23:30，请合理安排学习时间。','运行公告',1,1,1890,'2026-10-15 09:00:00'),
('关于加强自习室座位管理的说明','请同学们按预约座位就座，勿长期占座。系统将自动清理超时未签到的预约。','管理规定',1,0,1204,'2026-11-01 14:30:00'),
('智能问答助手上线啦','遇到预约、签到、积分等问题，欢迎使用首页的智能问答助手，24小时为您解答。','功能更新',1,0,986,'2026-11-08 11:20:00'),
('内容社区审核规则说明','发布内容需遵守社区规范，系统将自动进行敏感词检测与质量评分，审核通过后展示。','社区公告',1,0,756,'2026-11-12 16:00:00'),
('11月学习打卡活动开始啦','连续签到满15天可获赠50积分，积分可兑换自习时长，快来参与吧。','活动通知',1,0,1120,'2026-11-18 08:30:00'),
('系统维护通知','本周日02:00-04:00系统进行维护升级，期间暂停预约服务。','系统通知',1,0,543,'2026-11-20 10:00:00'),
('期末冲刺季自习指南','期末临近，建议同学们提前预约座位，合理安排复习计划，祝大家考试顺利。','学习提示',1,0,678,'2026-11-22 15:40:00');

-- 收藏数据（推荐算法用）
INSERT INTO user_favorite (user_id,content_id,create_time) VALUES
(2,2,'2026-11-12 09:00:00'),(2,3,'2026-11-13 10:00:00'),(2,8,'2026-11-18 11:00:00'),
(3,1,'2026-11-11 09:00:00'),(3,3,'2026-11-14 09:00:00'),(3,5,'2026-11-15 09:00:00'),
(4,1,'2026-11-12 14:00:00'),(4,6,'2026-11-16 14:00:00'),(4,8,'2026-11-17 14:00:00'),
(5,4,'2026-11-14 16:00:00'),(5,7,'2026-11-16 16:00:00'),(5,9,'2026-11-18 16:00:00'),
(6,1,'2026-11-13 20:00:00'),(6,8,'2026-11-19 20:00:00'),
(7,2,'2026-11-15 21:00:00'),(7,6,'2026-11-17 21:00:00'),
(8,3,'2026-11-16 12:00:00'),(8,7,'2026-11-20 12:00:00'),
(9,1,'2026-11-19 18:00:00'),(9,5,'2026-11-21 18:00:00');

-- 智能问答知识库
INSERT INTO qa_knowledge (question,answer,keywords,category) VALUES
('如何预约自习室座位','预约流程：进入「自习室」页面，选择心仪的自习室与日期，点击空闲座位，选择开始和结束时间，确认后即可预约成功。预约后可在「我的预约」中查看记录。','预约,座位,怎么预约,流程,选座','预约服务'),
('预约后怎么签到','签到规则：到达座位后，在「我的预约」页面点击「签到」按钮即可。请在预约开始时间前后15分钟内签到，超时未签到系统将自动释放座位并记为超时。','签到,checkin,到达,确认','预约服务'),
('如何取消预约','如需取消，请进入「我的预约」找到对应记录，点击「取消预约」。建议在预约开始前2小时以上取消，频繁取消会影响信用积分。','取消,退订,不去了','预约服务'),
('自习室开放时间','各区域开放时间不同：静心A区07:00-23:00，研途B区07:30-23:30，轻享咖啡区09:00-22:00，静谧夜读区08:00-24:00。具体以页面展示为准。','开放时间,几点关门,营业时间','自习室信息'),
('座位有哪些类型','座位分为靠窗座、普通座和带插座座。需要电脑学习的同学建议选择带插座座位；喜欢安静的同学可选内侧普通座。','座位类型,靠窗,插座','自习室信息'),
('积分有什么用','积分可通过签到、发布优质内容、参与活动获得。积分可用于兑换自习时长或参与排行榜。每日签到可获得10积分。','积分,签到奖励,兑换','账户与积分'),
('忘记密码怎么办','请联系管理员重置密码，或在登录页点击「忘记密码」填写注册邮箱，系统会发送重置链接。管理员邮箱：admin@studyroom.cn。','忘记密码,重置密码,账号','账户与积分'),
('内容发布审核标准','发布内容需遵守社区规范：禁止广告、辱骂、违法违规信息。系统会进行敏感词分级检测与质量评分，审核通过后公开展示。','审核,发布,规范,敏感词','内容社区'),
('智能问答怎么用','直接在问答页面输入你的问题，系统会基于知识库进行智能匹配，返回最相关的答案。如果问题不在知识库中，会推荐相似问题。','智能问答,机器人,助手','内容社区'),
('如何发表评论','进入内容详情页，在底部输入框填写评论后提交。系统会自动检测敏感词并分析情感倾向，含有严重敏感词或明显负面情绪的评论将进入预警队列，需审核后显示。','评论,发表,预警','内容社区'),
('研讨室怎么使用','目前系统暂未开放独立研讨室预约，小组学习可选择轻享咖啡自习室的双人讨论位。','研讨室,小组讨论','自习室信息'),
('可以带食物进自习室吗','可以携带密封饮料和简单零食，请勿携带气味重的食物，保持环境整洁。','食物,饮食,零食','自习室信息');
