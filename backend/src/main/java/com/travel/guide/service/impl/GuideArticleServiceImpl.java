package com.travel.guide.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.travel.guide.entity.GuideArticle;
import com.travel.guide.mapper.GuideArticleMapper;
import com.travel.guide.service.GuideArticleService;
import org.springframework.stereotype.Service;

@Service
public class GuideArticleServiceImpl extends ServiceImpl<GuideArticleMapper, GuideArticle> implements GuideArticleService {
}
