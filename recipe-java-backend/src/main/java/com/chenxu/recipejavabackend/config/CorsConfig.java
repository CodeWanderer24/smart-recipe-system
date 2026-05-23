package com.chenxu.recipejavabackend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * 全局跨域配置（CORS）
 * <p>
 * 【为什么用 CorsFilter 而不是 WebMvcConfigurer？】
 * Sa-Token 的拦截器在某些情况下会在 Spring MVC 的 CORS 处理之前执行，
 * 导致 OPTIONS 预检请求被 401 拦截。使用 CorsFilter（Servlet 层面）可以保证
 * 跨域处理在所有 Spring MVC 拦截器之前执行，彻底解决 CORS 问题。
 *
 * @author chenxu
 */
@Configuration
public class CorsConfig {

    /**
     * 注册 CorsFilter Bean，配置全局跨域策略
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // 允许所有来源（生产环境建议替换为前端实际域名，如 http://localhost:5173）
        config.addAllowedOriginPattern("*");

        // 允许携带认证信息（Cookie、Authorization Header）
        config.setAllowCredentials(true);

        // 允许所有请求头
        config.addAllowedHeader("*");

        // 允许所有 HTTP 方法（GET, POST, PUT, DELETE, OPTIONS...）
        config.addAllowedMethod("*");

        // 浏览器预检（OPTIONS）请求结果的缓存时长（秒），减少重复预检请求
        config.setMaxAge(3600L);

        // 对所有路径生效
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}
