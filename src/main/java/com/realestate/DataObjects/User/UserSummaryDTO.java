package com.realestate.DataObjects.User;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Only 7 fields fetched from DB instead of full entity.
 * Never exposes password or sensitive fields.
 */
@Getter
@AllArgsConstructor
public class UserSummaryDTO {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private boolean active;
    private LocalDateTime createdAt;
}
