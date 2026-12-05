package org.hang.shortlink.common.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

/**
 * 客户端 IP 解析。
 *
 * <p>网关会覆盖 {@code X-Real-IP} 为客户端的直连地址；业务服务只信任这个内部头，
 * 不再直接信任可被客户端伪造的 {@code X-Forwarded-For}。</p>
 */
public final class ClientIpUtils {

    private static final String UNKNOWN = "unknown";

    private static final String LOCAL_IPV6 = "0:0:0:0:0:0:0:1";

    private static final String LOCAL_IPV4 = "127.0.0.1";

    private ClientIpUtils() {
    }

    public static String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Real-IP");
        if (!StringUtils.hasText(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (!StringUtils.hasText(ip)) {
            return UNKNOWN;
        }
        if (ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return LOCAL_IPV6.equals(ip) ? LOCAL_IPV4 : ip;
    }
}
