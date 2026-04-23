package com.gitpulse.analytics.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.gitpulse.analytics.entity.UserAccount;
import com.gitpulse.analytics.exception.UnauthorizedException;
import com.gitpulse.analytics.repository.UserRepository;
import com.gitpulse.analytics.security.UserPrincipal;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserAccount requireCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }

        return userRepository.findById(principal.getId())
            .orElseThrow(() -> new UnauthorizedException("User not found"));
    }
}
