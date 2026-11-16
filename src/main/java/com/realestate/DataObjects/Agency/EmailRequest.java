package com.realestate.DataObjects.Agency;

import lombok.Data;

@Data
public class EmailRequest {
    private String agency;
    private String email;
    private String size;
}