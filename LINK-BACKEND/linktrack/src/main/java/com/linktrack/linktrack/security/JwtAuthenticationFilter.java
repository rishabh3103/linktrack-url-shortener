package com.linktrack.linktrack.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Validates incoming Bearer JWT tokens and populates Spring Security's context per request.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final TokenRevocationService tokenRevocationService;
    private final SessionActivityService sessionActivityService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            request.setAttribute(JwtAuthenticationEntryPoint.AUTH_ERROR_ATTR, "Bearer token is empty");
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = jwtService.parseClaims(token);
            if (!jwtService.isCurrentBootInstance(claims)) {
                request.setAttribute(
                        JwtAuthenticationEntryPoint.AUTH_ERROR_ATTR,
                        "Session expired because the server restarted"
                );
                filterChain.doFilter(request, response);
                return;
            }

            String tokenId = jwtService.extractTokenId(claims);
            if (tokenRevocationService.isTokenRevoked(tokenId)) {
                request.setAttribute(JwtAuthenticationEntryPoint.AUTH_ERROR_ATTR, "Session token has been logged out");
                filterChain.doFilter(request, response);
                return;
            }

            if (!sessionActivityService.touchIfActive(
                    tokenId,
                    jwtService.extractIssuedAt(claims),
                    jwtService.getIdleTimeoutMs()
            )) {
                request.setAttribute(
                        JwtAuthenticationEntryPoint.AUTH_ERROR_ATTR,
                        "Session expired due to inactivity"
                );
                filterChain.doFilter(request, response);
                return;
            }

            String email = jwtService.extractEmail(claims);
            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                if (userDetails instanceof UserPrincipal principal
                        && principal.getTokenVersion() != jwtService.extractTokenVersion(claims)) {
                    request.setAttribute(
                            JwtAuthenticationEntryPoint.AUTH_ERROR_ATTR,
                            "Session has been invalidated. Please sign in again."
                    );
                    filterChain.doFilter(request, response);
                    return;
                }
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (ExpiredJwtException ex) {
            log.debug("Expired JWT token for request {}", request.getRequestURI());
            request.setAttribute(JwtAuthenticationEntryPoint.AUTH_ERROR_ATTR, "Authentication token has expired");
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            log.debug("Invalid JWT token for request {}: {}", request.getRequestURI(), ex.getMessage());
            request.setAttribute(JwtAuthenticationEntryPoint.AUTH_ERROR_ATTR, "Invalid authentication token");
        }

        filterChain.doFilter(request, response);
    }
}
