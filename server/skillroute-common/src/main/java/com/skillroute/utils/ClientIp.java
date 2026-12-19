package com.skillroute.utils;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 客户端 IP 解析（频控/审计用，04 §2.6 IP+账号双维度）。
 * 经 Nginx 反代时取 X-Forwarded-For 首个地址，直连取 remoteAddr。
 */
public final class ClientIp {

    private ClientIp() {
    }

    /**
     * 解析客户端 IP（频控/审计用）：X-Forwarded-For 首址优先，否则取 remoteAddr
     * @param request 原生 HTTP 请求
     * @return 客户端 IP（优先 X-Forwarded-For 首址，否则 remoteAddr）
     */
    public static String resolve(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String first = comma > 0 ? forwarded.substring(0, comma) : forwarded;
            return first.trim();
        }
        return request.getRemoteAddr();
    }
}
