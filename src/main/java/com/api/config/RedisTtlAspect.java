package com.api.config;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Aspect
@Component
public class RedisTtlAspect {

    @Value("${spring.redis.global-ttl:3600}")
    private long globalTtl;

    /**
     * 拦截 ValueOperations 的 set 方法
     * 匹配：set(K key, V value) -> 自动加上全局过期时间
     */
    @Around("execution(* org.springframework.data.redis.core.ValueOperations.set(..)) && args(key, value)")
    public Object aroundSet(ProceedingJoinPoint joinPoint, Object key, Object value) throws Throwable {
        // 获取方法参数数量，如果是 2 个参数（key, value），说明没传过期时间
        if (joinPoint.getArgs().length == 2) {
            log.debug("AOP 拦截：为 Key [{}] 自动注入全局过期时间 {}s", key, globalTtl);
            // 重新调用带过期时间的方法重载
            return joinPoint.getTarget().getClass()
                    .getMethod("set", Object.class, Object.class, long.class, TimeUnit.class)
                    .invoke(joinPoint.getTarget(), key, value, globalTtl, TimeUnit.SECONDS);
        }
        // 如果原本就传了 4 个参数（带过期时间的），则直接执行，不干预
        return joinPoint.proceed();
    }
}