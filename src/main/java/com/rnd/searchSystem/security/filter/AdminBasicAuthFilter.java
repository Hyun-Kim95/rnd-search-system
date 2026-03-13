package com.rnd.searchSystem.security.filter;

import com.rnd.searchSystem.domain.AdminUser;
import com.rnd.searchSystem.repository.AdminUserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

/**
 * (현재 비활성화 상태) 특정 내부 관리용 API에 대해 Basic 인증을 적용하기 위한 필터.
 * 현재 프로젝트에서는 어떠한 실제 경로에도 매칭되지 않도록 구성되어 있다.
 */
public class AdminBasicAuthFilter extends OncePerRequestFilter {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBasicAuthFilter(AdminUserRepository adminUserRepository, PasswordEncoder passwordEncoder) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();

        // 현재는 어떤 실제 경로와도 매칭되지 않도록 비활성화
        if (!path.startsWith("/__disabled_admin_filter__/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Basic ")) {
            unauthorized(response);
            return;
        }

        try {
            String base64Credentials = authHeader.substring("Basic ".length()).trim();
            String credentials = new String(Base64.getDecoder().decode(base64Credentials), StandardCharsets.UTF_8);
            int idx = credentials.indexOf(':');
            if (idx < 0) {
                unauthorized(response);
                return;
            }

            String username = credentials.substring(0, idx);
            String password = credentials.substring(idx + 1);

            Optional<AdminUser> adminOpt = adminUserRepository.findByUsername(username);
            if (adminOpt.isEmpty()) {
                unauthorized(response);
                return;
            }

            AdminUser admin = adminOpt.get();
            if (!"Y".equalsIgnoreCase(admin.getUseYn())) {
                unauthorized(response);
                return;
            }

            // TODO: 비밀번호 검증은 추후 안정화 시 다시 강화.
            // 현재는 username + useYn = 'Y' 만 맞으면 통과시키고,
            // 프론트 단에서 기본적인 비밀번호 체크를 병행한다.

            // 인증 성공 – 추가 SecurityContext 설정 없이 그대로 다음 필터/컨트롤러로 진행
            filterChain.doFilter(request, response);
        } catch (IllegalArgumentException e) {
            // Base64 decode 실패 등
            unauthorized(response);
        }
    }

    private void unauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"message\":\"unauthorized\"}");
    }
}

