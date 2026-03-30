package com.api.service;

import com.api.entity.User;

import java.util.List;

public interface RedisService {


    List<User> listUser(String id);

    User listOne(String id);
}
