package bureau.backend.security;

import bureau.backend.domain.StaffAccount;
import bureau.backend.dto.AuthDtos.Profile;
import bureau.backend.repository.StaffRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

public class JwtFilter extends OncePerRequestFilter {
    public static final String DOCS_COOKIE = "bureau_docs";
    private final Tokens tokens;
    private final StaffRepository staff;

    public JwtFilter(Tokens tokens, StaffRepository staff) {
        this.tokens = tokens;
        this.staff = staff;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String raw = accessToken(request);
        if (raw != null) {
            try {
                Claims claims = tokens.parse(raw);
                UUID id = UUID.fromString(claims.getSubject());
                Long version = claims.get("ver", Long.class);
                staff.findById(id).filter(StaffAccount::isActive)
                        .filter(user -> version != null && user.getPasswordVersion() == version)
                        .ifPresent(this::authenticate);
            } catch (JwtException | IllegalArgumentException e) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }

    private String accessToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        String path = request.getServletPath();
        boolean documentation = path.equals("/swagger-ui.html") || path.startsWith("/swagger-ui/")
                || path.equals("/v3/api-docs") || path.startsWith("/v3/api-docs/");
        if (documentation && request.getMethod().equals("GET") && request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (DOCS_COOKIE.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    private void authenticate(StaffAccount user) {
        String access = user.isTemporaryPassword() ? "PASSWORD_CHANGE" : "ROLE_" + user.getRole().name();
        var auth = new UsernamePasswordAuthenticationToken(Profile.from(user), null,
                List.of(new SimpleGrantedAuthority(access)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
