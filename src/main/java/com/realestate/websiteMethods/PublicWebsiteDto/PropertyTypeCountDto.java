package com.realestate.websiteMethods.PublicWebsiteDto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PropertyTypeCountDto {
    private String name;
    private long count;
    private String icon;
}
