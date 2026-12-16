# -*- coding: utf-8 -*-
"""
健康判定规则引擎
阈值与规则来源：《校园健康管理系统需求规格说明书》3.4 AI 分析规则与阈值表
状态分级：NORMAL 正常 / WARNING 预警 / ABNORMAL 异常（连续天数规则自动升级）
"""
from datetime import datetime, timedelta

WINDOW_DAYS = 30      # 回看窗口（天），仅取最近 30 天参与分析
MIN_DAYS = 7          # 参与分析所需的最少有效数据天数
VERSION = "v1.0-rules-iforest"

# 建议知识库：按指标给出个性化建议（对应 UC-08 AI 健康建议生成）
ADVICE = {
    "temperature": "建议多喝温水、注意休息并减少聚集；体温≥37.3℃请佩戴口罩并及时到校医院复查，连续发热务必就医",
    "heartRate": "建议规律作息、避免熬夜与剧烈情绪波动；静息心率持续异常请到校医院心内科进一步检查",
    "sleep": "建议固定就寝时间（不晚于23:30），睡前一小时远离手机，保证每日6~9小时睡眠",
    "steps": "建议每天安排30分钟以上快走或慢跑（目标6000步以上），课间多起身活动",
    "bmi": "建议均衡饮食、控制高糖高脂摄入，配合每周3次以上有氧运动；如需体重管理请咨询校医院营养指导",
    "bp": "建议低盐低脂饮食、规律自测血压；若持续偏高请及时到校医院复诊",
    "pattern": "建议连续记录该指标3~5天观察变化，如仍持续异常请及时到校医院就诊",
}
DEFAULT_SUGGESTION = "整体状态良好，请继续保持规律作息、均衡饮食与适量运动的健康生活习惯。"


def _num(v):
    """数值兜底：空值/非数字返回 None"""
    if v is None or v == "":
        return None
    try:
        return float(v)
    except (TypeError, ValueError):
        return None


def _parse_date(s):
    if isinstance(s, datetime):
        return s.date()
    if hasattr(s, "date"):
        return s.date()
    s = str(s)[:10]
    return datetime.strptime(s, "%Y-%m-%d").date()


def _fmt(v, nd=1):
    return None if v is None else format(v, "." + str(nd) + "f")


def _normalize(records):
    """记录规范化并按日期升序，只保留最近 WINDOW_DAYS 天"""
    rows = []
    for r in records or []:
        try:
            d = _parse_date(r.get("recordDate"))
        except (ValueError, TypeError):
            continue
        rows.append((d, {
            "temperature": _num(r.get("temperature")),
            "heartRate": _num(r.get("heartRate")),
            "sleepHours": _num(r.get("sleepHours")),
            "steps": _num(r.get("steps")),
            "sbp": _num(r.get("sbp")),
            "dbp": _num(r.get("dbp")),
        }))
    rows.sort(key=lambda x: x[0])
    if not rows:
        return []
    last = rows[-1][0]
    start = last - timedelta(days=WINDOW_DAYS - 1)
    return [(d, v) for d, v in rows if d >= start]


def _streaks(rows, pred):
    """统计整段日历区间上满足条件 pred 的连续天数。
    返回 (历史最长连续天数, 截至最新一天的连续天数)。缺数据的天视为不满足。"""
    index = {d: v for d, v in rows}
    d0, d1 = rows[0][0], rows[-1][0]
    cur = best = end = 0
    day = d0
    while day <= d1:
        v = index.get(day)
        if v is not None and pred(v):
            cur += 1
            if cur > best:
                best = cur
        else:
            cur = 0
        day += timedelta(days=1)
    return best, cur


def _count(rows, pred):
    return sum(1 for _, v in rows if v is not None and pred(v))


def _max_min(rows, key):
    vals = [v[key] for _, v in rows if v.get(key) is not None]
    return (max(vals), min(vals)) if vals else (None, None)


def _avg(rows, key):
    vals = [v[key] for _, v in rows if v.get(key) is not None]
    return sum(vals) / len(vals) if vals else None


def evaluate(records, profile):
    """核心判定入口
    入参：records 记录列表(字典)，profile 档案(字典)
    返回：{insufficient, days, status, score, issues, warnText, records}
    """
    rows = _normalize(records)
    days = len(rows)
    if days < MIN_DAYS:
        return {"insufficient": True, "days": days, "status": None, "score": None,
                "issues": [], "warnItems": "", "suggestion": "", "records": rows}

    issues = []          # 每个指标汇总一条 {metric, level, desc}
    warn_levels = []     # 用于建议汇总

    # ---------- 体温：>=38 单次异常；>=37.3 单次预警；连续3天>=37.3 升级异常 ----------
    mx, mn = _max_min(rows, "temperature")
    if mx is not None:
        _, end = _streaks(rows, lambda v: v["temperature"] is not None and v["temperature"] >= 37.3)
        if mx >= 38.0:
            issues.append({"metric": "体温", "level": "ABNORMAL",
                           "desc": "体温最高%s℃（单次≥38.0℃判为异常）" % _fmt(mx)})
            warn_levels.append("temperature")
        elif end >= 3:
            issues.append({"metric": "体温", "level": "ABNORMAL",
                           "desc": "发热预警：已连续%d天体温≥37.3℃" % end})
            warn_levels.append("temperature")
        elif mx >= 37.3:
            issues.append({"metric": "体温", "level": "WARNING",
                           "desc": "体温%s℃偏高（单次预警阈值37.3~37.9℃）" % _fmt(mx)})
            warn_levels.append("temperature")

    # ---------- 心率：<50 或 >120 异常；50~59/101~120 预警 ----------
    mx, mn = _max_min(rows, "heartRate")
    if mx is not None:
        if mx > 120 or mn < 50:
            issues.append({"metric": "心率", "level": "ABNORMAL",
                           "desc": "心率异常：近%d天最高%d、最低%d次/分" % (days, mx, mn)})
            warn_levels.append("heartRate")
        elif mx > 100 or mn < 60:
            issues.append({"metric": "心率", "level": "WARNING",
                           "desc": "心率偏离正常：近%d天最高%d、最低%d次/分" % (days, mx, mn)})
            warn_levels.append("heartRate")

    # ---------- 睡眠：连续5天<5小时 异常；单次<5小时或连续3天5~6小时 预警 ----------
    low5 = _count(rows, lambda v: v["sleepHours"] is not None and v["sleepHours"] < 5)
    _, end5 = _streaks(rows, lambda v: v["sleepHours"] is not None and v["sleepHours"] < 5)
    _, end56 = _streaks(rows, lambda v: v["sleepHours"] is not None and 5 <= v["sleepHours"] < 6)
    avgs = _avg(rows, "sleepHours")
    if end5 >= 5:
        issues.append({"metric": "睡眠", "level": "ABNORMAL",
                       "desc": "睡眠不足预警：已连续%d天睡眠<5小时" % end5})
        warn_levels.append("sleep")
    elif low5 >= 1:
        issues.append({"metric": "睡眠", "level": "WARNING",
                       "desc": "睡眠时长不足：近%d天有%d天<5小时（平均%s小时/天）" % (days, low5, _fmt(avgs))})
        warn_levels.append("sleep")
    elif end56 >= 3:
        issues.append({"metric": "睡眠", "level": "WARNING",
                       "desc": "睡眠偏少预警：已连续%d天睡眠仅5~6小时" % end56})
        warn_levels.append("sleep")

    # ---------- 步数：连续7天<500 异常；连续3天<1000 预警；单日<500 预警 ----------
    _, end500 = _streaks(rows, lambda v: v["steps"] is not None and v["steps"] < 500)
    _, end1000 = _streaks(rows, lambda v: v["steps"] is not None and v["steps"] < 1000)
    mx, mn = _max_min(rows, "steps")
    avgsteps = _avg(rows, "steps")
    if end500 >= 7:
        issues.append({"metric": "运动", "level": "ABNORMAL",
                       "desc": "久坐预警：已连续%d天步数<500" % end500})
        warn_levels.append("steps")
    elif end1000 >= 3:
        issues.append({"metric": "运动", "level": "WARNING",
                       "desc": "运动不足：已连续%d天步数<1000" % end1000})
        warn_levels.append("steps")
    elif mn is not None and mn < 500:
        issues.append({"metric": "运动", "level": "WARNING",
                       "desc": "当日步数过低：近%d天最低%d步（日均%s步）" % (days, mn, _fmt(avgsteps, 0))})
        warn_levels.append("steps")

    # ---------- 血压：>=160/100 异常；>=140/90 预警 ----------
    has_bp = any(v.get("sbp") is not None or v.get("dbp") is not None for _, v in rows)
    if has_bp:
        s_max, _ = _max_min(rows, "sbp")
        d_max, _ = _max_min(rows, "dbp")
        s_max = s_max or 0
        d_max = d_max or 0
        if s_max >= 160 or d_max >= 100:
            issues.append({"metric": "血压", "level": "ABNORMAL",
                           "desc": "血压偏高：近%d天最高%d/%d mmHg" % (days, s_max, d_max)})
            warn_levels.append("bp")
        elif s_max >= 140 or d_max >= 90:
            issues.append({"metric": "血压", "level": "WARNING",
                           "desc": "血压偏高预警：近%d天最高%d/%d mmHg" % (days, s_max, d_max)})
            warn_levels.append("bp")

    # ---------- BMI：档案静态指标 ----------
    bmi = _num(profile.get("bmi"))
    if bmi is None:
        h = _num(profile.get("height"))
        w = _num(profile.get("weight"))
        if h and w:
            bmi = round(w / (h / 100.0) ** 2, 1)
    if bmi is not None:
        if bmi >= 28.0:
            issues.append({"metric": "体重", "level": "ABNORMAL",
                           "desc": "BMI=%s（≥28.0 判为肥胖异常）" % _fmt(bmi)})
            warn_levels.append("bmi")
        elif bmi < 18.5:
            issues.append({"metric": "体重", "level": "ABNORMAL",
                           "desc": "BMI=%s（<18.5 判为偏瘦异常）" % _fmt(bmi)})
            warn_levels.append("bmi")
        elif bmi >= 24.0:
            issues.append({"metric": "体重", "level": "WARNING",
                           "desc": "BMI=%s（24.0~27.9 超重预警）" % _fmt(bmi)})
            warn_levels.append("bmi")

    # ---------- 汇总状态与评分 ----------
    status = "NORMAL"
    score = 100.0
    for it in issues:
        if it["level"] == "ABNORMAL":
            status = "ABNORMAL"
            score -= 13
        elif it["level"] == "WARNING" and status != "ABNORMAL":
            status = "WARNING"
            score -= 8
    if status == "ABNORMAL":
        score -= 5
    score = max(30.0, min(100.0, round(score, 1)))

    # ---------- 建议文本 ----------
    if not warn_levels:
        suggestion = DEFAULT_SUGGESTION
    else:
        segs = []
        for key in ["temperature", "heartRate", "sleep", "steps", "bmi", "bp"]:
            if key in warn_levels and key in ADVICE:
                segs.append(ADVICE[key])
        if any(it["metric"] == "运动" for it in issues) and "steps" in warn_levels:
            segs.append(ADVICE["pattern"])
        suggestion = "；".join(segs) + "。"

    warn_items = "；".join(it["desc"] for it in issues if it["level"] != "NORMAL")

    # 保留窗口内原始数值行，供机器学习模块复用（升序，已过滤窗口外数据）
    keep = [{"recordDate": d.strftime("%Y-%m-%d"), **v} for d, v in rows]
    return {"insufficient": False, "days": days, "status": status, "score": score,
            "issues": issues, "warnItems": warn_items, "suggestion": suggestion,
            "records": keep}
