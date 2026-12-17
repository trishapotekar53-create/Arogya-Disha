package com.innovation.lombokprg.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.exception.ForbiddenException;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.UserRepository;

@Service
public class CurrentUserService {

    @Autowired
    private UserRepository userRepository;

    public User requireUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new ForbiddenException("Not authenticated");
        }
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ForbiddenException("User not found"));
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(requireUser().getRole());
    }

    public boolean isAsha() {
        return "ASHA".equalsIgnoreCase(requireUser().getRole());
    }

    public boolean isCitizen() {
        return "CITIZEN".equalsIgnoreCase(requireUser().getRole())
                || "USER".equalsIgnoreCase(requireUser().getRole());
    }
}
