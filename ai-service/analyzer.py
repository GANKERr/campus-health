# -*- coding: utf-8 -*-
"""
分析编排层：融合规则引擎 + 孤立森林模型，输出给 Java 后端的结果 JSON。
对外数据契约（与 campus-health backend AiClient 对齐）：
  analyze 响应 data: {insufficient, days, analysisDate, status, score,
                      warnItems, suggestion, modelVersion, anomalyScore, issues}
"""
from datetime import date

import rules
import ml_model

_model = None


def get_model():
    global _model
    if _model is None:
        _model = ml_model.load()
    return _model


def _assemble_suggestion(warn_levels_text, warn_items):
    """已由 rules.evaluate 生成 suggestion，此处无需重复处理"""
    return warn_levels_text


def analyze_user(user):
    """单用户健康数据分析（UC-06）。user: {userId,userName,profile,records}"""
    uid = user.get("userId")
    profile = user.get("profile") or {}
    records = user.get("records") or []

    res = rules.evaluate(records, profile)
    data = {
        "userId": uid,
        "userName": user.get("userName"),
        "insufficient": res["insufficient"],
        "days": res["days"],
        "analysisDate": date.today().strftime("%Y-%m-%d"),
        "status": res["status"],
        "score": res["score"],
        "warnItems": res["warnItems"],
        "suggestion": res["suggestion"],
        "issues": res["issues"],
        "modelVersion": rules.VERSION,
        "anomalyScore": None,
    }
    if res["insufficient"]:
        return data

    # 机器学习辅助：规则判“正常”但孤立森林认为偏离 → 追加综合预警
    model = get_model()
    vec = ml_model.feature_vector(res["records"])
    ascore = ml_model.anomaly_score(model, vec)
    data["anomalyScore"] = round(ascore, 4)
    if res["status"] == "NORMAL" and ascore < 0:
        data["status"] = "WARNING"
        data["score"] = max(30.0, round((res["score"] or 100.0) - 3, 1))
        issues = list(res["issues"])
        issues.append({
            "metric": "综合",
            "level": "WARNING",
            "desc": "多维健康指标组合偏离日常规律（孤立森林模型辅助提示）",
        })
        data["issues"] = issues
        data["warnItems"] = "；".join(i["desc"] for i in issues if i["level"] != "NORMAL")
        adv = rules.ADVICE["pattern"]
        data["suggestion"] = adv + "；" + rules.DEFAULT_SUGGESTION
    return data


def batch_analyze(payload):
    """全校批量分析（UC-06 定时任务）：payload: {users:[...]}"""
    users = payload.get("users") or []
    results = []
    for u in users:
        try:
            results.append(analyze_user(u))
        except Exception as exc:  # 单用户失败不影响整体
            results.append({"userId": u.get("userId"), "userName": u.get("userName"),
                            "insufficient": True, "error": str(exc)})
    return {"total": len(results), "results": results}


def build_report(user):
    """AI 个人健康报告生成（UC-13）"""
    data = analyze_user(user)
    records = rules._normalize(user.get("records") or [])
    if not records or data["insufficient"]:
        data["reportText"] = "数据不足，请连续录入7天以上健康数据后再生成健康报告。"
        data["summary"] = {}
        return data
    days = len(records)
    temps = [v["temperature"] for _, v in records if v.get("temperature") is not None]
    hrs = [v["heartRate"] for _, v in records if v.get("heartRate") is not None]
    sleeps = [v["sleepHours"] for _, v in records if v.get("sleepHours") is not None]
    steps = [v["steps"] for _, v in records if v.get("steps") is not None]

    def _avg(x):
        return round(sum(x) / len(x), 1) if x else None

    status_cn = {"NORMAL": "良好", "WARNING": "需关注", "ABNORMAL": "异常"}.get(data["status"], "—")
    summary = {
        "days": days,
        "avgTemperature": _avg(temps),
        "avgHeartRate": _avg(hrs),
        "avgSleep": _avg(sleeps),
        "avgSteps": int(round(_avg(steps))) if steps else None,
    }
    report_text = ("近%d天共记录%d次健康数据。综合健康评分%.1f分，整体状态：%s。"
                   % (days, days, data["score"] or 0, status_cn))
    parts = []
    if summary["avgTemperature"]:
        parts.append("平均体温%s℃" % summary["avgTemperature"])
    if summary["avgHeartRate"]:
        parts.append("平均心率%d次/分" % summary["avgHeartRate"])
    if summary["avgSleep"]:
        parts.append("平均睡眠%s小时" % summary["avgSleep"])
    if summary["avgSteps"]:
        parts.append("日均步数%d步" % summary["avgSteps"])
    if parts:
        report_text += "其中" + "、".join(parts) + "。"
    if data["warnItems"]:
        report_text += "需关注项：" + data["warnItems"] + "。"
    report_text += "建议：" + data["suggestion"]
    data["summary"] = summary
    data["reportText"] = report_text
    return data


def campus_trend(params):
    """校园健康趋势分析（UC-14 / AI 接口规范 GET /api/ai/trend）。
    入参：近 N 天各级状态计数 normal/warning/abnormal（由 Java 端从 T_AI_ANALYSIS 统计后传入）。
    """
    try:
        days = int(params.get("days", 7) or 7)
        normal = int(params.get("normal", 0) or 0)
        warning = int(params.get("warning", 0) or 0)
        abnormal = int(params.get("abnormal", 0) or 0)
    except (TypeError, ValueError):
        days, normal, warning, abnormal = 7, 0, 0, 0
    total = normal + warning + abnormal
    abn_rate = round(abnormal * 100.0 / total, 1) if total else 0.0
    warn_rate = round((warning + abnormal) * 100.0 / total, 1) if total else 0.0
    if total == 0:
        conclusion = "当前数据量不足以生成校园健康趋势分析（近%d天无分析结果）。" % days
    elif abnormal == 0 and warning == 0:
        conclusion = "近%d天全校健康状态良好，未出现预警/异常用户。" % days
    else:
        conclusion = ("近%d天全校共分析%d人次：正常%d、预警%d、异常%d，异常率%s%%。"
                      "建议重点关注异常用户并跟进复查。" % (days, total, normal, warning, abnormal, abn_rate))
    return {
        "days": days,
        "total": total,
        "normal": normal,
        "warning": warning,
        "abnormal": abnormal,
        "abnormalRate": abn_rate,
        "warningRate": warn_rate,
        "conclusion": conclusion,
    }
