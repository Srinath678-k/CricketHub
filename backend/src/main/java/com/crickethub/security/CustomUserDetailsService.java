package com.crickethub.security;

import com.crickethub.entity.User;
import com.crickethub.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        User user = userRepository.findByIdentifier(identifier)
            .orElseThrow(() -> new UsernameNotFoundException("User not found with identifier: " + identifier));

        String principal = (user.getPhone() != null && !user.getPhone().isBlank())
            ? user.getPhone()
            : user.getEmail();

        return new org.springframework.security.core.userdetails.User(
            principal,
            user.getPasswordHash() != null ? user.getPasswordHash() : "",
            user.isActive(),
            true,
            true,
            true,
            List.of(new SimpleGrantedAuthority("ROLE_" + user.getAccountRole().name()))
        );
    }
}
