# AI 健康监测微服务（ai-service）

校园健康管理系统 AI 模块。基于 **Python Flask + scikit-learn**，通过 RESTful API
为 SSM(Java) 后端提供健康数据分析服务（对应《需求规格说明书》2.1 / 5.3 / UC-06~UC-14）。

## 技术栈

| 组件 | 说明 |
|---|---|
| Flask 3.x | HTTP 微服务框架 |
| scikit-learn | 孤立森林（IsolationForest）无监督异常检测 |
| NumPy | 数值计算 |
| joblib | 模型持久化 |

## 对外接口（规格书 5.3）

| 路径 | 方法 | 说明 |
|---|---|---|
| `/api/ai/analyze` | POST | 单用户健康数据分析（正常/预警/异常 + 评分 + 建议） |
| `/api/ai/batch-analyze` | POST | 批量用户健康数据分析（每日 02:00 定时任务调用） |
| `/api/ai/report` | POST | AI 个人健康报告生成 |
| `/api/ai/trend` | GET | 校园健康趋势分析（由后端传入近N天状态计数） |
| `/api/ai/health` | GET | 健康检查 |
| `/api/ai/model` | GET | 模型运行状态/版本（供管理端 AI 模型管理） |
| `/api/ai/chat` | POST | AI 健康咨询（症状问答，DeepSeek 大模型 + 知识库兜底） |

## AI 健康咨询（症状问答）

小程序「AI 健康咨询」页 → Java `/ai/chat` → 本服务 `/api/ai/chat` → DeepSeek（OpenAI 兼容接口），
请求体携带用户健康摘要（档案 + 近30天打卡统计 + 最近AI分析），让回复贴合个人情况。

- **system prompt**（`chat.py`）：校医院 AI 健康助理角色 + 免责声明 + 急症红线（体温≥39℃/呼吸困难等先引导就医）+ 数据使用边界
- **多轮对话**：小程序携带最近若干轮历史（`history` 字段）
- **降级保障**：未配置 Key / 网络异常 / 超时时自动回退内置知识库（`kb.py`，15+ 常见症状 + 急症识别），保证演示不中断
- **Key 配置**：编辑 `llm_config.json`（`api_key` 填 DeepSeek Key，也可用环境变量 `LLM_API_KEY`/`LLM_BASE_URL`/`LLM_MODEL` 覆盖），
  Key 仅存服务端，不进小程序与数据库；`base_url`/`model` 可换成任意 OpenAI 兼容服务商
- **记录**：一问一答由 Java 落 `T_AI_CHAT` 表，管理后台「AI 模型管理」可查看全校咨询记录
- **联调状态**：已用真实 DeepSeek Key 端到端联调验证（回复 `source=llm`、`model=deepseek-chat`，并能结合注入的健康摘要给出针对性建议）

```json
// llm_config.json 示例
{ "enabled": true, "base_url": "https://api.deepseek.com",
  "api_key": "sk-...", "model": "deepseek-chat" }
```

## 判定逻辑

1. **规则引擎**（`rules.py`）：严格按规格书 3.4 阈值表判定正常/预警/异常，
   并支持连续天数升级预警（如：体温连续3天≥37.3℃→发热预警、睡眠连续5天<5小时→睡眠不足预警）。
2. **孤立森林**（`ml_model.py`）：多维特征异常检测，作为规则引擎辅助信号
   （规则判正常但模型认为偏离时，追加“综合预警”）。
3. **健康评分**：0~100 分，按预警/异常项扣分计算，规则透明可解释。
4. **建议知识库**（`rules.ADVICE`）：按异常指标匹配个性化建议（饮食/运动/作息），
   对应 UC-08 AI 健康建议生成。

## 运行

双击 `start.bat`（或手动执行 `python app.py`），默认监听 `http://localhost:5000`。
首次运行会自动创建 `.venv` 虚拟环境、安装依赖、若无 `model.pkl` 则离线训练模型。

> Java 后端通过 `backend/src/main/resources/jdbc.properties` 中的
> `ai.service.url=http://localhost:5000` 与 `ai.service.enabled=true` 接入本服务。
