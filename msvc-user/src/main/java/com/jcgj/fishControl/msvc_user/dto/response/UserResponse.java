
package com.jcgj.fishControl.msvc_user.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private Long id;
    private String auth0Id;
    private String email;
    private String name;
    private String phone;
    private String[] roles;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
 