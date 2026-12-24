![image](https://img.shields.io/badge/springboot4-%E2%98%85%E2%98%85%E2%98%85%E2%98%85%E2%98%85-brightgreen.svg)
![Build Status](https://app.travis-ci.com/moshowgame/springboot-api-scheduler.svg?token=vBv6iET1PTJJR7xKxC2o&branch=master)

# SpringBoot-API-Scheduler
又叫`EasyApiTaskScheduler`，一个基于SpringBoot的API任务调度系统，支持定时执行HTTP请求并记录响应日志。

🚀 **轻量级API任务调度系统** - 简单、高效、易用


😭**厌倦了庞大的任务调度框架？**  
🤔如果你只是需要定时调度一个API任务，却要安装配置XXL-JOB、Quartz等重量级框架？  
😄**No! 现在有了更加简单易用、轻量级的解决方案！**
➡️**SpringBoot-API-Scheduler** 专为API调度而生，开箱即用，零学习成本！


### 🎯 核心优势

- **📦 轻量级**: 无需复杂配置，一个SpringBoot应用搞定
- **⚡ 高性能**: 基于OkHttp3，支持连接池与全链路超时控制（DNS/连接/写入/读取）
- **🎨 七主题UI**: 现代化 / 极简风 / 海洋蓝 / 翡翠绿 / 落日橙 / 暗夜 / 马里奥像素风自由切换
- **🔧 易维护**: 标准SpringBoot架构，代码清晰易懂
- **📊 完整日志**: 详细的请求响应记录，便于问题排查
- **🔄 热更新**: 支持动态添加/修改任务，无需重启服务
- **✅ 断言验证**: 支持对API响应结果进行断言验证
- **🔔 警报通知**: 支持基于断言失败率的警报通知机制
- **🔐 环境变量**: 支持加密存储的环境变量，在任务 URL / 请求头 / 请求体中用 `${KEY}` 引用
- **📋 快速建任务**: 支持 cURL 命令导入、复制任务
- **📈 数据统计**: 多维度数据分析，可视化图表展示

### 📷 系统截图
登录<br>
<img src=".review/login-modern.png" alt="登录" width="600"/><br>
数据统计<br>
<img src=".review/dashboard-modern.png" alt="数据统计" width="600"/><br>
任务列表<br>
<img src=".review/tasks-modern.png" alt="任务列表" width="600"/><br>
任务列表（任务编排：⛓️ 被链式调用 / ↳ 下游任务标识）<br>
<img src=".review/tasks-chain.png" alt="任务列表任务编排标识" width="600"/><br>
任务表单（含 Cron 常用表达式快速选择）<br>
<img src=".review/task-form-cron-helper.png" alt="任务表单与 Cron 助手" width="600"/><br>
任务表单（触发类型 + 完成后触发，简易任务编排）<br>
<img src=".review/task-form-chain-trigger.png" alt="任务表单与任务编排配置" width="600"/><br>
任务链总览（链式触发条件与节点最近执行结果）<br>
<img src=".review/chains-page.png" alt="任务链" width="600"/><br>
日志<br>
<img src=".review/logs-modern.png" alt="日志" width="600"/><br>
断言<br>
<img src=".review/assertions-modern.png" alt="断言" width="600"/><br>
警报记录（右上角「警报配置」为警报设置入口）<br>
<img src=".review/alerts-modern.png" alt="警报记录" width="600"/><br>
主题切换（现代化 / 马里奥像素风，另有五套主题可在导航栏下拉框体验）<br>
<img src=".review/dashboard-modern.png" alt="现代化主题" width="300"/>
<img src=".review/dashboard-mario.png" alt="马里奥主题" width="300"/><br>

## 👤 作者

**Moshow 郑锴** —— 一名热爱技术与分享的 Technical Lead / 数据科学家 / SpringBoot 专家。

[![CSDN](https://img.shields.io/badge/CSDN-博客之星2025年度TOP100-fc5531)](https://zhengkai.blog.csdn.net/)
[![GitHub](https://img.shields.io/badge/GitHub-4K_Stars-181717?logo=github)](https://github.com/moshowgame)
[![微信公众号](https://img.shields.io/badge/微信公众号-软件开发大百科-07c160)](https://zhengkai.blog.csdn.net/)

<details open>
<summary><b>🏅 权威认证</b></summary>

| 领域 | 认证 |
|---|---|
| ☁️ 云计算 | GCA 谷歌云架构师认证 · 阿里云 ACP 认证 |
| 🧠 数据与 AI | Neo4j 数据科学家认证 · 广东省人工智能训练师认证 |
| 📋 项目管理 | PMP 项目管理认证 · CSPM 项目管理专业人员能力评价认证 |
| 🏢 企业数字化 | 金蝶高级 CRM 供应链工程师认证 |

</details>

> 💡 更多技术分享：[CSDN 博客](https://zhengkai.blog.csdn.net/) · [GitHub @moshowgame](https://github.com/moshowgame) · 公众号【软件开发大百科】

---

## 🛠 技术栈

### 后端技术
- **Spring Boot 4.2.1** - 最新稳定版，性能卓越
- **MyBatis 3.6.0**（mybatis-spring-boot-starter 4.1.0） - 轻量级ORM框架
- **OkHttp 5.5.1**（okhttp-jvm） - 高性能HTTP客户端
- **FastJSON2 2.0.66** - 高效JSON处理
- **PostgreSQL Driver 42.7.15** - 可靠的关系型数据库驱动
- **Logback 1.6.8**（spring-boot-starter-logging） - 替代 Log4j2 的日志框架
- **jasypt-spring-boot-starter 6.0.0** - 配置项加密

### 前端技术
- **Thymeleaf 3.1** - 服务端模板渲染
- **HTMX 2.0.11** - 局部片段刷新，无需前端构建链
- **Alpine.js 3.17.6** - 轻量级交互（主题切换、Cron 快速选择助手）
- **Bootstrap 5.3.9** - 响应式UI框架（暗夜主题启用内置深色组件变量）

---

## ✨ 功能特性

### 🎯 任务管理
- ✅ **动态任务管理** - 随时添加/修改/删除API任务
- ✅ **HTTP方法支持** - GET/POST/PUT/DELETE/PATCH 全覆盖，后端另兼容 HEAD
- ✅ **请求体统一** - 非 GET 请求以 Parameters（JSON）作为请求体，DELETE 可选携带请求体
- ✅ **自定义配置** - Headers、Parameters完全可控
- ✅ **智能调度** - Cron表达式定时调度，内置丰富模板
- ✅ **实时控制** - 启动/暂停/立即执行，一键操作
- ✅ **批量停启用** - 勾选任务后批量启用/停用调度（也支持批量启停警报、批量删除）
- ✅ **cURL 导入** - 粘贴 curl 命令自动解析方法、URL、请求头、请求体与超时，确认后保存
- ✅ **复制任务** - 一键生成暂停的副本（含断言配置），副本不继承下游触发关系
- ✅ **环境变量** - 变量值加密存储、页面掩码展示；任务中用 `${KEY}` 引用，执行时在服务端解密替换

### 📊 日志监控
- ✅ **完整记录** - 请求URL、方法、Headers、参数全记录
- ✅ **响应详情** - HTTP状态码、响应体、响应时间精确统计
- ✅ **错误追踪** - 异常信息详细记录，便于问题定位
- ✅ **历史查询** - 支持分页查询，历史记录一目了然
- ✅ **自动清理** - 响应日志默认保留 30 天，每天凌晨 2 点自动清理过期记录

### ✅ 断言验证 (Assertion)
- ✅ **多种断言类型** - 支持HTTP状态码、JSON包含关键字、JSON路径等多种断言方式
- ✅ **灵活配置** - 可以为每个任务独立配置断言规则
- ✅ **结果展示** - 在日志中直观显示断言结果（通过/失败）
- ✅ **详细报告** - 提供详细的断言执行报告，包括期望值和实际值

### 🔔 警报通知 (Alert)
- ✅ **失败率监控** - 基于断言失败率触发警报
- ✅ **灵活配置** - 可配置失败率阈值和检查时间窗口
- ✅ **外部通知** - 支持向指定API地址发送警报通知
- ✅ **记录跟踪** - 完整的警报记录，便于后续分析

### 📈 数据统计与分析 (Statistics)
- ✅ **多维度筛选** - 支持1/3/7/15/30天时间范围，可按任务筛选
- ✅ **核心指标** - 总任务数、执行次数、成功率、响应时间等8大指标
- ✅ **趋势分析** - 每日请求次数与错误率双轴趋势图
- ✅ **状态分布** - 任务状态饼图、HTTP响应码柱状图
- ✅ **错误追踪** - 错误触发趋势面积图，识别问题高发时段
- ✅ **执行记录** - 最近执行记录表格，快速查看执行情况

### 🎨 用户体验
- ✅ **七主题UI** - 现代化 / 极简风 / 海洋蓝 / 翡翠绿 / 落日橙 / 暗夜 / 马里奥像素风，下拉框一键切换
- ✅ **暗夜深色模式** - 表格、表单、模态框、分页、下拉菜单等组件全站深色适配
- ✅ **UI 易用性** - 任务搜索、全选与批量操作、操作收纳下拉菜单、日志快捷时间与每页条数、登录密码显隐等
- ✅ **Cron助手** - 预设常用Cron表达式，点击即用
- ✅ **响应式设计** - 完美适配各种屏幕尺寸
- ✅ **实时状态** - 任务状态实时更新
- ✅ **卡片式布局** - 任务信息整合展示，界面更紧凑美观

---

## 🚀 快速开始

### 1️⃣ 环境准备
```bash
# 确保已安装
- OpenJDK 17+ (推荐MSJDK或者AWSJDK)
- Maven 3.6+
- PostgreSQL 12+
- Git
# 可选
- IDEA/VSCode或者其他AI IDE
- DBeaver/Navicat/PgAdmin等DB管理工具
- GitDesktop
```

### 2️⃣ 数据库初始化
```bash
# 创建数据库
CREATE DATABASE api_scheduler;

# 执行初始化脚本
psql -U postgres -d api_scheduler -f src/main/resources/sql/init.sql
```

### 3️⃣ 配置数据库连接
编辑 `src/main/resources/application.yml`：
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/api_scheduler
    username: your_username
    password: your_password
```

### 4️⃣ 启动应用
```bash
# 方式一：Maven启动
mvn spring-boot:run

# 方式二：编译后启动
mvn clean package
java -jar target/springboot-api-scheduler-1.0-SNAPSHOT.jar
```

### 5️⃣ 访问系统
打开浏览器访问：**http://localhost:8080**
默认用户名密码：`admin`/`admin123`

---

## 📖 使用指南

### 🎯 创建你的第一个API任务

1. **点击"添加任务"按钮**
2. **填写基本信息**：
   - 任务名称：`TEST DEMO API`
   - URL：`http://localhost:8080/demo/test?my=1`
   - 方法：`GET`
3. **设置定时规则**：
   - 点击"每30分钟"按钮自动填充Cron表达式
4. **保存并启动任务** 🎉

### ✅ 配置断言验证 ([ASSERTION_GUIDE.md](ASSERTION_GUIDE.md))

1. **进入任务管理页面**
2. **点击对应任务的"断言"按钮**
3. **配置断言规则**：
   - 选择断言类型（HTTP状态码、JSON包含关键字、JSON路径）
   - 输入期望值
4. **保存断言配置**

### 🎨 主题切换详细说明 ([THEME_GUIDE.md](THEME_GUIDE.md))

查看完整的主题切换功能文档，包括：
- 七种主题的详细设计说明（含暗夜深色模式）
- 主题白名单校验与非法值回退
- 技术实现原理
- 自定义主题开发指南

### 🔔 配置警报通知 ([ALERT_GUIDELINE.md](ALERT_GUIDELINE.md) )

1. **进入任务管理页面**
2. **点击"警报配置"按钮**
3. **配置警报参数**：
   - 设置失败率阈值（如50%）
   - 设置检查时间窗口（如30分钟）
   - 配置接收警报的API地址
   - 设置请求方法、请求头和请求体
4. **启用警报功能**
5. **保存配置**

### 📈 查看数据统计

系统提供完整的数据统计分析功能，帮助您全面了解API任务的运行情况：

1. **进入数据统计页面**
   - 点击导航栏的「📈 数据统计」菜单

2. **筛选数据范围**
   - **时间范围**：选择1天、3天、7天、15天或30天
   - **任务筛选**：可选择特定任务或查看所有任务
   - 点击「刷新数据」按钮手动更新

3. **查看核心指标**
   - 8个彩色统计卡片实时显示关键数据
   - 包括：总任务数、运行中、执行次数、警报总数、成功/失败次数、成功率、平均响应时间

4. **分析数据趋势**
   - **每日趋势图**：查看请求次数和错误率的变化趋势
   - **状态分布图**：了解任务状态占比情况
   - **响应码分布**：分析HTTP状态码分布，识别异常
   - **错误趋势图**：追踪错误发生频率，定位问题时段

5. **查看执行记录**
   - 底部表格显示最近10条执行记录
   - 包含任务名称、URL、状态码、响应时间等详细信息

### 🎨 主题切换使用

系统内置七套视觉主题，可在导航栏右侧的**主题下拉框**（登录页在右上角）随时切换：

| 主题 | 风格 |
|---|---|
| 🖥️ 现代化（默认） | 紫色渐变、圆角卡片、柔和阴影 |
| ◻️ 极简风 | 黑白灰、细边框、弱阴影 |
| 🌊 海洋蓝 | 深海蓝渐变导航、浅蓝背景 |
| 💎 翡翠绿 | 墨绿渐变导航、薄荷绿背景 |
| 🌇 落日橙 | 橙红渐变导航、暖米色背景 |
| 🌙 暗夜 | 全站深色模式，表格/表单/模态框/分页等深色适配 |
| 🍄 马里奥 | 复古像素风、像素边框与砖块纹理 |

**切换方法**：
- 在页面导航栏右侧找到主题下拉框，选择目标主题即可即时切换
- 偏好保存在 `localStorage.theme`；无效值会按白名单自动回退默认主题 `modern`
- 详见 [THEME_GUIDE.md](THEME_GUIDE.md)

### 📋 Cron表达式模板

我们为你准备了常用的Cron表达式模板：

⏰ **高频执行**
- 每1分钟：`0 */1 * * * ?`
- 每5分钟：`0 */5 * * * ?`
- 每30分钟：`0 */30 * * * ?`

📅 **定时执行**
- 每天凌晨：`0 0 0 * * ?`
- 每天8:30：`0 30 8 * * ?`
- 工作日9点：`0 0 9 ? * MON-FRI`

---

## 🔧 API接口文档

### 任务管理接口
```http
GET    /api/tasks              # 获取所有任务
POST   /api/tasks              # 创建新任务
PUT    /api/tasks/{id}         # 更新任务
DELETE /api/tasks/{id}         # 删除任务
POST   /api/tasks/{id}/start   # 启动任务
POST   /api/tasks/{id}/pause   # 暂停任务
POST   /api/tasks/{id}/execute # 立即执行任务
```

### 日志查询接口
```http
GET    /api/responses          # 获取执行日志
GET    /api/responses/task/{taskId}  # 获取指定任务日志
```

### 警报相关接口
```http
POST   /api/alert/config       # 保存警报配置
GET    /api/alert/config/{taskId} # 获取任务警报配置
POST   /api/alert/enable/{taskId} # 启用任务警报
POST   /api/alert/disable/{taskId} # 禁用任务警报
GET    /api/alert/records/{taskId} # 获取任务警报记录
GET    /api/alert/records      # 获取所有警报记录（支持筛选和分页）
```

### 数据统计接口
```http
GET    /api/statistics              # 获取完整统计数据（支持days和taskId参数）
GET    /api/statistics/tasks        # 获取任务概览
GET    /api/statistics/executions   # 获取执行概览
GET    /api/statistics/alerts       # 获取警报概览
GET    /api/statistics/status-distribution  # 获取任务状态分布
GET    /api/statistics/daily-trend  # 获取每日趋势数据
GET    /api/statistics/response-codes  # 获取响应码分布
GET    /api/statistics/recent       # 获取最近执行记录
GET    /api/statistics/errors       # 获取错误统计（支持days和taskId参数）
```

### 测试接口
```http
GET    /demo/test              # GET测试接口
POST   /demo/test              # POST测试接口
GET    /demo/echo              # GET回显接口
POST   /demo/echo              # POST回显接口
```

---

## 📁 项目结构

```
springboot-api-scheduler/
├── 📂 src/main/java/com/software/dev/
│   ├── 📂 controller/         # REST控制器
│   ├── 📂 entity/            # 实体类
│   ├── 📂 mapper/            # MyBatis Mapper
│   ├── 📂 service/           # 业务逻辑层
│   ├── 📂 listener/          # 应用监听器
│   └── 📄 Main.java          # 启动入口
├── 📂 src/main/resources/
│   ├── 📂 mapper/            # SQL映射文件
│   ├── 📂 sql/               # 数据库脚本
│   ├── 📂 static/            # 静态资源
│   ├── 📂 templates/         # 页面模板
│   ├── 📄 application.yml    # 应用配置
│   └── 📄 logback-spring.xml # 日志配置（Logback）
├── 📄 pom.xml                # Maven配置
└── 📄 README.md              # 项目文档
```

---

## ⚙️ 配置说明

### 🎛 mybatis配置 (application.yml)
```yaml
mybatis:
  mapper-locations: classpath:mapper/*.xml
  type-aliases-package: com.software.dev.entity
```

### 📝 日志配置 (logback-spring.xml)
- 已从 Log4j2 迁移至 Logback（`spring-boot-starter-logging`），不再包含 `log4j-core` 与 `log4j2.xml`
- 支持控制台和文件双重输出，默认文件 `logs/api-scheduler.log`
- 文件按天 + 单文件 100MB 滚动（`logs/api-scheduler.log.yyyy-MM-dd.i.gz`），保留 10 天历史，总大小上限 1GB
- 日志级别在 `application-dev.yml` 的 `logging.level` 中配置，格式与文件路径在 `logback-spring.xml` 中配置

### 🌐 context-path 自适应

支持 Spring Boot 标准配置 `server.servlet.context-path`（也支持环境变量 `SERVER_CONTEXT_PATH`，默认空即根路径）：

```yaml
server:
  servlet:
    context-path: /scheduler
```

或启动时指定：

```bash
java -jar target/springboot-api-scheduler-1.0-SNAPSHOT.jar --server.servlet.context-path=/scheduler
# 访问 http://localhost:8080/scheduler
```

页面链接、HTMX 片段请求（`th:hx-get` / `th:hx-post`）、静态资源、分页链接、未登录跳转（含 `HX-Redirect`）与前端 401 登录跳转均已适配 context-path。

### 🔐 环境变量（加密存储）

- 在导航栏「🔐 环境变量」中维护变量（如 `API_TOKEN`、`BASE_URL`），值使用 jasypt 加密后写入 `env_variable.var_value`，页面/列表只展示 `••••••••` 掩码，编辑时留空表示保持原值
- 在任务的「请求地址」「请求头」「请求参数（请求体）」中用 `${变量名}` 引用，例如：
  - URL：`https://api.example.com/v1/users?token=${API_TOKEN}`
  - 请求头：`{"Authorization": "Bearer ${API_TOKEN}"}`
- 执行时仅解密**启用**的变量并替换；若引用了未定义或已停用的变量，任务会直接失败并在执行日志的错误信息中提示变量名
- 执行日志（`api_response`）保存的是未解析的原始模板（仍为 `${API_TOKEN}`），不会把明文密钥写入请求日志
- 已有数据库升级请执行 `sql/incremental/V1.2.0__add_env_variable.sql`（或直接运行 `IncrementalDdlRunner`）

### 🔐 依赖升级说明

- Spring Boot 4.x 将 Web MVC 拆分为 `spring-boot-starter-webmvc`，OkHttp 5.x 的 JVM 实现坐标改为 `okhttp-jvm`，本项目已同步调整。
- jasypt-spring-boot 6.x 将默认 PBE 迭代次数提高为 600000，为使存量 `ENC(...)` 密文继续可解密，`application-dev.yml` 显式设置 `jasypt.encryptor.key-obtention-iterations: 1000`。新生成的密文如需使用更高迭代次数，请同步调整该配置。

### ⏱ 任务执行行为 (TaskSchedulerServiceImpl)

| 项目 | 说明 |
|---|---|
| 支持方法 | `GET` / `HEAD` / `POST` / `PUT` / `DELETE` / `PATCH`；任务表单提供 GET、POST、PUT、DELETE、PATCH，HEAD 可通过 API 直接配置 |
| 参数与请求体 | `GET`：`parameters`（JSON）自动转换为 URL 查询参数；`POST` / `PUT` / `PATCH`：`parameters` 原样作为 JSON 请求体（`Content-Type: application/json; charset=utf-8`）；`DELETE`：`parameters` 非空时携带 JSON 请求体，为空时发送无请求体 DELETE |
| 超时 | `timeout` 字段按**毫秒**解释，默认 `30000`；执行时通过 `OkHttpClient.callTimeout` 覆盖整个调用周期（DNS 解析 + 连接 + 写入 + 读取），并从共享连接池的 client 派生，开销可忽略 |
| 失败处理 | 不支持的方法抛 `IllegalArgumentException`；网络/超时异常记录到响应日志的 `error_message`，不中断后续调度 |

### 🗂 数据保留策略

| 数据 | 保留时长 | 清理方式 |
|---|---|---|
| 响应日志（`api_response`） | 30 天 | 每天 02:00 定时任务按 `execute_time` 删除过期记录（`ApiResponseServiceImpl#cleanExpiredResponses`） |
| 警报记录（`alert_record`） | 30 天 | 每天 02:00 定时任务自动清理（与响应日志保持一致） |

> 清理任务执行失败只记录错误日志，不影响调度与页面查询；如需调整保留时长，修改对应 `@Scheduled` 方法中的 `minusDays(30)` 即可。

---

## 🎯 使用场景

### 📊 数据采集
- 定时抓取第三方API数据
- 监控接口可用性
- 数据同步任务

### 🔔 系统监控
- 服务健康检查
- 性能指标收集
- 异常告警通知

### 🔄 业务自动化
- 定时发送邮件/短信
- 数据报表生成
- 缓存预热任务

---

## 🚀 性能特点

- **⚡ 启动快速** - SpringBoot原生优势，秒级启动
- **💾 内存占用低** - 轻量级架构，资源消耗少
- **🔄 高并发支持** - 异步任务调度，支持大量并发任务
- **📈 可扩展** - 标准SpringBoot架构，易于扩展


---

## 📋 更新日志

### v2.0 (2025~Now)
✨ spring-boot-UrlTaskScheduler全新改名为springboot-api-scheduler

| 日期         | 更新内容                                                                                                            |
|------------|-----------------------------------------------------------------------------------------------------------------|
| 2026-12-24 | 🔔 警报迭代 1：按任务独立保存与检查配置（修复多任务互相覆盖）、失败判定纳入网络/超时错误与 HTTP≥400（不再只看断言）、保存参数校验、支持 PUT 通知与正确解析 JSON 请求头、保持每小时检查、文档同步 ✅ 任务管理：cURL 导入（`CurlParser`）、复制任务（暂停副本并复制断言）、加密环境变量与 `${KEY}` 占位符解析（列表掩码、日志不落密钥）、批量启用/停用（兼容原 start/pause action）✅ 修正任务超时默认值为 30000 毫秒 ✅ 新增 V1.2.0 增量 SQL 与 34 个单元测试 |
| 2026-12-21 | 🔐 依赖全面升级：Spring Boot 4.2.1 / MyBatis 3.6.0 / OkHttp 5.5.1 / fastjson2 2.0.66 / PostgreSQL 42.7.15 / jasypt 6.0.0 / Bootstrap 5.3.9 / htmx 2.0.11 / Alpine 3.17.6 ✅ Log4j2 迁移至 Logback（logback-spring.xml）✅ 七套主题，新增极简风/海洋蓝/翡翠绿/落日橙/暗夜（全站深色，感谢@[yangjinhe](https://github.com/yangjinhe)的PR）✅ 主题切换改为下拉选择并增加白名单校验与非法值回退 ✅ 全面适配 `server.servlet.context-path` ✅ UI 易用性：任务搜索、全选/批量操作栏、操作下拉菜单、日志快捷时间与每页条数、密码显隐、Toast/进度条等 |
| 2026-11-08 | ✅ 请求方法扩展为 GET/HEAD/POST/PUT/DELETE/PATCH，非 GET 请求体统一取 `parameters`（DELETE 可选带体）✅ 超时改用 OkHttp `callTimeout` 按毫秒覆盖全链路 ✅ `api_response` 响应日志新增 30 天自动清理（每天 02:00） |
| 2026-10-10 | ✅ 新增简易任务编排：触发类型（定时调度/被链式调用）、完成后按条件（任意/断言成功/断言失败）链式触发下游任务、任务链可视化页面 /chains ✅ 新增版本化增量 DDL 管理与执行时间记录 [SQL_INCREMENTAL_GUIDE.md](SQL_INCREMENTAL_GUIDE.md) |
| 2026-10-05 | ✅ 前端改造为 Thymeleaf + HTMX + Alpine.js 多页应用 [FRONTEND_GUIDE.md](FRONTEND_GUIDE.md) ✅ 任务表单新增 Cron 常用表达式快速选择助手 ✅ 修复新建任务后任务页 500 等问题 |
| 2026-05-03 | ✅ 新增数据统计功能，支持多维度数据分析与可视化图表展示 |
| 2026-02-20 | ✅ 新增双主题切换功能（现代化/马里奥像素风）✅ 任务列表卡片式布局优化|
| 2025-12-19 | ✅ 前端优化为Vue3+View UI PLUS[FRONTEND_GUIDE.md](FRONTEND_GUIDE.md) |
| 2025-12-08 | ✅ 引用jasypt对数据库密码进行加密，🉑用EncryptPassword进行加密解密操作。✅ 解耦配置文件,通过java -jar springboot-api-scheduler-1.0-SNAPSHOT.jar --spring.profiles.active=dev启用 |
| 2025-11-27 | ✅ Alert警报功能上线 [ALERT_GUIDELINE.md](ALERT_GUIDELINE.md)  🔧 GET请求当请求方法为GET且存在参数配置时，将自动将parameters中的键值对转换为URL查询参数 |
| 2025-11-26 | 🔧 修复日志界面筛选和分页功能                                                                                                |
| 2025-11-25 | 🆙 日志界面新增日期查询功能以及刷新功能、刷新1s防抖功能、分页功能                                                                             |
| 2025-11-24 | 🔧 修复Maven打包JAR问题 🔧 OkHttpClient配置忽略SSL 🆙 日志界面支持筛选功能,也支持从任务列表点击日志功能跳转 🆙 任务列表界面新增复制功能,一键复制API 🆙 断言设置指引优化     |
| 2025-11-23 | ✅ 断言功能重构 [ASSERTION_GUIDE.md](ASSERTION_GUIDE.md)                                                               |
| 2025-11-22 | ✅ 重构项目 ✅ 用户登录功能                                                                                                 |



### v1.0 (2019~2022)
| 日期 | 更新内容 |
|------|----------|
| 2022-11-26 | 回滚页面到旧版本并进行优化 |
| 2022-03-06 | 实现响应推断处理逻辑，优化UI显示逻辑 |
| 2022-02-25 | 修复Token页面，新增Assumption内容 |
| 2022-02-20 | 基于墨菲安全进行安全扫描，更新相关依赖 |
| 2021-03-28 | 优化以及修复请求、响应，UI优化，修复执行问题，新增登录功能 |
| 2021-03-27 | 重启项目2.0版本，UI改版，UrlRequest优化 |
| 2019-04-28 | UrlPlus之Url追加Token参数功能，token配置功能，优化gitignore |
| 2019-04-11 | 优化管理页面，修复一些细节问题，新增日志查看功能，新增travis |
| 2019-04-07 | 优化核心模块核心状态的封装，包含状态变更简化，管理界面优化 |
| 2019-04-03 | UrlJob里面的Log信息优化 |
| 2019-03-18 | 一些简单的页面 |
| 2019-03-15 | 分离新旧接口，新封装的再UrlTaskController里面，quartz原生的在JobController里面 |

---

## 🤝 贡献指南

欢迎提交Issue和Pull Request！

1. Fork 本项目
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 开启 Pull Request

---

## 📄 开源协议

本项目采用 MIT 协议 - 查看 [LICENSE](LICENSE) 文件了解详情
