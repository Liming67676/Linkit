package org.hang.shortlink.project.utils;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.hang.shortlink.project.pojo.dto.GaoDeIpLocationDTO;
import org.hang.shortlink.common.utils.ClientIpUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * IP工具类： 获取客户端真实IP
 */
@Slf4j
@Component
@EnableConfigurationProperties(GaoDeProperties.class)
public class IpUtils {
    // 本地IP
    private  final String LOCAL_IP = "127.0.0.1";


    @Autowired
    private GaoDeProperties gaoDeProperties;
    @Autowired
    private RestTemplate restTemplate;

    /**
     * 获取客户端真实IP
     * 只信任网关注入的 X-Real-IP，避免客户端伪造 X-Forwarded-For。
     */
    public  String getClientIp(HttpServletRequest request) {
        return ClientIpUtils.getClientIp(request);
    }

    /**
     * 根据IP获取地理位置信息（目前仅支持国内ip）
     * @param ip 客户端IP
     * @return 省份、城市、城市编码
     */
    public GaoDeIpLocationDTO getLocationByIp(String ip) {
        // 1. 校验IP和Key
        if (ip == null || ip.isBlank() || gaoDeProperties.getAccessKey() == null) {
            return null;
        }
        // 本地IP直接返回空（无需调用高德）
        if ("127.0.0.1".equals(ip)) {
            return null;
        }

        try {
            // 2. 拼接请求URL
            String url = String.format(
                    gaoDeProperties.getApiUrl(),
                    ip,
                    gaoDeProperties.getAccessKey()
            );

            // 3. 调用高德API，解析JSON响应
            GaoDeIpLocationDTO response = restTemplate.getForObject(url, GaoDeIpLocationDTO.class);

            // 4. 校验响应是否成功
            if (response != null && "1".equals(response.getStatus()) && "10000".equals(response.getInfocode())) {
                return response;
            }
        } catch (Exception e) {
            // 调用失败（网络异常/API限流），打印日志，不影响主流程
            log.warn("获取IP地理位置失败, ip={}", ip, e);
        }
        return null;
    }
}
