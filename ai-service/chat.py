# -*- coding: utf-8 -*-
"""
AI 健康咨询（症状问答）编排层 —— 对应 UC-08 延伸「用户主动咨询 → AI 答复」
流程：
    1) Java 后端组装 payload（question / history / 健康摘要 healthContext）POST 本模块
    2) 组装 system prompt（校医院 AI 助手角色 + 免责声明 + 急症红线 + 数据使用边界）
    3) 调用 DeepSeek(OpenAI 兼容) 生成回复
    4) 大模型不可用/超时/失败 → 自动降级内置知识库(kb.py)，保证演示不翻车
返回：{source: "llm"|"kb", reply, model}
"""
from __future__ import unicode_literals

import kb
import llm

SYSTEM_PROMPT = (
    "你是「校园健康管理系统」的 AI 健康咨询助手，服务对象为高校在校学生与教职工。"
    "你的定位是健康科普与初步建议，绝不是医生，不能作出医疗诊断。\n"
    "回答必须遵守以下规则：\n"
    "1. 用语温和、清晰、结构化，使用简体中文；回复控制在 300 字以内，可适当用短句与编号，不要输出 Markdown 表格。\n"
    "2. 对每个症状先给可操作的处理建议（休息/饮食/观察要点等），再说明什么情况必须尽快到校医院或就医。\n"
    "3. 涉及用药时务必注明“请按说明书并在医师/药师指导下使用”，不推荐处方药。\n"
    "4. 涉及紧急情况（体温≥39℃持续不退、呼吸困难、剧烈胸痛、意识不清、大出血等）必须第一时间明确建议立即就医或拨打120。\n"
    "5. 如用户描述的症状不明确，先追问关键信息（持续时间、伴随症状、严重程度），再给建议。\n"
    "6. 不要编造用户个人数据中没有的信息；不要输出任何医疗诊断结论（如“你这是XX病”），只做风险提示与就医建议。\n"
    "7. 如果系统提供了该用户的健康摘要（身高体重BMI/过敏史/近期打卡统计/最近AI分析），可参考以让建议更贴合个人情况，"
    "但不要逐字罗列用户隐私数据。\n"
    "8. 对话是多轮历史，请结合上下文连贯作答；如与健康无关或涉及不当内容，礼貌引导回健康话题。\n"
    "9. 结尾固定提醒：“以上建议仅供参考，如有不适请及时到校医院就诊。”\n"
)


def _build_summary(health_ctx):
    """把 Java 传来的健康摘要转成一段简短的、可直接放进 prompt 的文本。
    health_ctx 结构（Java 组装，key 均为可选）：
      {profile:{bmi,bloodType,allergy}, stats:{days,avgSleep,avgSteps,avgRestHr,maxTemp},
       latestAnalysis:{status,score,warnItems,suggestion}}
    """
    if not isinstance(health_ctx, dict):
        return ""
    lines = []
    profile = health_ctx.get("profile") or {}
    if profile.get("bmi") is not None:
        lines.append("BMI：%s" % profile.get("bmi"))
    if profile.get("bloodType"):
        lines.append("血型：%s" % profile.get("bloodType"))
    if profile.get("allergy"):
        lines.append("过敏史：%s" % profile.get("allergy"))
    stats = health_ctx.get("stats") or {}
    if stats.get("days"):
        lines.append("近30天有效打卡：%s天" % stats.get("days"))
    if stats.get("avgSleep") is not None:
        lines.append("近30天平均睡眠：%s小时/天" % stats.get("avgSleep"))
    if stats.get("avgSteps") is not None:
        lines.append("近30天平均步数：%s步/天" % stats.get("avgSteps"))
    if stats.get("avgRestHr") is not None:
        lines.append("近30天平均心率：%s次/分" % stats.get("avgRestHr"))
    if stats.get("maxTemp") is not None:
        lines.append("近30天最高体温：%s℃" % stats.get("maxTemp"))
    latest = health_ctx.get("latestAnalysis") or {}
    if latest.get("status"):
        status_cn = {"NORMAL": "正常", "WARNING": "预警", "ABNORMAL": "异常"}.get(
            latest.get("status"), latest.get("status"))
        seg = "最近AI健康分析：状态【%s】" % status_cn
        if latest.get("score") is not None:
            seg += "，健康评分%s分" % latest.get("score")
        if latest.get("warnItems"):
            seg += "；预警项：%s" % latest.get("warnItems")
        lines.append(seg)
    return "；".join(lines) if lines else ""


def _emergency_reply(question):
    """急症关键词预检：命中立即给就医引导（不依赖 LLM 是否可用）。"""
    if any(k in question for k in kb.EMERGENCY_KEYWORDS):
        return ("你描述的情况可能属于紧急状况，请务必重视！请立即在同学/辅导员陪同下前往校医院或拨打120，"
                "不要自行等待。途中保持镇静。以上提示仅供参考，请以医生意见为准。")
    return None


def chat(payload):
    """入口。payload: {userId,userName,question,history:[{role,content}],healthContext:{}}"""
    question = str((payload or {}).get("question") or "").strip()
    if not question:
        return {"source": "kb", "reply": "请描述你遇到的健康问题，我来帮你分析建议。", "model": ""}
    if len(question) > 1000:
        question = question[:1000]

    # 1) 急症预检：最高优先级
    urgent = _emergency_reply(question)
    if urgent:
        return {"source": "kb", "reply": urgent, "model": "急症预检"}

    # 2) 组装对话消息
    messages = [{"role": "system", "content": SYSTEM_PROMPT}]
    history = payload.get("history") or []
    # 最多带 8 轮历史，防止上下文过长
    for h in history[-8:]:
        role = str(h.get("role") or "")
        content = str(h.get("content") or "").strip()
        if role in ("user", "assistant") and content:
            messages.append({"role": role, "content": content[:500]})
    summary = _build_summary(payload.get("healthContext"))
    user_msg = question
    if summary:
        user_msg = "【我的健康摘要】%s\n\n我的问题：%s" % (summary, question)
    messages.append({"role": "user", "content": user_msg})

    # 3) 调用 LLM
    try:
        cfg = llm._load_config() if hasattr(llm, "_load_config") else {}
        result = llm.chat(messages, cfg)
        if result.get("ok") and result.get("reply"):
            model = (cfg or {}).get("model", "deepseek-chat") if isinstance(cfg, dict) else "deepseek-chat"
            return {"source": "llm", "reply": result["reply"], "model": model}
        error = result.get("error", "LLM 调用失败")
    except Exception as exc:  # pragma: no cover
        error = "LLM 异常: %s" % exc

    # 4) 降级到内置知识库（保留 error 供日志/前端可选展示）
    #    追问场景（如"那我还能喝蜂蜜水吗"）不含症状关键词，拼接最近一轮主诉辅助匹配
    kb_query = question
    if history:
        for h in reversed(history):
            content = str(h.get("content") or "").strip()
            if h.get("role") == "user" and content and content != question:
                kb_query = content + "。" + question
                break
    reply, _ = kb.answer(kb_query)
    return {"source": "kb", "reply": reply, "model": "", "fallbackReason": error}


if __name__ == "__main__":
    demo = {
        "userId": 1,
        "userName": "张三",
        "question": "我最近老是失眠睡不着，白天没精神，怎么办？",
        "history": [],
        "healthContext": {
            "profile": {"bmi": 22.5, "bloodType": "O", "allergy": "无"},
            "stats": {"days": 21, "avgSleep": 5.2, "avgSteps": 4200, "avgRestHr": 78, "maxTemp": 36.8},
            "latestAnalysis": {"status": "WARNING", "score": 76, "warnItems": "睡眠时长不足", "suggestion": "建议固定作息"},
        },
    }
    r = chat(demo)
    print("source =", r["source"])
    print("reply =", r["reply"][:200])
