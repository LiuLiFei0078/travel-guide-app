package com.travel.guide.vo;

import lombok.Data;

@Data
public class AmapPoiVO {

    private String amapPoiId;

    private String name;

    private String type;

    private String address;

    private String province;

    private String city;

    private String district;

    private String longitude;

    private String latitude;

    private String tel;

    private String businessArea;

    private String formattedAddress;
}