package bureau.backend.controller;

import bureau.backend.dto.AuthDtos.*;
import bureau.backend.domain.Role;
import bureau.backend.security.JwtFilter;
import bureau.backend.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/login")
    public TokensResponse login(@Valid @RequestBody Login input, HttpServletRequest req, HttpServletResponse res) {
        return withDocsCookie(auth.login(input), req, res);
    }

    @PostMapping("/refresh")
    public TokensResponse refresh(@Valid @RequestBody Refresh input, HttpServletRequest req, HttpServletResponse res) {
        return withDocsCookie(auth.refresh(input.refreshToken()), req, res);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody Refresh input, HttpServletRequest req, HttpServletResponse res) {
        auth.logout(input.refreshToken());
        docsCookie("", Duration.ZERO, req, res);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearer")
    public Profile me(@AuthenticationPrincipal Profile profile) { return profile; }

    @PostMapping("/change-password")
    @SecurityRequirement(name = "bearer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Profile profile, @Valid @RequestBody PasswordChange input,
                               HttpServletRequest req, HttpServletResponse res) {
        auth.changePassword(profile.id(), input);
        docsCookie("", Duration.ZERO, req, res);
    }

    private TokensResponse withDocsCookie(TokensResponse result, HttpServletRequest req, HttpServletResponse res) {
        if (result.user().role() == Role.ADMIN && !result.user().passwordChangeRequired()) {
            docsCookie(result.accessToken(), bureau.backend.security.Tokens.ACCESS_LIFETIME, req, res);
        } else {
            docsCookie("", Duration.ZERO, req, res);
        }
        return result;
    }

    private void docsCookie(String value, Duration lifetime, HttpServletRequest req, HttpServletResponse res) {
        res.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(JwtFilter.DOCS_COOKIE, value)
                .httpOnly(true).sameSite("Strict").secure(req.isSecure()).path("/").maxAge(lifetime).build().toString());
    }
}
