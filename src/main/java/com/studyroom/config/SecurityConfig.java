package com.studyroom.config;

import com.studyroom.security.UserDetailsServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security 配置
 * 角色：ROLE_USER 普通用户 / ROLE_ADMIN 管理员
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // 静态资源与公共页面（内容仅浏览为公开，发布/评论需登录）
                .requestMatchers("/", "/index", "/rooms", "/room/**", "/qa",
                        "/notice/**", "/login", "/register", "/doRegister",
                        "/api/qa/ask", "/api/qa/hot",
                        "/css/**", "/js/**", "/images/**", "/webjars/**", "/favicon.ico",
                        "/error", "/403").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/content/**").permitAll()
                // 管理后台与数据大屏
                .requestMatchers("/admin/**", "/dashboard", "/api/admin/**", "/api/dashboard/**")
                    .hasRole("ADMIN")
                // 其余均需登录
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/doLogin")
                .usernameParameter("username")
                .passwordParameter("password")
                .defaultSuccessUrl("/index", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .rememberMe(remember -> remember.key("studyroom-remember-key").tokenValiditySeconds(7 * 24 * 3600))
            .csrf(csrf -> csrf.disable())
            .exceptionHandling(e -> e.accessDeniedPage("/403"));

        return http.build();
    }
}
