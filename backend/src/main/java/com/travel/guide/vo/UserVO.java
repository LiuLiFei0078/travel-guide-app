package com.travel.guide.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatar;

    private String phone;

    private String role;

    private Integer status;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
