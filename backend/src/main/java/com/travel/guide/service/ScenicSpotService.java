package com.travel.guide.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.travel.guide.entity.ScenicSpot;

import java.util.List;

public interface ScenicSpotService extends IService<ScenicSpot> {

    /**
     * 补全景点经纬度（如果缺失）。
     * 如果景点缺少 longitude 或 latitude，则调用高德 POI 搜索自动补全，并保存到数据库。
     *
     * @param spot     景点实体
     * @param cityName 城市名（用于高德搜索）
     */
    void completeSpotGeoIfMissing(ScenicSpot spot, String cityName);

    /**
     * 根据城市ID和景点名称查找景点。
     *
     * @param cityId 城市ID
     * @param name   景点名称
     * @return 匹配的景点，如果没有则返回null
     */
    ScenicSpot findByCityIdAndName(Long cityId, String name);

    /**
     * 根据城市名和景点名称查找景点。
     *
     * @param cityName 城市名称
     * @param name     景点名称
     * @return 匹配的景点，如果没有则返回null
     */
    ScenicSpot findByCityNameAndName(String cityName, String name);

    /**
     * 根据城市ID和景点名称列表批量查找景点。
     *
     * @param cityId 城市ID
     * @param names 景点名称列表
     * @return 匹配的景点列表
     */
    List<ScenicSpot> findByCityIdAndNames(Long cityId, List<String> names);

    /**
     * 补全景点信息（如果缺失）。
     * 先调用高德补全经纬度和地址，再使用 AI 补全开放时间、票价、介绍、提示。
     * 只填充原本为空的字段，不覆盖已有内容，不触碰 coverImage。
     *
     * @param spot 景点实体（传入的实体会被修改）
     * @param cityName 城市名（用于高德和 AI 补全）
     * @return 补全后的景点实体（与传入的 spot 同一对象）
     */
    ScenicSpot completeSpotInfoIfMissing(ScenicSpot spot, String cityName);
}
