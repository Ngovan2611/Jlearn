package authenticate.controller;

import authenticate.dto.request.ChangePasswordRequest;
import authenticate.dto.response.AuthResponse;
import authenticate.exception.AppException;
import authenticate.exception.ErrorCode;
import authenticate.exception.GlobalExceptionHandler;
import authenticate.service.AuthService;
import authenticate.service.LogoutService;
import authenticate.service.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerChangePasswordTest {

    private MockMvc mockMvc;

    @Mock
    AuthService authService;
    @Mock
    LogoutService logoutService;
    @Mock
    RefreshTokenService refreshTokenService;

    @InjectMocks
    AuthController authController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void changePassword_returns200AndSetsRefreshedCookies() throws Exception {
        when(authService.changePassword(any(ChangePasswordRequest.class)))
                .thenReturn(AuthResponse.builder()
                        .accessToken("new-access-jwt")
                        .refreshToken("new-refresh-jwt")
                        .authenticated(true)
                        .build());

        mockMvc.perform(put("/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "oldPassword": "oldPassword123",
                                  "newPassword": "newPassword456",
                                  "confirmPassword": "newPassword456"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("Đổi mật khẩu thành công!"))
                .andExpect(cookie().value("accessToken", "new-access-jwt"))
                .andExpect(cookie().httpOnly("accessToken", true))
                .andExpect(cookie().value("refreshToken", "new-refresh-jwt"))
                .andExpect(cookie().httpOnly("refreshToken", true));
    }

    @Test
    void changePassword_returns400JsonErrorWhenOldPasswordWrong() throws Exception {
        when(authService.changePassword(any(ChangePasswordRequest.class)))
                .thenThrow(new AppException(ErrorCode.INVALID_OLD_PASSWORD));

        mockMvc.perform(put("/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "oldPassword": "wrong",
                                  "newPassword": "newPassword456",
                                  "confirmPassword": "newPassword456"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_OLD_PASSWORD.getCode()))
                .andExpect(jsonPath("$.message").value(ErrorCode.INVALID_OLD_PASSWORD.getMessage()));
    }
}
