package com.travel.guide.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.travel.guide.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
