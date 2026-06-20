package com.travel.guide.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.guide.entity.GuideArticle;

public interface GuideArticleService extends IService<GuideArticle> {

    GuideArticle generateGuideArticleByAi(GuideArticle guideArticle, String cityName);
}
