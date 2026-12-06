package com.studyroom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.common.Result;
import com.studyroom.entity.SysUser;
import com.studyroom.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysUserService {

    @Autowired private SysUserMapper userMapper;
    @Autowired private PasswordEncoder passwordEncoder;

    public SysUser getById(Long id) {
        return userMapper.selectById(id);
    }

    public SysUser getByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
    }

    /** 用户注册，返回校验结果 */
    public Result<SysUser> register(String username, String password, String realName, String phone, String email) {
        if (username == null || username.trim().length() < 3) {
            return Result.fail("账号长度不能少于3个字符");
        }
        if (password == null || password.length() < 6) {
            return Result.fail("密码长度不能少于6位");
        }
        if (getByUsername(username) != null) {
            return Result.fail("该账号已被注册");
        }
        SysUser user = new SysUser();
        user.setUsername(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setRealName(realName);
        user.setPhone(phone);
        user.setEmail(email);
        user.setRole("USER");
        user.setStatus(1);
        user.setPoints(0);
        userMapper.insert(user);
        return Result.ok("注册成功", user);
    }

    public List<SysUser> listUsers() {
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .orderByDesc(SysUser::getCreateTime));
    }

    public void updateStatus(Long id, Integer status) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setStatus(status);
        userMapper.updateById(user);
    }

    /** 增加积分 */
    public void addPoints(Long userId, int delta) {
        SysUser user = userMapper.selectById(userId);
        if (user != null) {
            user.setPoints(Math.max(0, (user.getPoints() == null ? 0 : user.getPoints()) + delta));
            userMapper.updateById(user);
        }
    }

    public void updateProfile(SysUser user) {
        userMapper.updateById(user);
    }

    public long countUsers() {
        return userMapper.selectCount(null);
    }
}
