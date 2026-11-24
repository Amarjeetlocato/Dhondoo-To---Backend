package com.whoami.launch.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRouteConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Raw WebSocket route
                .route("Servicechat-ws-raw", r -> r
                        .path("/ws", "/ws/**")
                        .uri("lb:ws://SERVICECHAT"))
                // SockJS WebSocket & HTTP fallback route
                .route("Servicechat-sockjs", r -> r
                        .path("/ws-sockjs", "/ws-sockjs/**")
                        .uri("lb:ws://SERVICECHAT"))
                .build();
    }
}
