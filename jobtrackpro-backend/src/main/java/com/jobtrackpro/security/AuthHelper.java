package com.jobtrackpro.security;

import com.jobtrackpro.exception.UnauthorizedException;
import com.jobtrackpro.model.User;
import com.jobtrackpro.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthHelper {

    @Autowired
    private UserRepository userRepository;

    public User getCurrentUser() {
        String email = SecurityContextHolder.getContext()
                           .getAuthentication()
                           .getName();
        return userRepository.findByEmail(email)
                   .orElseThrow(() -> new UnauthorizedException("User not found"));
    }
}