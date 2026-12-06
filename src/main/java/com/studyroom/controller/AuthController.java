package com.studyroom.controller;

import com.studyroom.common.Result;
import com.studyroom.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    @Autowired private SysUserService userService;

    @PostMapping("/doRegister")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam(required = false) String realName,
                           @RequestParam(required = false) String phone,
                           @RequestParam(required = false) String email,
                           RedirectAttributes ra) {
        Result<?> result = userService.register(username, password, realName, phone, email);
        if (result.isSuccess()) {
            ra.addFlashAttribute("success", "注册成功，请使用新账号登录");
            return "redirect:/login";
        }
        ra.addFlashAttribute("error", result.getMsg());
        return "redirect:/register";
    }
}
