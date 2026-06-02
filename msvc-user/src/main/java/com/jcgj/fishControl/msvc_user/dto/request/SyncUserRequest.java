package com.jcgj.fishControl.msvc_user.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SyncUserRequest {

    @NotBlank(message = "El auth0Id no puede estar vacío")
    private String auth0Id;

    @NotBlank(message = "El email no puede estar vacío")
    @Email(message = "El email no tiene un formato válido")
    private String email;

    @NotBlank(message = "El nombre no puede estar vacío")
    private String name;
}
