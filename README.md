# 自习室预约服务系统（智能内容管理系统）

一个贴合校园生活实际场景的完整 Web 系统：学生在线选座预约自习室，在社区分享学习笔记与经验，系统提供**智能问答、敏感词分级检测、内容质量评分、内容推荐、敏感词与情感评论预警**五大智能化能力，并通过 **ECharts 数据可视化大屏**集中展示运营数据。

---

## 一、技术栈

| 层次 | 技术 |
|---|---|
| 后端 | Spring Boot 3.2.5（JDK 17+） |
| 视图 | Thymeleaf + Thymeleaf Spring Security 方言 |
| 安全 | Spring Security 6（表单登录、角色权限、记住我） |
| 缓存 | Redis（敏感词库、情感词典、问答知识库缓存） |
| 持久层 | MySQL 8 + MyBatis-Plus 3.5.5（逻辑删除、分页插件） |
| 前端 | HTML + CSS + 原生 JavaScript + ECharts 5（本地化，无需外网） |
| 构建 | Maven 3.6+ |

---

## 二、功能模块

### 1. 预约服务
- 自习室浏览、座位图可视化选座
- 预约冲突自动检测（同座位同日期时段重叠拦截）
- 单次预约 1~4 小时限制、不能预约过去日期
- 签到（开始前 15 分钟宽限，签到 +10 积分）、取消、超时自动关闭（定时任务每 10 分钟执行）
- 完成后 +5 积分，费用按房间单价 × 时长自动计算

### 2. 内容管理
- 用户发布学习笔记、考研交流、经验分享等内容
- 自动敏感词检测 + 质量评分，智能分流「直接发布 / 人工审核」
- 管理员审核通过或驳回、内容置顶浏览、点赞、收藏
- 评论功能，父级评论回复

### 3. 五大智能化功能

| 功能 | 实现说明 |
|---|---|
| **智能问答** | 知识库 + 中文二元分词（Bigram）+ Jaccard 相似度 + 关键词加权；知识库缓存于 Redis 6 小时；相似度低于阈值时推荐相近问题；自动统计命中次数 |
| **敏感词分级检测** | DFA 确定性有限自动机，一次扫描完成多词命中与最长匹配；三级分类（1 轻微 / 2 中等 / 3 严重）；命中词自动打码；词库存 Redis，后台增删即时刷新 |
| **质量评分** | 八维度加权评分：标题规范 15 + 内容充实 25 + 结构层次 12 + 摘要完整 10 + 标签丰富 10 + 图文并茂 5 + 表达丰富 13 + 规范合规 10；详情页展示各维度得分条 |
| **内容推荐** | 混合推荐：基于收藏行为的标签/分类兴趣画像 + Jaccard 标签相似度 + 质量分 + 热度（浏览/点赞）+ 时效性；冷启动使用全站高分内容标签；详情页提供「猜你喜欢」 |
| **评论预警** | 敏感词分级检测 + 情感词典分析（含否定词翻转、程度副词加强）；等级 ≥2 或强烈负向（≤ -1.5）自动进入预警队列并隐藏原文展示，后台可放行/隐藏/删除 |

### 4. 可视化大屏
6 个 KPI 卡片 + 7 张 ECharts 图表：
- 近 7 日预约趋势、预约状态分布、自习室预约热度
- 内容分类分布、评论情感玫瑰图、近 7 日评论趋势、敏感等级分布
- 高质量内容 TOP6、智能推荐 TOP5、热门问答 TOP6、评论预警队列

### 5. 权限管理
- `ROLE_USER`：预约、发布内容、评论、收藏、查看个人中心
- `ROLE_ADMIN`：管理后台全部功能 + 数据大屏

---

## 三、环境准备

- JDK 17 或 21（项目按 JDK 17 编译，JDK 21 可正常运行）
- Maven 3.6+
- MySQL 8.x
- Redis 6+（可选：未启动时系统自动降级为直查数据库，检测功能仍可用）

---

## 四、快速开始

### 第 1 步：初始化数据库

```bash
mysql -u root -p < sql/init.sql
```

或在 Navicat / DataGrip 中直接执行 `sql/init.sql`。脚本会自动创建 `studyroom` 数据库、11 张表和全部测试数据。

### 第 2 步：修改配置

编辑 `src/main/resources/application.yml`，按本机情况修改：

```yaml
spring:
  datasource:
    username: root
    password: 你的MySQL密码      # 本机当前为 <your-password>
  data:
    redis:
      host: localhost
      port: 6379
      password: 你的Redis密码    # 没有密码就留空
```

> 如果 MySQL 端口/账号不同，同步修改 `datasource.url`。

### 第 3 步：启动

**IDE 方式**：运行 `com.studyroom.StudyRoomApplication.main()`

**命令行方式**：

```bash
mvn clean package -DskipTests
java -jar target/studyroom-cms-1.0.0.jar
```

启动后访问：<http://localhost:8080>

### 第 4 步：登录账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 管理员 | `admin` | `<your-password>` |
| 普通用户 | `student` | `<your-password>` |

其他测试账号：`xiaoyu`、`zhangsan`、`lisi`、`wangwu`、`zhaoliu`、`sunqi`、`zhouba`，密码均为 `<your-password>`。

---

## 五、页面路由速查

| 地址 | 说明 |
|---|---|
| `/index` | 首页（自习室、公告、推荐内容、问答入口） |
| `/rooms` | 自习室列表 |
| `/room/{id}` | 座位图与预约 |
| `/content` | 学习社区（搜索、分类、分页、高分榜单） |
| `/content/{id}` | 内容详情（质量评分明细、评论、猜你喜欢） |
| `/content/publish` | 发布内容（需登录） |
| `/qa` | 智能问答 |
| `/notice` | 公告列表 |
| `/my/reservations` | 我的预约（签到、取消） |
| `/my/content` | 我的内容 |
| `/my/profile` | 个人中心 |
| `/admin` | 管理控制台 |
| `/admin/content` | 内容审核 |
| `/admin/comments` | 评论预警处理 |
| `/admin/words` | 敏感词库管理与实时检测 |
| `/admin/reservations` | 预约管理 |
| `/admin/system` | 用户 / 自习室 / 公告管理 |
| `/dashboard` | 数据可视化大屏（管理员） |

---

## 六、数据库表说明

| 表 | 说明 |
|---|---|
| `sys_user` | 用户（角色、积分、状态） |
| `study_room` | 自习室（位置、容量、价格、评分） |
| `seat` | 座位（靠窗、插座、可用状态） |
| `reservation` | 预约（日期、时段、状态、签到时间、费用） |
| `content` | 社区内容（分类、标签、质量评分、审核状态） |
| `comment` | 评论（敏感等级、情感分值与标签、预警原因） |
| `sensitive_word` | 敏感词库（三级分类） |
| `sentiment_word` | 情感词典（正向/负向分值） |
| `notice` | 公告 |
| `user_favorite` | 收藏（推荐算法行为数据） |
| `qa_knowledge` | 智能问答知识库（问题、答案、关键词、命中次数） |

---

## 七、常见问题

**Q1：启动报数据库连接失败？**
确认 MySQL 已启动、数据库 `studyroom` 已创建、密码与 `application.yml` 一致（本机 MySQL root 密码为 `<your-password>`）。MySQL 8 若报 `Public Key Retrieval`，脚本中的 JDBC URL 已包含 `allowPublicKeyRetrieval=true`。

**Q2：没有 Redis 能用吗？**
可以。敏感词检测、情感分析、问答在 Redis 不可用时会自动降级为直查 MySQL，功能不受影响，只是失去缓存加速。Redis 启动后重启应用即可恢复缓存。

**Q3：修改敏感词后没生效？**
后台「敏感词库 → 新增」会同步写入 Redis 并重建 DFA 词树，即时生效。若直接改数据库，请调用 `/api/qa/reload` 或重启应用刷新缓存。

**Q4：预约总是提示时段冲突？**
系统检测的是「同座位 + 同日期 + 时间重叠」。可查看该座位在所选日期的已占用时段（座位详情页会展示），或更换座位。

**Q5：大屏图表不显示？**
ECharts 已放在 `static/js/echarts.min.js`，无需联网。若仍空白，按 F12 查看控制台是否接口 403（需用管理员账号登录）。

---

## 八、项目结构

```
studyroom-cms/
├── pom.xml
├── sql/init.sql                       # 建库 + 建表 + 测试数据
├── src/main/java/com/studyroom/
│   ├── StudyRoomApplication.java      # 启动类
│   ├── common/Result.java             # 统一返回结构
│   ├── config/                        # Security / Redis / MyBatis-Plus / Web 配置
│   ├── controller/                    # 页面路由 + REST API
│   ├── entity/                        # 11 个实体
│   ├── mapper/                        # MyBatis-Plus Mapper
│   ├── security/                      # 用户认证与当前用户工具
│   ├── service/                       # 业务服务 + 大屏数据聚合
│   │   └── intelligent/               # 五大智能算法服务
│   └── ...
└── src/main/resources/
    ├── application.yml
    ├── static/
    │   ├── css/style.css              # 全局配色样式
    │   └── js/{app.js,echarts.min.js}
    └── templates/
        ├── fragments/                 # 公共头部/页脚/后台导航
        ├── admin/                     # 管理后台页面
        └── *.html                     # 前台页面 + 大屏
```

---

## 九、配色方案

| 色值 | 用途 |
|---|---|
| `#FEF9E5` | 页面底色（奶油色） |
| `#387AB4` | 主色调（沉稳蓝） |
| `#F8DF7E` | 强调色（暖黄，按钮/高亮） |
| `#2C5F8F` | 深色（标题/导航渐变） |
