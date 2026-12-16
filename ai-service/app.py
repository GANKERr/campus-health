# -*- coding: utf-8 -*-
"""
校园健康管理系统 · AI 健康监测微服务（Flask）
对外接口（对齐《需求规格说明书》5.3 AI 微服务接口规范）：
    POST /api/ai/analyze        单用户健康数据分析  (UC-06)
    POST /api/ai/batch-analyze  批量用户健康数据分析(UC-06 定时批量)
    POST /api/ai/report         生成个人健康报告     (UC-13)
    GET  /api/ai/trend          校园健康趋势分析     (UC-14)
    GET  /api/ai/health         健康检查
    GET  /api/ai/model          模型运行状态/版本（供管理端 AI 模型管理）
    POST /api/ai/chat           AI 健康咨询（DeepSeek 大模型 + 知识库兜底）
启动：python app.py   → http://localhost:5000
"""
from flask import Flask, request, jsonify

import analyzer
import chat
import rules
import ml_model

app = Flask(__name__)
app.json.ensure_ascii = False  # 返回中文而非 \uXXXX

MODEL_VERSION = rules.VERSION


def _ok(data):
    return jsonify({"code": 200, "message": "success", "data": data})


def _err(msg, code=500):
    return jsonify({"code": code, "message": msg, "data": None}), code


@app.route("/api/ai/health", methods=["GET"])
def health():
    return _ok({"status": "UP", "service": "ai-health-service", "version": MODEL_VERSION})


@app.route("/api/ai/model", methods=["GET"])
def model_info():
    try:
        mdl = analyzer.get_model()
        params = mdl.get_params() if hasattr(mdl, "get_params") else {}
        n_est = params.get("n_estimators", "—")
    except Exception:
        n_est = "—"
    return _ok({
        "service": "ai-health-service",
        "modelVersion": MODEL_VERSION,
        "algorithms": ["IsolationForest(孤立森林)", "规则引擎(阈值+连续天数)"],
        "nEstimators": n_est,
        "trained": True,
        "suggestions": "基于知识库的个性化健康建议已启用",
    })


@app.route("/api/ai/analyze", methods=["POST"])
def analyze():
    body = request.get_json(silent=True) or {}
    try:
        return _ok(analyzer.analyze_user(body))
    except Exception as exc:
        return _err("单用户分析失败: %s" % exc)


@app.route("/api/ai/batch-analyze", methods=["POST"])
def batch_analyze():
    body = request.get_json(silent=True) or {}
    try:
        return _ok(analyzer.batch_analyze(body))
    except Exception as exc:
        return _err("批量分析失败: %s" % exc)


@app.route("/api/ai/report", methods=["POST"])
def report():
    body = request.get_json(silent=True) or {}
    try:
        return _ok(analyzer.build_report(body))
    except Exception as exc:
        return _err("报告生成失败: %s" % exc)


@app.route("/api/ai/trend", methods=["GET"])
def trend():
    try:
        return _ok(analyzer.campus_trend(request.args))
    except Exception as exc:
        return _err("趋势分析失败: %s" % exc)


@app.route("/api/ai/chat", methods=["POST"])
def chat_route():
    """AI 健康咨询（症状问答，DeepSeek + 知识库兜底）
    请求体：{userId, userName, question, history:[{role,content}], healthContext:{...}}
    返回：{source: llm|kb, reply, model}
    """
    body = request.get_json(silent=True) or {}
    try:
        return _ok(chat.chat(body))
    except Exception as exc:
        return _err("健康咨询失败: %s" % exc)


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000, debug=False)
