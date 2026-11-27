package bureau.backend.dto;

import bureau.backend.domain.Role;
import bureau.backend.domain.StaffAccount;
import jakarta.validation.constraints.*;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record Login(@NotBlank @Email @Size(max=254) String email,
                        @NotBlank @Size(max=72) String password) {}
    public record Refresh(@NotBlank @Size(max=128) String refreshToken) {}
    public record PasswordChange(@NotBlank @Size(max=72) String currentPassword,
                                 @NotBlank @Size(min=4, max=72) String newPassword) {}

    public record Profile(UUID id, String email, String displayName, Role role, boolean passwordChangeRequired) {
        public static Profile from(StaffAccount user) {
            return new Profile(user.getId(), user.getEmail(), user.getDisplayName(),
                    user.getRole(), user.isTemporaryPassword());
        }
    }

    public record TokensResponse(String accessToken, String refreshToken, Profile user) {}
}
