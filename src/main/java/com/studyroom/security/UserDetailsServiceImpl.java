package com.studyroom.security;

import com.studyroom.entity.SysUser;
import com.studyroom.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired private SysUserService userService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userService.getByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }
        if (user.getStatus() != null && user.getStatus() != 1) {
            throw new org.springframework.security.authentication.DisabledException("账号已被禁用");
        }
        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole() == null ? "USER" : user.getRole())
                .build();
    }
}
