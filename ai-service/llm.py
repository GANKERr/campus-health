# -*- coding: utf-8 -*-
"""
大语言模型客户端（OpenAI 兼容接口）
默认服务商：DeepSeek（deepseek-chat）。base_url/model 均可配置，
只要服务商提供 OpenAI 兼容的 /chat/completions 即可无缝切换（智谱 GLM/通义/Kimi 等）。

Key 配置优先级：
    1) 环境变量 LLM_API_KEY / LLM_BASE_URL / LLM_MODEL
    2) 同目录 llm_config.json：{"enabled":true,"base_url":"...","api_key":"sk-...","model":"deepseek-chat",...}
Key 只保存在 ai-service 服务端，绝不进入小程序代码与数据库。

返回结构：{"ok": true, "reply": "..."} 或 {"ok": false, "error": "..."}
"""
from __future__ import unicode_literals

import json
import os
import urllib.request
import urllib.error

_CONFIG_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "llm_config.json")


def _load_config():
    cfg = {"enabled": False, "base_url": "https://api.deepseek.com",
           "api_key": "", "model": "deepseek-chat",
           "timeout": 60, "temperature": 0.7, "max_tokens": 1000}
    if os.path.exists(_CONFIG_PATH):
        try:
            with open(_CONFIG_PATH, "r", encoding="utf-8") as f:
                data = json.load(f)
            if isinstance(data, dict):
                cfg.update({k: v for k, v in data.items() if v is not None and v != ""})
        except Exception:
            pass
    # 环境变量可覆盖（便于部署时注入）
    env_map = {"LLM_API_KEY": "api_key", "LLM_BASE_URL": "base_url", "LLM_MODEL": "model"}
    for env_name, key in env_map.items():
        if os.environ.get(env_name):
            cfg[key] = os.environ[env_name].strip()
    cfg["enabled"] = bool(cfg.get("api_key") and cfg.get("enabled", True))
    return cfg


def chat(messages, cfg=None):
    """调用大模型。messages: [{"role":"system|user|assistant","content":"..."}]。
    成功返回 {"ok":True,"reply":str}，失败返回 {"ok":False,"error":str}。"""
    cfg = cfg or _load_config()
    if not cfg.get("enabled") or not cfg.get("api_key"):
        return {"ok": False, "error": "LLM 未配置（缺少 API Key）"}

    base_url = (cfg.get("base_url") or "https://api.deepseek.com").rstrip("/")
    url = base_url + "/chat/completions"
    payload = {
        "model": cfg.get("model") or "deepseek-chat",
        "messages": messages,
        "temperature": cfg.get("temperature", 0.7),
        "max_tokens": cfg.get("max_tokens", 1000),
        "stream": False,
    }
    req = urllib.request.Request(url, data=json.dumps(payload).encode("utf-8"),
                                 method="POST")
    req.add_header("Content-Type", "application/json")
    req.add_header("Authorization", "Bearer " + cfg["api_key"])
    try:
        with urllib.request.urlopen(req, timeout=cfg.get("timeout", 60)) as resp:
            body = json.loads(resp.read().decode("utf-8"))
        choices = body.get("choices") or []
        if not choices:
            return {"ok": False, "error": "LLM 返回为空: %s" % body.get("error", body)}
        reply = (choices[0].get("message") or {}).get("content") or ""
        return {"ok": True, "reply": reply.strip()}
    except urllib.error.HTTPError as e:
        detail = ""
        try:
            detail = e.read().decode("utf-8")[:300]
        except Exception:
            pass
        return {"ok": False, "error": "LLM HTTP %s: %s" % (e.code, detail)}
    except Exception as e:
        return {"ok": False, "error": "LLM 调用失败: %s" % e}


if __name__ == "__main__":
    cfg = _load_config()
    print("llm enabled =", cfg.get("enabled"), "| base_url =", cfg.get("base_url"),
          "| model =", cfg.get("model"), "| key 已配置 =", bool(cfg.get("api_key")))
    if cfg.get("enabled"):
        r = chat([{"role": "user", "content": "你好，用一句话自我介绍"}])
        print("测试回复 ok =", r.get("ok"))
        print(r.get("reply") or r.get("error"))
