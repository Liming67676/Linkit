package org.hang.shortlink.project.utils;

import org.hang.shortlink.common.exception.ServiceException;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;

/**
 * 出站 URL 安全校验，阻止标题/favicon 抓取访问本机、内网和云元数据地址。
 */
public final class SsrfGuard {

    private static final String[] BLOCKED_HOST_SUFFIXES = {
            ".localhost", ".local", ".internal", ".home.arpa"
    };

    private static final String[] BLOCKED_HOSTS = {
            "localhost", "localhost.localdomain",
            "metadata.google.internal", "metadata.tencentyun.com"
    };

    private SsrfGuard() {
    }

    public static URI validateHttpUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new ServiceException("链接不能为空");
        }
        URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException e) {
            throw new ServiceException("链接格式不合法，请输入正确的 http:// 或 https:// 链接");
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new ServiceException("仅支持 HTTP/HTTPS 协议的链接");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new ServiceException("链接格式不合法，请输入正确的 http:// 或 https:// 链接");
        }
        if (uri.getPort() > 65535) {
            throw new ServiceException("链接端口不合法");
        }
        validateHost(host);
        return uri;
    }

    public static URI resolveRedirect(URI current, String location) {
        if (location == null || location.isBlank()) {
            throw new ServiceException("重定向地址不合法");
        }
        try {
            return validateHttpUrl(current.resolve(location.trim()).toString());
        } catch (IllegalArgumentException e) {
            throw new ServiceException("重定向地址不合法");
        }
    }

    public static boolean isRedirectStatus(int status) {
        return status == 301 || status == 302 || status == 303 || status == 307 || status == 308;
    }

    private static void validateHost(String rawHost) {
        String host = rawHost.toLowerCase(Locale.ROOT);
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }
        while (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        if (host.isBlank()) {
            throw new ServiceException("链接域名不合法");
        }
        for (String blockedHost : BLOCKED_HOSTS) {
            if (host.equals(blockedHost)) {
                throw new ServiceException("不支持访问内网地址");
            }
        }
        for (String suffix : BLOCKED_HOST_SUFFIXES) {
            if (host.endsWith(suffix)) {
                throw new ServiceException("不支持访问内网地址");
            }
        }

        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw new ServiceException("域名解析失败，请检查链接是否正确");
        }
        for (InetAddress address : addresses) {
            if (isBlockedAddress(address)) {
                throw new ServiceException("不支持访问内网地址");
            }
        }
    }

    public static boolean isBlockedAddress(InetAddress address) {
        if (address == null
                || address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            return isBlockedIpv4(bytes, 0);
        }
        if (bytes.length != 16) {
            return true;
        }

        int first = bytes[0] & 0xFF;
        if ((first & 0xFE) == 0xFC) {
            return true;
        }
        if (isIpv4Mapped(bytes) || isNat64(bytes)) {
            return isBlockedIpv4(bytes, bytes.length - 4);
        }
        if (isSixToFour(bytes)) {
            return isBlockedIpv4(bytes, 2);
        }
        if (isTeredo(bytes)) {
            return true;
        }
        if (first == 0x20 && (bytes[1] & 0xFF) == 0x01 && (bytes[2] & 0xFF) == 0x0D && (bytes[3] & 0xFF) == 0xB8) {
            return true;
        }
        return false;
    }

    private static boolean isBlockedIpv4(byte[] bytes, int offset) {
        int b0 = bytes[offset] & 0xFF;
        int b1 = bytes[offset + 1] & 0xFF;
        int b2 = bytes[offset + 2] & 0xFF;
        int b3 = bytes[offset + 3] & 0xFF;

        if (b0 == 0 || b0 == 10 || b0 == 127 || b0 >= 224) {
            return true;
        }
        if (b0 == 100 && (b1 >= 64 && b1 <= 127 || b1 == 100 && b2 == 100 && b3 == 200)) {
            return true;
        }
        if (b0 == 169 && b1 == 254) {
            return true;
        }
        if (b0 == 172 && b1 >= 16 && b1 <= 31) {
            return true;
        }
        if (b0 == 192 && b1 == 168) {
            return true;
        }
        if (b0 == 198 && (b1 == 18 || b1 == 19)) {
            return true;
        }
        if (b0 == 192 && b1 == 0 && (b2 == 0 || b2 == 2)) {
            return true;
        }
        if (b0 == 198 && b1 == 51 && b2 == 100) {
            return true;
        }
        if (b0 == 203 && b1 == 0 && b2 == 113) {
            return true;
        }
        if (b0 == 168 && b1 == 63 && b2 == 129 && b3 == 16) {
            return true;
        }
        return false;
    }

    private static boolean isIpv4Mapped(byte[] bytes) {
        for (int i = 0; i < 10; i++) {
            if (bytes[i] != 0) {
                return false;
            }
        }
        return (bytes[10] & 0xFF) == 0xFF && (bytes[11] & 0xFF) == 0xFF;
    }

    private static boolean isNat64(byte[] bytes) {
        return (bytes[0] & 0xFF) == 0x00
                && (bytes[1] & 0xFF) == 0x64
                && (bytes[2] & 0xFF) == 0xFF
                && (bytes[3] & 0xFF) == 0x9B;
    }

    private static boolean isSixToFour(byte[] bytes) {
        return (bytes[0] & 0xFF) == 0x20 && (bytes[1] & 0xFF) == 0x02;
    }

    private static boolean isTeredo(byte[] bytes) {
        return (bytes[0] & 0xFF) == 0x20
                && (bytes[1] & 0xFF) == 0x01
                && (bytes[2] & 0xFF) == 0x00
                && (bytes[3] & 0xFF) == 0x00;
    }
}
