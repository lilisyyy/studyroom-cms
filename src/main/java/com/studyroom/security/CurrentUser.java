package com.studyroom.security;

import com.studyroom.entity.SysUser;
import com.studyroom.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** 当前登录用户工具 */
@Component
public class CurrentUser {

    @Autowired private SysUserService userService;

    public SysUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null || "anonymousUser".equals(auth.getName())) return null;
        return userService.getByUsername(auth.getName());
    }

    public Long id() {
        SysUser u = get();
        return u == null ? null : u.getId();
    }

    public boolean isAdmin() {
        SysUser u = get();
        return u != null && "ADMIN".equals(u.getRole());
    }
}
