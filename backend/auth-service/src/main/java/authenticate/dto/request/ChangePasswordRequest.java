package authenticate.dto.request;

import lombok.*;
import lombok.experimental.FieldDefaults;

/**
 * Yêu cầu đổi mật khẩu cho tài khoản đang đăng nhập.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ChangePasswordRequest {
    String oldPassword;
    String newPassword;
    String confirmPassword;
}
