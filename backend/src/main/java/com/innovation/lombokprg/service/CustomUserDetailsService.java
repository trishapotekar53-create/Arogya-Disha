package com.innovation.lombokprg.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.UserRepository;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        String cleanUsername = username.trim();

        User user = userRepository
                .findByUsername(cleanUsername)
                .orElseThrow(() ->
                    new UsernameNotFoundException(
                        "User not found: " + cleanUsername
                    )
                );

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername().trim())
                .password(user.getPassword())
                .roles(user.getRole())
                .build();
    }
}