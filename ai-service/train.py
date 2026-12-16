# -*- coding: utf-8 -*-
"""训练孤立森林模型并保存 model.pkl（首次启动/模型更新时执行）"""
import ml_model

if __name__ == "__main__":
    model = ml_model.train()
    print("模型训练完成，已保存至:", ml_model.MODEL_FILE)
    print("算法: IsolationForest | 参数: n_estimators=%d, contamination=0.08" % model.get_params()["n_estimators"])
