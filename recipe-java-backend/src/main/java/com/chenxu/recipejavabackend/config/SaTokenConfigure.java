package com.chenxu.recipejavabackend.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 路由拦截器配置
 * <p>
 * 注册 Sa-Token 的 {@link SaInterceptor}，对需要登录的接口进行统一鉴权拦截。
 * 拦截逻辑：访问任意路径时执行 {@code StpUtil.checkLogin()}，
 * 若当前请求携带有效 Token 则放行，否则抛出 {@code NotLoginException}。
 * <p>
 * 该异常由 {@link GlobalExceptionHandler} 统一捕获并返回 HTTP 401。
 *
 * @author chenxu
 * @see GlobalExceptionHandler
 */
@Configuration
public class SaTokenConfigure implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(
                // 注册 Sa-Token 拦截器，并在 lambda 中指定需要鉴权的逻辑
                new SaInterceptor(handle -> StpUtil.checkLogin()))
                // 拦截所有路由
                .addPathPatterns("/**")
                // 白名单：以下路径无需登录即可访问
                .excludePathPatterns(
                        "/admin/login", // Web 端管理员登录
                        "/admin/register", // Web 端管理员注册
                        "/admin/logout", // 登出（可选开放）
                        "/app/auth/code", // C 端：发送手机验证码（无需登录）
                        "/app/auth/login", // C 端：验证码登录/注册（无需登录）
                        "/doc.html", // Knife4j Swagger UI
                        "/doc.html/**",
                        "/v3/api-docs", // OpenAPI 3.0 JSON Schema
                        "/v3/api-docs/**",
                        "/swagger-resources",
                        "/swagger-resources/**",
                        "/webjars/**", // Swagger 静态资源
                        "/favicon.ico" // 浏览器图标
                );
    }
}
