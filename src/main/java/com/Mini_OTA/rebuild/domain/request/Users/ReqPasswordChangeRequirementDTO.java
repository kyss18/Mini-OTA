package com.Mini_OTA.rebuild.domain.request.Users;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ReqPasswordChangeRequirementDTO {
    @NotEmpty(message = "userIds is required")
    private List<Long> userIds;
}
