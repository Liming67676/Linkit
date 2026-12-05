package org.hang.shortlink.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;

/**
 * 用网关看到的直连客户端地址覆盖 X-Real-IP，避免下游信任客户端伪造的代理头。
 */
@Component
public class ClientIpGatewayFilter implements GlobalFilter, Ordered {

    private static final String CLIENT_IP_HEADER = "X-Real-IP";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String clientIp = resolveClientIp(exchange.getRequest().getRemoteAddress());
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(CLIENT_IP_HEADER);
                    headers.set(CLIENT_IP_HEADER, clientIp);
                })
                .build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    private String resolveClientIp(InetSocketAddress remoteAddress) {
        if (remoteAddress == null || remoteAddress.getAddress() == null) {
            return "unknown";
        }
        return remoteAddress.getAddress().getHostAddress();
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
