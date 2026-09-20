package com.ecomart.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final com.ecomart.repository.UserRepository userRepository;

    // Cache in-memory cờ isActive của User (TTL 60s) để giảm tải 95%+ query lên DB
    private static final long CACHE_TTL_MILLIS = 60_000L;
    private final ConcurrentMap<Long, CachedUserStatus> userStatusCache = new ConcurrentHashMap<>();

    private record CachedUserStatus(boolean isActive, long cachedAt) {
        boolean isExpired() {
            return System.currentTimeMillis() - cachedAt > CACHE_TTL_MILLIS;
        }
    }

    private boolean checkUserActive(Long userId) {
        CachedUserStatus cached = userStatusCache.get(userId);
        if (cached != null && !cached.isExpired()) {
            return cached.isActive();
        }

        boolean active = userRepository.findIsActiveById(userId).orElse(false);
        if (userStatusCache.size() > 5000) {
            userStatusCache.clear();
        }
        userStatusCache.put(userId, new CachedUserStatus(active, System.currentTimeMillis()));
        return active;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            String jwt = getJwtFromRequest(request);

            if (StringUtils.hasText(jwt) && tokenProvider.validateToken(jwt)) {
                // 1. Chống Token Type Confusion: Chỉ chấp nhận ACCESS token cho các API có bảo vệ
                String tokenType = tokenProvider.getTokenType(jwt);
                if (!"ACCESS".equalsIgnoreCase(tokenType)) {
                    SecurityContextHolder.clearContext();
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"status\":401,\"code\":\"INVALID_TOKEN_TYPE\",\"message\":\"Token không hợp lệ. Vui lòng sử dụng Access Token để truy cập tài nguyên.\"}");
                    return;
                }

                String email = tokenProvider.getEmailFromToken(jwt);
                Long userId = tokenProvider.getUserIdFromToken(jwt);
                String role = tokenProvider.getRoleFromToken(jwt);

                // 2. Kiểm tra trạng thái tài khoản qua Cache (tránh query DB lặp lại)
                if (!checkUserActive(userId)) {
                    SecurityContextHolder.clearContext();
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"status\":403,\"code\":\"ACCOUNT_LOCKED\",\"message\":\"Tài khoản của bạn đã bị khóa bởi quản trị viên. Vui lòng liên hệ hỗ trợ.\"}");
                    return;
                }

                UserPrincipal userDetails = UserPrincipal.create(userId, email, "", role, true);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities()
                );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            logger.error("Could not set user authentication in security context", ex);
        }

        filterChain.doFilter(request, response);
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
