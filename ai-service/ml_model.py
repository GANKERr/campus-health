# -*- coding: utf-8 -*-
"""
孤立森林异常检测模型（无监督学习）
作用：在多维健康指标上识别“偏离日常/群体规律”的组合型异常，作为规则引擎的辅助信号。
训练：模拟正常人群 + 少量异常样本（规格书 6.1：初期数据量不足时使用模拟数据训练）。
"""
import os
import numpy as np
import joblib
from sklearn.ensemble import IsolationForest

MODEL_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "model.pkl")

FEATURE_NAMES = ["体温均值", "体温波动", "心率均值", "睡眠均值", "步数均值"]


def feature_vector(rows):
    """rows: rules.evaluate 返回的升序数值记录列表（已限最近窗口）
    取最近 7 天聚合特征，缺失项按 0 处理（记录均通过数据量校验）"""
    recs = rows[-7:]
    temps = [r["temperature"] for r in recs if r.get("temperature") is not None]
    hrs = [r["heartRate"] for r in recs if r.get("heartRate") is not None]
    sleeps = [r["sleepHours"] for r in recs if r.get("sleepHours") is not None]
    steps = [r["steps"] for r in recs if r.get("steps") is not None]

    def avg(x):
        return float(np.mean(x)) if x else 0.0

    def std(x):
        return float(np.std(x)) if len(x) > 1 else 0.0

    return [avg(temps), std(temps), avg(hrs), avg(sleeps), avg(steps)]


def train():
    """离线训练：正常人群 2000 例 + 异常 160 例，产物保存 model.pkl"""
    rng = np.random.default_rng(42)
    rows = []
    # 正常人群（约占 92%）
    for _ in range(2000):
        rows.append([
            36.4 + rng.normal(0, 0.15),       # 体温均值
            abs(rng.normal(0, 0.08)) + 0.03,  # 体温波动
            76 + rng.normal(0, 6),            # 心率均值
            7.2 + rng.normal(0, 0.7),         # 睡眠均值
            9000 + rng.normal(0, 2000),       # 步数均值
        ])
    # 异常样本（少数）
    for _ in range(160):
        kind = int(rng.integers(0, 4))
        if kind == 0:      # 发热：体温均值高
            rows.append([38.2 + rng.normal(0, 0.3), 0.25, 95 + rng.normal(0, 8), 6.2 + rng.normal(0, 0.5), 5000 + rng.normal(0, 1000)])
        elif kind == 1:    # 熬夜：睡眠均值低
            rows.append([36.6, 0.08, 90 + rng.normal(0, 5), 3.8 + rng.normal(0, 0.8), 6000 + rng.normal(0, 1500)])
        elif kind == 2:    # 久坐：步数均值低
            rows.append([36.5, 0.06, 72 + rng.normal(0, 5), 7.0 + rng.normal(0, 0.5), 300 + rng.normal(0, 200)])
        else:              # 心率偏高
            rows.append([36.6, 0.1, 118 + rng.normal(0, 8), 6.5 + rng.normal(0, 0.6), 8500 + rng.normal(0, 1200)])

    model = IsolationForest(n_estimators=150, contamination=0.08, random_state=42, n_jobs=-1)
    model.fit(np.array(rows))
    joblib.dump(model, MODEL_FILE)
    return model


def load():
    if os.path.exists(MODEL_FILE):
        return joblib.load(MODEL_FILE)
    return train()


def anomaly_score(model, vec):
    """返回异常分。越接近 -0.5 越异常，>=0 视为正常。"""
    return float(model.decision_function(np.array([vec]))[0])
