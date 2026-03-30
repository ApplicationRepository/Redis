package com.api.config;

import lombok.extern.slf4j.Slf4j;
import org.aopalliance.intercept.MethodInterceptor;
import org.redisson.api.RedissonClient;
import org.springframework.aop.MethodBeforeAdvice;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import java.lang.reflect.Proxy;

@Slf4j
@Component
public class RedissonProxyPostProcessor implements BeanPostProcessor {

    @Value("${spring.application.name:default-app}")
    private String projectName;

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        // 只拦截 RedissonClient 实例
        if (bean instanceof RedissonClient) {
            String fullPrefix = projectName + ":";
            ProxyFactory proxyFactory = new ProxyFactory(bean);
            // 关键：设置为 true 则使用 CGLIB 代理，允许强转回 Redisson 实现类
            // 设置为 false 则使用 JDK 接口代理
            proxyFactory.setProxyTargetClass(Boolean.TRUE);
            proxyFactory.addAdvice((MethodInterceptor) invocation -> {
                String methodName = invocation.getMethod().getName();
                Object[] args = invocation.getArguments();
                // 拦截所有 getXXX(String name) 方法注入项目前缀
                if (methodName.startsWith("get") && args != null && args.length > 0 && args[0] instanceof String) {
                    String key = (String) args[0];
                    if (!key.startsWith(fullPrefix) && !key.startsWith("redisson")) {
                        args[0] = fullPrefix + key;
                        log.debug("Redisson 自动注入前缀: {} -> {}{}", key, fullPrefix, key);
                    }
                }
                return invocation.proceed();
            });
            return proxyFactory.getProxy();
        }
        return bean;
    }

}