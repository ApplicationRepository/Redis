package com.api.service.impl;

import com.api.entity.User;
import com.api.service.RedisService;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.locks.Lock;

@Service
public class RedisServiceImpl implements RedisService {


    @Autowired
    private RedissonClient redissonClient;


    @Override
    @Cacheable(cacheNames = "user:list")
    public List<User> listUser(String id) {
        Lock lock = this.redissonClient.getLock("user_info_list");
        lock.lock();
        try {
            List<User> userList = Arrays.asList(new User("张三", 18), new User("李四", 20));
            userList.forEach(System.out::println);
            return userList;
        } finally {
            lock.unlock();
        }
    }

    @Override
    @Cacheable(cacheNames = "user:one")
    public User listOne(String id) {
        return new User("张三", 18);
    }


}
