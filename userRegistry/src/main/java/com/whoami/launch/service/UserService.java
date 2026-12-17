package com.whoami.launch.service;

import com.whoami.launch.dto.UserResponse;
import com.whoami.launch.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserService {

    User getUserByEmail(String email);

    Optional<User> getUserByUserId(String userId);

    List<UserResponse> getAllUsers();

    User saveUser(User user);

    User updateUser(User user);

    boolean userExists(String email);
}
