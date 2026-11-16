package com.realestate.DataObjects.Property;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
@NoArgsConstructor
public class PhotoDto {
    private Long id;
    private String path;
    private boolean primary;
}