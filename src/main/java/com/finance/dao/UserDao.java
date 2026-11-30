package com.finance.dao;

import com.finance.dto.UserSummary;
import com.finance.model.User;

import java.util.List;
import java.util.Optional;

public interface UserDao {

    User create(User user);

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    long count();

    void delete(long id);

    List<UserSummary> findAllWithTransactionCount();
}