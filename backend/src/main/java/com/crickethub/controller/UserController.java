package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.UserSummaryDto;
import com.crickethub.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserSummaryDto>>> getUsers() {
        return ResponseEntity.ok(
            ApiResponse.ok("Users retrieved successfully", userService.getAllUsers())
        );
    }
}
