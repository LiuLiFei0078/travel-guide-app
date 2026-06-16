package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.guide.entity.UserTravelNote;
import com.travel.guide.mapper.UserTravelNoteMapper;
import com.travel.guide.service.UserTravelNoteService;
import org.springframework.stereotype.Service;

@Service
public class UserTravelNoteServiceImpl extends ServiceImpl<UserTravelNoteMapper, UserTravelNote>
        implements UserTravelNoteService {
}
