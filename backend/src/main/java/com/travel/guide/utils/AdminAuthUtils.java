package com.travel.guide.utils;

import com.travel.guide.entity.User;
import com.travel.guide.service.UserService;
import org.springframework.stereotype.Component;

@Component
public class AdminAuthUtils {

    private final UserService userService;

    public AdminAuthUtils(UserService userService) {
        this.userService = userService;
    }

    /**
     * MVP only: simple role check by userId. Production should use JWT / Spring Security.
     */
    public boolean isAdmin(Long userId) {
        if (userId == null) {
            return false;
        }

        User user = userService.getById(userId);
        return user != null && "admin".equals(user.getRole());
    }
}
