package com.usedcar.trade.security;

import com.usedcar.trade.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long getCurrentUserId() {
        SecurityUser securityUser = getSecurityUser();
        if (securityUser == null) {
            throw new BusinessException(4010, "NOT_LOGGED_IN");
        }
        return securityUser.getUser().getId();
    }

    public static Long getCurrentUserIdOrNull() {
        SecurityUser securityUser = getSecurityUser();
        return securityUser == null ? null : securityUser.getUser().getId();
    }

    public static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.getAuthorities().stream().anyMatch(auth -> "ROLE_ADMIN".equals(auth.getAuthority()));
    }

    private static SecurityUser getSecurityUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof SecurityUser) {
            return (SecurityUser) principal;
        }
        return null;
    }
}
