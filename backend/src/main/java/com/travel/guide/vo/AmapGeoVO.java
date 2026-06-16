package com.travel.guide.vo;

import lombok.Data;

@Data
public class AmapGeoVO {

    private String longitude;

    private String latitude;

    private String formattedAddress;

    private String province;

    private String city;

    private String district;
}