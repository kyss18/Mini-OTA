package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Users.*;
import com.Mini_OTA.rebuild.domain.response.Users.ResUser;
import com.Mini_OTA.rebuild.domain.response.Users.ResUserPaginate;
import com.Mini_OTA.rebuild.service.base.CrudService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

/**
 * What UserController sees of UserService (the auth helpers stay on the concrete class).
 * {@code findAll(Pageable)} is blocked (would list every user regardless of level:
 * use {@link #fetch_all} / {@link #searchUsers}).
 */
public interface UserCrud extends CrudService<Long, ReqCreateUserDTO, ReqUpdateUserDTO, ResUser, ResUser> {
    ResUserPaginate fetch_all(Specification<User> specification, Pageable pageable);

    ResUserPaginate searchUsers(UserSearchRequest req, Pageable pageable);

    /** Raw entity (GET /admin/users/{id} returns the entity JSON). */
    User fetch_id_all(Long id);

    List<String> getEmailDomains();

    User update_own(ReqUpdateMeLocal req);

    ResUser update_All(Long userId, ReqUpdateAllLocalDTO req);

    void require_password_change(ReqPasswordChangeRequirementDTO req);
}
