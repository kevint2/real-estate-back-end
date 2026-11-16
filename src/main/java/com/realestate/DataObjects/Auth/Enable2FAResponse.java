package com.realestate.DataObjects.Auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Enable2FAResponse {
    /** Informational message â€” tells the tester to check the DB */
    private String message;
    /** userId so the tester knows which row to look up in two_factor_code */
    private Long userId;
}
