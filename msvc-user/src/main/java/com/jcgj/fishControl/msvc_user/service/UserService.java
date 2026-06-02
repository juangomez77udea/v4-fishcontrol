package com.jcgj.fishControl.msvc_user.service;

import com.jcgj.fishControl.msvc_user.dto.request.SyncUserRequest;
import com.jcgj.fishControl.msvc_user.dto.request.UpdateRolesRequest;
import com.jcgj.fishControl.msvc_user.dto.request.UpdateUserRequest;
import com.jcgj.fishControl.msvc_user.dto.response.PagedUsersResponse;
import com.jcgj.fishControl.msvc_user.dto.response.UserResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface UserService {

    // HU-01
    UserResponse syncUser(SyncUserRequest request);

    // HU-02
    UserResponse getAuthenticatedUser(String auth0Id);

    // HU-03
    UserResponse updateProfile(String auth0Id, UpdateUserRequest request);

    // HU-04
    List<String> getRoles(Long userId);
    UserResponse updateRoles(Long userId, UpdateRolesRequest request, String requestingAuth0Id);

    // HU-05
    PagedUsersResponse listUsers(String email, String role, Pageable pageable);
}