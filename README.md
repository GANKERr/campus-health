# 校园健康管理系统（SSM + 微信小程序 + Oracle + AI 健康监测）

> 毕业设计项目：《基于 SSM + 微信小程序 + AI 健康监测的校园健康管理系统的设计与实现》
> 实现范围：**后端（SSM） + 数据库（Oracle） + AI 健康监测微服务（Python/Flask + scikit-learn） + 前端（微信小程序） + 管理后台（Web）**，AI 模块已实现并接入。

---

## 一、系统简介

本系统面向高校在校学生、教职工及校医院管理人员，实现校园健康数据的数字化管理。用户通过微信小程序完成注册登录、健康档案维护、每日健康打卡、健康记录与趋势查询、疫苗/体检记录查看；管理员通过 Web 管理后台完成用户管理、健康数据查看与导出、疫苗登记、体检录入、公告发布及健康大屏统计。

## 二、技术栈

| 层次 | 技术 |
|------|------|
| 后端 | Java 8、Spring 5.x、Spring MVC 5.x、MyBatis 3.5、Druid、JWT、BCrypt |
| 数据库 | Oracle 19c / 21c XE |
| AI 微服务 | Python 3.8+、Flask 3.x、scikit-learn（孤立森林）、DeepSeek（大模型 API）、NumPy、joblib |
| 前端 | 微信小程序（原生框架）、Canvas 2D 折线图 |
| 管理后台 | HTML + CSS + JavaScript + Chart.js |
| 构建 | Maven、Apache Tomcat 9.0 |
| 日志 | SLF4J + Logback |

## 三、项目结构

```
campus-health/
├── sql/                          # 数据库脚本
│   ├── 01_schema.sql             # 建表 DDL（10张业务表 + 序列 + 视图）
│   ├── 02_data.sql               # 初始数据（管理员/演示用户/示例数据）
│   ├── 03_data_supplement.sql    # 补录数据（每日打卡/消息）
│   ├── 04_ai_schema.sql          # AI 模块增量表（T_AI_ANALYSIS）
│   └── 05_ai_chat_schema.sql     # AI 咨询增量表（T_AI_CHAT）
├── backend/                      # SSM 后端（Maven WAR 工程）
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/campus/health/
│       │   ├── common/           # 统一响应/异常/JWT/拦截器/工具
│       │   ├── controller/       # RESTful 控制器（auth/user/profile/record/vaccine/physical/announcement/notice/stat/ai）
│       │   ├── service/          # 业务层（接口 + 实现）
│       │   ├── mapper/           # MyBatis Mapper 接口
│       │   ├── entity/           # 实体类
│       │   └── task/             # 定时任务（打卡提醒/解锁清理/AI 全校批量分析）
│       └── resources/
│           ├── spring/           # spring-context / spring-mvc 配置
│           ├── mapper/           # MyBatis XML
│           ├── jdbc.properties   # 数据库/JWT/AI 服务地址等配置
│           └── logback.xml
├── ai-service/                   # AI 健康监测微服务（Python Flask，端口 5000）
│   ├── app.py                    # Flask 接口（analyze/batch-analyze/report/trend/health/model/chat）
│   ├── rules.py                  # 规则引擎：AI 阈值表 + 连续天数升级预警 + 建议知识库
│   ├── ml_model.py               # 孤立森林（IsolationForest）异常检测模型
│   ├── analyzer.py               # 规则+模型融合编排 / 个人报告 / 校园趋势
│   ├── chat.py                   # AI 健康咨询编排（DeepSeek 大模型 + 知识库降级）
│   ├── llm.py / llm_config.json  # 大模型客户端与 Key 配置（OpenAI 兼容，可换服务商）
│   ├── kb.py                     # 内置症状知识库（兜底回答，15+ 常见症状 + 急症识别）
│   ├── train.py / model.pkl      # 模型离线训练脚本与产物
│   ├── requirements.txt          # flask/scikit-learn/numpy/joblib
│   ├── start.bat                 # Windows 一键启动
│   └── README.md
├── miniprogram/                  # 微信小程序
│   ├── app.js / app.json / app.wxss
│   ├── utils/                    # request 封装 / 工具函数
│   └── pages/                    # login/register/index/checkin/records/trend/aihealth/aichat/profile/vaccine/physical/notice/mine/admin
└── admin-web/                    # 管理后台（纯静态页面）
    ├── index.html                # 登录
    ├── dashboard.html            # 健康大屏
    ├── users.html                # 用户管理
    ├── records.html              # 健康数据
    ├── vaccines.html             # 疫苗管理
    ├── physical.html             # 体检管理
    ├── announcements.html        # 公告管理
    ├── system-settings.html      # 系统设置
    └── ai-model.html             # AI 模型管理（状态/手动触发/预警日志）
```

## 四、功能清单

### 4.1 用户端（微信小程序）
| 模块 | 功能 |
|------|------|
| 登录注册 | 账号密码登录（连续失败5次锁定30分钟）、注册（身份/学号/手机号/密码校验）、微信登录（模拟） |
| 首页 | 今日打卡状态、快捷功能入口、近7天概览、系统公告 |
| 健康打卡 | 录入体温/步数/睡眠/心率/血压，支持补录前7天，异常规则自动判定并提示 |
| 健康记录 | 日期范围/异常筛选、分页列表、Canvas 折线图（体温/步数/睡眠/心率切换） |
| 健康档案 | 身高/体重/血型/过敏史/病史/紧急联系人，BMI 自动计算与等级提示 |
| AI 健康助手 | 健康评分(0~100)、最近一次 AI 分析状态、预警项明细、个性化建议、近7天评分趋势 |
| AI 健康咨询 | 用户主动描述症状，AI(DeepSeek 大模型)结合本人健康档案/打卡给出处理建议与就医提示；内置知识库兜底；历史可回显 |
| 我的疫苗 | 个人接种记录（按时间倒序） |
| 体检报告 | 按年度查看体检指标明细，异常指标高亮 |
| 消息中心 | 系统/健康预警(AI)/疫苗/体检通知，未读角标、标记已读 |
| 我的 | 个人资料、修改密码、退出登录（管理员额外显示控制台入口） |

### 4.2 管理端（Web 管理后台）
| 模块 | 功能 |
|------|------|
| 健康大屏 | 用户/打卡/异常统计卡片、近7天打卡趋势图、异常指标分布图 |
| 用户管理 | 条件分页查询、启用/禁用账号（管理员不可操作） |
| 健康数据 | 全校打卡记录查询、异常筛选、CSV 导出 |
| 疫苗管理 | 登记接种记录（按学号查询用户）、分页查询、删除 |
| 体检管理 | 新增体检记录（含 JSON 明细项目）、分页查询、删除 |
| 公告管理 | 发布/编辑/上架/下架/删除公告 |
| AI 模型管理 | AI 服务/模型运行状态、一键手动触发全校分析、近7天分析汇总、预警日志分页筛选、全校健康咨询记录查询 |

### 4.3 系统服务
- 定时任务：每日 8:00 向未打卡用户推送站内打卡提醒；每日 2:00 清理过期登录锁定；每日 2:00 全校 AI 健康数据批量分析
- AI 健康监测（UC-06~08，详见第九节）：
  - 判定引擎：AI 阈值表（正常/预警/异常三级）+ 连续天数升级预警（发热/睡眠不足）+ 孤立森林模型辅助异常检测
  - 健康评分 0~100 与个性化建议（饮食/运动/作息知识库）
  - 预警闭环：状态为预警/异常时自动生成 HEALTH_WARNING 站内消息；异常级同步通知管理员
  - 打卡事务提交后异步触发单用户即时分析（不阻塞打卡响应）
- AI 健康咨询（UC-08 延伸）：小程序「AI 健康咨询」用户主动提问症状 → DeepSeek 大模型结合本人健康数据回复（知识库兜底），问答落 T_AI_CHAT

## 五、数据库设计（Oracle 19c）

| 表 | 说明 |
|----|------|
| T_USER | 用户表（学生/教职工/管理员，BCrypt 密码） |
| T_HEALTH_PROFILE | 健康档案表（身高/体重/BMI/血型/过敏史/病史/紧急联系人） |
| T_HEALTH_RECORD | 每日健康打卡表（体温/步数/睡眠/心率/血压 + 异常标记） |
| T_VACCINE_RECORD | 疫苗接种记录表 |
| T_PHYSICAL_EXAM / T_PHYSICAL_ITEM | 体检记录主表 + 项目明细表 |
| T_ANNOUNCEMENT | 系统公告表 |
| T_NOTICE | 站内消息表 |
| T_OPERATION_LOG | 操作日志表 |
| T_USER_TOKEN | 登录令牌表（预留） |
| T_AI_ANALYSIS | AI 健康分析结果表（每用户每天：状态/评分/预警项/建议/模型版本） |
| T_AI_CHAT | AI 健康咨询记录表（用户问题/AI 答复/来源 LLM·KB/模型） |

安全设计：密码 BCrypt 加密、JWT 24h Token 鉴权（拦截器）、MyBatis 参数化查询（`#{}`）防 SQL 注入、数据最小化（用户仅能访问自身数据）。

## 六、部署运行指南

### 6.1 环境准备
- JDK 1.8+
- Oracle 19c（或 Oracle 11g+，注意修改连接串）
- Apache Tomcat 9.0
- Maven 3.6+
- 微信开发者工具（预览小程序）

### 6.2 初始化数据库
```sql
-- 以 DBA 身份创建用户（注意：需包含 CREATE VIEW，否则建视图报 ORA-01031）
DROP USER health CASCADE;
CREATE USER health IDENTIFIED BY health123;
GRANT CONNECT, RESOURCE TO health;
GRANT CREATE TABLE, CREATE VIEW, CREATE SEQUENCE,
      CREATE PROCEDURE, CREATE TRIGGER TO health;   -- 或直接 GRANT DBA TO health;
GRANT UNLIMITED TABLESPACE TO health;

-- 以 health 用户连接后执行
@01_schema.sql
@02_data.sql

-- AI 模块增量表（已含 AI 健康监测/咨询功能的项目执行）
@04_ai_schema.sql
@05_ai_chat_schema.sql
```

> 连接串按版本调整：Oracle 21c XE 默认 PDB 为 `XEPDB1`，19c 多租户按实际 PDB 名（如 `ORCLPDB1`），单实例 SID 方式用 `jdbc:oracle:thin:@localhost:1521:XE`（详见 `jdbc.properties` 注释）。

### 6.3 修改配置
编辑 `backend/src/main/resources/jdbc.properties`：
```properties
jdbc.url=jdbc:oracle:thin:@//localhost:1521/XEPDB1
jdbc.username=health
jdbc.password=health123
```

### 6.4 打包部署后端
```bash
cd backend
mvn clean package -DskipTests
# 部署为 Tomcat 根应用（接口地址 http://localhost:8080/...，前端无需 contextPath 前缀）：
cp target/campus-health.war $TOMCAT_HOME/webapps/ROOT.war
```

> ⚠️ 部署为 `ROOT.war` 时，若 `webapps/ROOT` 目录已存在（Tomcat 默认欢迎页），需先删除该目录再复制 WAR，否则不会正确替换。
> ⚠️ 使用 JDK 17 运行需保留 `javax.xml.bind:jaxb-api` 依赖（jjwt 0.9.1 依赖 JAXB 的 DatatypeConverter，JDK 9+ 已移除）。

### 6.5 配置小程序
- 用微信开发者工具导入 `miniprogram/` 目录
- 修改 `miniprogram/app.js` 中的 `baseUrl` 为后端地址（默认已配置为 `http://localhost:8080`，对应 ROOT.war 部署）
- 开发阶段勾选「不校验合法域名」；正式发布需配置 HTTPS 域名

### 6.6 启动管理后台
- 将 `admin-web/` 部署到任意静态服务器，或直接双击 `index.html`
- 修改 `admin-web/js/common.js` 中 `API_BASE` 为后端地址（默认已配置为 `http://localhost:8080`）

### 6.7 启动 AI 健康监测服务（Python）
```bash
# 首次会自动创建 .venv、安装依赖；若无 model.pkl 会自动离线训练孤立森林模型
cd ai-service
start.bat            # Windows 双击即可，监听 http://localhost:5000
```
- 后端通过 `jdbc.properties` 接入：`ai.service.url=http://localhost:5000`、`ai.service.enabled=true`
- ⚠️ AI 服务为独立进程，重启电脑后需重新启动；未启动时后端定时任务自动跳过并记日志（规格 4a 次日重试），不会报错
- 启动后可自检：`curl http://localhost:5000/api/ai/health`

## 七、测试账号

| 角色 | 账号 | 密码 |
|------|------|------|
| 管理员 | admin | Admin@123456 |
| 学生 | 20230001 | User@123456 |
| 教职工 | 10001 | User@123456 |
| 学生 | 20230002 | User@123456 |

> 初始数据脚本中的 BCrypt 哈希已通过 BCryptPasswordEncoder 实际校验，与表格中明文密码一一对应，可直接登录使用。

## 八、API 概览

统一响应格式：`{"code":200,"message":"success","data":{}}`

| 模块 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 认证 | POST | /auth/register | 注册 |
| 认证 | POST | /auth/login | 账号密码登录 |
| 认证 | POST | /auth/wechat-login | 微信登录（模拟） |
| 用户 | GET | /user/info | 当前用户信息 |
| 用户 | PUT | /user/profile | 修改个人信息 |
| 用户 | POST | /user/password | 修改密码 |
| 档案 | GET/POST | /profile、/profile/save | 健康档案查询/保存 |
| 打卡 | POST | /record/checkin | 健康打卡 |
| 打卡 | GET | /record/page | 我的记录分页 |
| 打卡 | GET | /record/recent?days=7 | 近N天趋势 |
| 打卡 | GET | /record/today | 今日状态 |
| 疫苗 | GET | /vaccine/mine | 我的疫苗 |
| 体检 | GET | /physical/mine | 我的体检 |
| 公告 | GET | /announcement/list | 已发布公告 |
| 消息 | GET/POST | /notice/page、/notice/unread、/notice/read、/notice/read-all | 站内消息 |
| 管理 | GET | /user/admin/page | 用户分页 |
| 管理 | POST | /user/admin/status | 启用/禁用 |
| 管理 | GET | /record/admin/page | 全校打卡 |
| 管理 | GET/POST/DELETE | /vaccine/admin/* | 疫苗管理 |
| 管理 | GET/POST/DELETE | /physical/admin/* | 体检管理 |
| 管理 | GET/POST/PUT/DELETE | /announcement/admin/* | 公告管理 |
| 管理 | GET | /stat/dashboard | 健康大屏 |
| AI | GET | /ai/assistant | AI 健康助手（最近分析 + 评分 + 建议，学生） |
| AI | POST | /ai/chat | AI 健康咨询（症状问答，大模型） |
| AI | GET | /ai/chat/history | 我的健康咨询历史 |
| AI管理 | POST | /ai/admin/run | 手动触发全校批量分析 |
| AI管理 | GET | /ai/admin/model | AI 服务/模型运行状态 |
| AI管理 | GET | /ai/admin/alert/page | 健康预警日志分页（状态筛选） |
| AI管理 | GET | /ai/admin/summary | 近7天全校分析汇总（正常/预警/异常计数） |
| AI管理 | GET | /ai/admin/chat/page | 全校健康咨询记录分页（学号/姓名搜索） |

## 九、AI 健康监测模块（已实现）

AI 健康监测模块已实现并接入主系统（对应《需求规格说明书》2.1 / 3.4 / 5.3 / UC-06~UC-14）。实现方式：**独立 Python Flask 微服务**（`ai-service/`，端口 5000）+ SSM 后端集成，Java 通过 RestTemplate 调用。

### 9.1 整体架构

```
每日打卡(小程序) ──> /record/checkin (Java)
      │
      │ 事务提交后异步触发（不阻塞打卡响应）
      ▼
AiAnalyzeService ──HTTP──> Python Flask :5000
      │                     ├─ rules.py   规则引擎（规格书 3.4 阈值表）
      │                     ├─ ml_model.py 孤立森林异常检测（辅助信号）
      │                     └─ analyzer.py  规则+模型融合 / 评分 / 建议
      ▼
结果落库 T_AI_ANALYSIS（每用户每天一条，UK_AI_USER_DATE 覆盖当日）
      │
      └─ 预警/异常状态 ──> 生成 HEALTH_WARNING 站内消息（异常级同步通知管理员）
```

- 触发链路：① 每日 02:00 定时任务全校批量分析（`AiAnalysisTask`）；② 每次打卡事务提交后异步即时分析（`HealthRecordServiceImpl` 打卡后触发）；③ 管理端「AI 模型管理」一键手动触发。
- 数据不足保护：用户近 30 天打卡记录不足 7 天时自动跳过并落"数据不足"状态（规格 4a 次日重试，AI 服务未启动时同样跳过并记日志，不影响系统其他功能）。

### 9.2 判定逻辑（规格书 3.4 对齐）

1. **规则引擎**（`rules.py`）：体温/心率/睡眠/步数/BMI/血压按阈值表判定 正常(NORMAL)/预警(WARNING)/异常(ABNORMAL) 三级，支持连续天数升级预警（体温连续3天≥37.3℃→发热预警、睡眠连续5天<5小时→睡眠不足预警）。
2. **孤立森林**（`ml_model.py` + `model.pkl`）：取近 7 天数据聚合为 5 维特征做无监督异常检测，作为规则引擎的辅助信号——规则判正常但模型认为偏离时追加"综合预警"。
3. **健康评分**：0~100 分，按预警项(-8)/异常项(-13)扣分，规则透明可解释。
4. **建议知识库**（`rules.ADVICE`）：按异常指标匹配个性化建议（饮食/运动/作息），对应 UC-08。

### 9.3 数据库与接口

- 新增表 `T_AI_ANALYSIS`（见第五节），执行 `sql/04_ai_schema.sql` 增量脚本即可，不影响既有表。
- 对外接口见第八节 AI / AI管理 行；Python 微服务内部接口详见 `ai-service/README.md`。

### 9.4 部署说明

- 启动 Python 服务见 6.7（`start.bat`，首启自动建 .venv、装依赖、训练模型）。
- 后端开关：`backend/src/main/resources/jdbc.properties` 中 `ai.service.url` / `ai.service.enabled`。
- 权限：`/ai/assistant` 仅学生/教职工本人可用；`/ai/admin/**` 仅管理员（非管理员返回 403）。

### 9.5 AI 健康咨询（症状问答 · 大模型）

小程序「AI 健康咨询」页支持用户**主动提问症状**（如"我发烧了怎么办""最近总失眠"），AI 结合本人健康数据给出处理建议与就医提示：

- **链路**：小程序 `POST /ai/chat` → Java `AiChatService`（取本人健康摘要）→ Python `/api/ai/chat` → DeepSeek 大模型（OpenAI 兼容接口，`llm_config.json` 配置 Key）
- **安全**：system prompt 内置"校医院健康助手"角色与免责声明，急症（体温≥39℃/呼吸困难等）强制引导就医；Key 仅存服务端，不进小程序与数据库
- **降级**：未配置 Key/断网/超时自动回退 `kb.py` 内置知识库（15+ 常见症状），保证演示不中断
- **记录**：问答落 `T_AI_CHAT`（执行 `sql/05_ai_chat_schema.sql`），管理后台「AI 模型管理」新增健康咨询记录查询
- **联调状态**：已用真实 DeepSeek Key 端到端验证通过（`source=llm`、`model=deepseek-chat`，回复结合本人健康档案/打卡摘要）；未配置 Key/断网时自动走知识库兜底

---

—— 文档结束 ——
