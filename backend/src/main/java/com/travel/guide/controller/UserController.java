package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.travel.guide.common.Result;
import com.travel.guide.entity.User;
import com.travel.guide.service.UserService;
import com.travel.guide.vo.UserVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public Result<UserVO> register(@RequestBody User user) {
        if (user == null || !StringUtils.hasText(user.getUsername())) {
            return Result.fail("用户名不能为空");
        }
        if (!StringUtils.hasText(user.getPassword())) {
            return Result.fail("密码不能为空");
        }

        String username = user.getUsername().trim();
        User existingUser = getByUsername(username);
        if (existingUser != null) {
            return Result.fail("用户名已存在");
        }

        user.setId(null);
        user.setUsername(username);
        user.setRole("user");
        if (!StringUtils.hasText(user.getNickname())) {
            user.setNickname(username);
        }
        if (user.getStatus() == null) {
            user.setStatus(1);
        }

        // MVP only: passwords are stored as plain text for now. Production must use BCrypt or another strong hash.
        userService.save(user);
        log.info("用户注册成功：username={}", username);
        return Result.success(toVO(user));
    }

    @PostMapping("/login")
    public Result<UserVO> login(@RequestBody User loginUser) {
        if (loginUser == null || !StringUtils.hasText(loginUser.getUsername())) {
            log.warn("用户登录失败：username=空, 原因=用户名不能为空");
            return Result.fail("用户名不能为空");
        }
        if (!StringUtils.hasText(loginUser.getPassword())) {
            log.warn("用户登录失败：username={}, 原因=密码不能为空", loginUser.getUsername().trim());
            return Result.fail("密码不能为空");
        }

        String username = loginUser.getUsername().trim();
        User user = getByUsername(username);
        // MVP only: plain text comparison. Production must compare encrypted password hashes.
        if (user == null || !Objects.equals(user.getPassword(), loginUser.getPassword())) {
            log.warn("用户登录失败：username={}, 原因=用户名或密码错误", username);
            return Result.fail("用户名或密码错误");
        }
        if (!Objects.equals(user.getStatus(), 1)) {
            log.warn("用户登录失败：username={}, 原因=账号已被禁用", username);
            return Result.fail("账号已被禁用");
        }

        log.info("用户登录成功：username={}, role={}", user.getUsername(), StringUtils.hasText(user.getRole()) ? user.getRole() : "user");
        return Result.success(toVO(user));
    }

    @GetMapping("/{id}")
    public Result<UserVO> getUser(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        return Result.success(toVO(user));
    }

    @PutMapping("/{id}")
    public Result<UserVO> updateUser(@PathVariable Long id, @RequestBody User user) {
        User existingUser = userService.getById(id);
        if (existingUser == null) {
            return Result.fail("用户不存在");
        }

        if (user != null) {
            if (user.getNickname() != null) {
                existingUser.setNickname(user.getNickname());
            }
            if (user.getAvatar() != null) {
                existingUser.setAvatar(user.getAvatar());
            }
            if (user.getPhone() != null) {
                existingUser.setPhone(user.getPhone());
            }
        }

        userService.updateById(existingUser);
        log.info("用户资料更新成功：userId={}", id);
        return Result.success(toVO(userService.getById(id)));
    }

    @PutMapping("/{id}/password")
    public Result<Void> updatePassword(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String oldPassword = body == null ? null : body.get("oldPassword");
        String newPassword = body == null ? null : body.get("newPassword");
        if (!StringUtils.hasText(oldPassword)) {
            return Result.fail("旧密码不能为空");
        }
        if (!StringUtils.hasText(newPassword)) {
            return Result.fail("新密码不能为空");
        }

        User user = userService.getById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        // MVP only: plain text comparison. Production must use BCrypt or another strong hash.
        if (!Objects.equals(user.getPassword(), oldPassword)) {
            return Result.fail("旧密码错误");
        }

        user.setPassword(newPassword);
        userService.updateById(user);
        log.info("用户修改密码成功：userId={}", id);
        return Result.success();
    }

    /**
     * 通过手机号重置密码为默认密码 123456。
     * 注意：这是演示版功能，生产环境必须接入短信/邮箱验证码。
     */
    @PostMapping("/reset-password-by-phone")
    public Result<Void> resetPasswordByPhone(@RequestBody Map<String, String> body) {
        log.info("收到重置密码请求：body={}", body);
        String phone = body == null ? null : body.get("phone");
        if (!StringUtils.hasText(phone)) {
            return Result.fail("手机号不能为空");
        }
        if (!phone.matches("^1[3-9]\\d{9}$")) {
            return Result.fail("手机号格式不正确");
        }

        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getPhone, phone);
        User user = userService.getOne(queryWrapper, false);
        if (user == null) {
            return Result.fail("手机号未绑定账号");
        }

        user.setPassword("123456");
        userService.updateById(user);
        log.info("通过手机号重置密码：phone={}", phone);
        return Result.success();
    }

    private User getByUsername(String username) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        return userService.getOne(queryWrapper, false);
    }

    private UserVO toVO(User user) {
        if (user == null) {
            return null;
        }

        UserVO userVO = new UserVO();
        userVO.setId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setNickname(user.getNickname());
        userVO.setAvatar(user.getAvatar());
        userVO.setPhone(user.getPhone());
        userVO.setRole(StringUtils.hasText(user.getRole()) ? user.getRole() : "user");
        userVO.setStatus(user.getStatus());
        userVO.setCreatedTime(user.getCreatedTime());
        userVO.setUpdatedTime(user.getUpdatedTime());
        return userVO;
    }
}
