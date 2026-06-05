package com.microservices.app.utils;


import com.microservices.app.models.User;
import com.microservices.app.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthUtil {

    @Autowired
    UserRepository userRepository;

    public Long loggedInUserId(){

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findUserByUserName(authentication.getName()).orElseThrow(
                () -> new RuntimeException("User not found")
        );

        return user.getUserId();
    }

    public User loggedInUser(){

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findUserByUserName(authentication.getName()).orElseThrow(
                () -> new RuntimeException("User not found")
        );

        return user;
    }



}
