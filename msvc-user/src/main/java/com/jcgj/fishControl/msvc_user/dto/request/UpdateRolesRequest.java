package com.jcgj.fishControl.msvc_user.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRolesRequest {

    @NotNull(message = "La lista de roles no puede ser nula")
    private List<String> roles;
}