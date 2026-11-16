package com.realestate.websiteMethods.PublicWebsiteDto;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class TicketRequest {
    private String email;
    private String subject;
    private String category;
    private String description;
    private MultipartFile attachment;
}