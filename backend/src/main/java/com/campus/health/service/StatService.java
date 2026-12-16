package com.campus.health.service;

import java.util.Map;

/**
 * 健康大屏统计服务接口
 */
public interface StatService {

    /** 健康大屏聚合数据 */
    Map<String, Object> dashboard();
}
