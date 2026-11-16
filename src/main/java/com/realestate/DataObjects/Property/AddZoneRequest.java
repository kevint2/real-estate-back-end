package com.realestate.DataObjects.Property;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddZoneRequest {

    @NotBlank
    private String name;

    @NotNull
    private Long cityId;
}
