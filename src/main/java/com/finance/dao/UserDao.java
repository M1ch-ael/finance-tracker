package com.finance.dao;

import com.finance.model.User;

import java.util.Optional;

public interface UserDao {

    User create(User user);

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    long count();
}