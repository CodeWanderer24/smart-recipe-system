package com.chenxu.recipejavabackend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 全局异步线程池配置
 * <p>
 * 为什么要自定义线程池？
 * Spring Boot 默认的 @Async 线程池是无限队列、无限最大线程数的，
 * 在高并发场景下可能导致 OOM (OutOfMemoryError)。
 * 自定义线程池可以对资源进行精细化控制，提高系统的健壮性。
 *
 * @author chenxu
 */
@Configuration
@EnableAsync // 这个注解是开启异步功能的总开关，我们从 IngredientEventListener 移到这里，统一管理。
public class AsyncConfig implements AsyncConfigurer {

    /**
     * 重写 getAsyncExecutor 方法，返回我们自定义的线程池。
     * 当 Spring 框架发现任何被 @Async 标记的方法时，都会使用这个线程池来执行。
     */
    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 1. 核心线程数：CPU 核心数的两倍。这是常见的 IO 密集型任务推荐配置。
        //    我们的事件处理主要是数据库操作，属于 IO 密集型。
        int corePoolSize = Runtime.getRuntime().availableProcessors() * 2;
        executor.setCorePoolSize(corePoolSize);

        // 2. 最大线程数：核心线程数的两倍。当任务队列满了，会创建新线程，最多不超过这个数。
        executor.setMaxPoolSize(corePoolSize * 2);

        // 3. 任务队列容量：一个合理的缓冲值，比如 100。防止任务无限堆积。
        executor.setQueueCapacity(100);

        // 4. 线程名称前缀：给线程起个名字，在排查日志（比如用 jstack dump 线程堆栈）时非常有用。
        executor.setThreadNamePrefix("Async-Event-Worker-");

        // 5. 拒绝策略：当线程池和任务队列都满了之后，新来的任务怎么办？
        //    CallerRunsPolicy：不由新线程执行，而是由提交任务的那个线程（主线程）自己来执行。
        //    这样做的好处是，可以起到一种“反压”作用，减缓任务提交的速度，防止系统崩溃。
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());

        // 6. 线程空闲后的存活时间
        executor.setKeepAliveSeconds(60);

        // 初始化线程池
        executor.initialize();

        return executor;
    }
}