package com.inttra.mercury.validator;

import com.google.common.base.Strings;
import com.inttra.mercury.auth.model.InttraPrincipal;
import com.inttra.mercury.util.CollectionSupport;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.validator.constraints.NotEmpty;

import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.ForbiddenException;
import java.util.Map;

@Slf4j
public class AccountValidator {

    /**
     * Validates the Roles & CompanyId value provided with LoggedInUser.
     * Must match atleast one role and company combination. Throws Forbidden exception if none of them matches.
     * @param loggedInUser --> LoggedIn User
     * @param roleCompanyIdMap --> Map containing expected role and CompanyId Map<Role, CompanyId>
     *
     */
    public static void validateUserAuthorization(@NotNull InttraPrincipal loggedInUser, @NotNull @NotEmpty Map<String, String> roleCompanyIdMap) {
        validateRolesAndCompanyId(roleCompanyIdMap);
        if(!roleCompanyIdMap.entrySet().stream().anyMatch(entry -> validate(loggedInUser, entry.getKey(), entry.getValue()))) {
            throw new ForbiddenException("Logged user is not allowed to perform this action.");
        }
    }

    private static void validateRolesAndCompanyId(Map<String, String> roleCompanyIdMap) {
        if(roleCompanyIdMap.entrySet().stream().anyMatch(entry -> entry == null
                || Strings.isNullOrEmpty(entry.getKey())
                || Strings.isNullOrEmpty(entry.getValue()))) {
            throw new IllegalArgumentException("RoleCompanyMap cannot be empty/ have empty values");
        }
    }

    private static boolean validate(InttraPrincipal loggedInUser, String expectedRole, String expectedCompanyId) {
        String loggedInUserCompanyId = loggedInUser.getCompanyId() != null ? loggedInUser.getCompanyId().toString() : "";
        return CollectionSupport.collectionHas(loggedInUser.getAllRoles(), expectedRole) && expectedCompanyId.equalsIgnoreCase(loggedInUserCompanyId);
    }
}
