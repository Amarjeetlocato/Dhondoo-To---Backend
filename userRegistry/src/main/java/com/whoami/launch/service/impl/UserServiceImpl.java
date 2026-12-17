package com.whoami.launch.service.impl;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.whoami.launch.dto.UserResponse;
import com.whoami.launch.entity.User;
import com.whoami.launch.exception.UserNotFoundException;
import com.whoami.launch.repository.UserRepository;
import com.whoami.launch.service.UserService;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public User getUserByEmail(String email) {

        Optional<User> optionalUser =
                userRepository.findByEmail(email);

        return optionalUser.orElseThrow(() ->
                new UserNotFoundException(
                        "User not found with email: " + email
                ));
    }

    @Override
    public Optional<User> getUserByUserId(String userId) {

        return userRepository.findByUserId(userId);
    }

    @Override
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(u -> {
            UserResponse response = new UserResponse();
            response.setUserId(u.getUserId());
            response.setFullName(u.getFullName());
            response.setEmail(u.getEmail());
            response.setVerified(u.isVerified());
            return response;
        }).collect(Collectors.toList());
    }

    @Override
    public User saveUser(User user) {

        return userRepository.save(user);
    }

    @Override
    public User updateUser(User user) {

        return userRepository.save(user);
    }

    @Override
    public boolean userExists(String email) {

        return userRepository.findByEmail(email).isPresent();
    }
}
