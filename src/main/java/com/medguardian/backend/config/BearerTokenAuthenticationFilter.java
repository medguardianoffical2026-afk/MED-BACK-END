package com.medguardian.backend.config;

import com.medguardian.backend.entity.AuthToken;
import com.medguardian.backend.entity.User;
import com.medguardian.backend.exception.InvalidTokenException;
import com.medguardian.backend.service.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Component
public class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

	public static final String AUTH_ERROR_ATTRIBUTE = "medguardian.auth.error";

	private static final Set<String> PUBLIC_PATHS = Set.of(
			"/api/auth/register",
			"/api/auth/login",
			"/actuator/health"
	);

	private final TokenService tokenService;

	public BearerTokenAuthenticationFilter(TokenService tokenService) {
		this.tokenService = tokenService;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getServletPath();
		return PUBLIC_PATHS.contains(path) || path.startsWith("/actuator/health/");
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain
	) throws ServletException, IOException {
		String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

		if (authorizationHeader != null && SecurityContextHolder.getContext().getAuthentication() == null) {
			try {
				String rawToken = tokenService.extractBearerToken(authorizationHeader);
				AuthToken authToken = tokenService.validateToken(rawToken);
				User user = authToken.getUser();

				AuthenticatedUser principal = new AuthenticatedUser(
						user.getId(),
						user.getFullName(),
						user.getEmail(),
						authToken.getExpiresAt()
				);

				UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
						principal,
						null,
						List.of(new SimpleGrantedAuthority("ROLE_USER"))
				);
				authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
				SecurityContextHolder.getContext().setAuthentication(authentication);
			} catch (InvalidTokenException ex) {
				SecurityContextHolder.clearContext();
				request.setAttribute(AUTH_ERROR_ATTRIBUTE, ex.getMessage());
			}
		}

		filterChain.doFilter(request, response);
	}
}
