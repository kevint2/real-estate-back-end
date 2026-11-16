package com.realestate.DataObjects.Agency;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AgencyDTO {
    private Long id;
    private String name;
    private String email;
    private String phone;
    private String nipt;
    private String address;
    private String logoUrl;
}
