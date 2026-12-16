package authenticate.service;

import authenticate.dto.request.ChangePasswordRequest;
import authenticate.dto.response.AuthResponse;
import authenticate.entity.Account;
import authenticate.entity.RefreshToken;
import authenticate.entity.Role;
import authenticate.enums.Status;
import authenticate.exception.AppException;
import authenticate.exception.ErrorCode;
import authenticate.repository.InvalidatedTokenRepository;
import authenticate.repository.RefreshTokenRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceChangePasswordTest {

    private static final String TEST_JWT_KEY =
            "6bb97f6aa2d6b1e5a0596bb10325703b535de4093d4ff67b62e8c5deca3b35f7";

    @Mock
    AccountService accountService;
    @Mock
    InvalidatedTokenRepository invalidatedTokenRepository;
    @Mock
    RefreshTokenRepository refreshTokenRepository;
    @Mock
    RefreshTokenService refreshTokenService;

    PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @InjectMocks
    AuthService authService;

    private Account activeAccount;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                accountService,
                invalidatedTokenRepository,
                refreshTokenRepository,
                passwordEncoder,
                refreshTokenService
        );
        ReflectionTestUtils.setField(authService, "key", TEST_JWT_KEY);

        activeAccount = Account.builder()
                .id("acc-123")
                .username("hocvien01")
                .password(passwordEncoder.encode("oldSecret123"))
                .status(Status.ACTIVE.name())
                .roles(Set.of(Role.builder().id(1).name("USER").build()))
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateWithJwt(String accountId, String username) {
        Jwt jwt = Jwt.withTokenValue("mock-token")
                .header("alg", "HS512")
                .subject(username)
                .claim("accountId", accountId)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900))
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, AuthorityUtils.createAuthorityList("ROLE_USER"))
        );
    }

    @Test
    void changePassword_succeedsWithJwtAndRevokesPreviousRefreshTokens() {
        authenticateWithJwt("acc-123", "hocvien01");
        when(accountService.getAccountById("acc-123")).thenReturn(activeAccount);
        when(accountService.updatePassword(eq(activeAccount), anyString()))
                .thenAnswer(invocation -> {
                    activeAccount.setPassword(invocation.getArgument(1));
                    return activeAccount;
                });

        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .oldPassword("oldSecret123")
                .newPassword("newSecret456")
                .confirmPassword("newSecret456")
                .build();

        AuthResponse response = authService.changePassword(request);

        assertTrue(response.isAuthenticated());
        assertNotNull(response.getAccessToken());
        assertNotNull(response.getRefreshToken());
        assertTrue(passwordEncoder.matches("newSecret456", activeAccount.getPassword()));
        verify(refreshTokenService).revokeAllByAccountId("acc-123");
        verify(refreshTokenService).save(any(RefreshToken.class));
    }

    @Test
    void changePassword_fallsBackToUsernameWhenNoJwtClaim() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "hocvien01",
                        "ignored",
                        AuthorityUtils.createAuthorityList("ROLE_USER")
                )
        );
        when(accountService.getAccountByUsername("hocvien01")).thenReturn(activeAccount);

        ChangePasswordRequest request = ChangePasswordRequest.builder()
                .oldPassword("oldSecret123")
                .newPassword("newSecret789")
                .build();

        AuthResponse response = authService.changePassword(request);

        assertTrue(response.isAuthenticated());
        verify(accountService).updatePassword(eq(activeAccount), argThat(
                encoded -> passwordEncoder.matches("newSecret789", encoded)
        ));
        verify(refreshTokenService).revokeAllByAccountId("acc-123");
    }

    @Test
    void changePassword_throwsUnauthenticatedWhenMissingOrAnonymous() {
        SecurityContextHolder.clearContext();
        AppException missingAuthEx = assertThrows(
                AppException.class,
                () -> authService.changePassword(ChangePasswordRequest.builder()
                        .oldPassword("oldSecret123")
                        .newPassword("newSecret456")
                        .build())
        );
        assertEquals(ErrorCode.UNAUTHENTICATED, missingAuthEx.getErrorCode());

        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken(
                        "anonKey",
                        "anonymousUser",
                        AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")
                )
        );
        AppException anonAuthEx = assertThrows(
                AppException.class,
                () -> authService.changePassword(ChangePasswordRequest.builder()
                        .oldPassword("oldSecret123")
                        .newPassword("newSecret456")
                        .build())
        );
        assertEquals(ErrorCode.UNAUTHENTICATED, anonAuthEx.getErrorCode());
    }

    @Test
    void changePassword_throwsLockedWhenAccountLocked() {
        activeAccount.setStatus(Status.LOCKED.name());
        authenticateWithJwt("acc-123", "hocvien01");
        when(accountService.getAccountById("acc-123")).thenReturn(activeAccount);

        AppException ex = assertThrows(
                AppException.class,
                () -> authService.changePassword(ChangePasswordRequest.builder()
                        .oldPassword("oldSecret123")
                        .newPassword("newSecret456")
                        .build())
        );

        assertEquals(ErrorCode.LOCKED, ex.getErrorCode());
        verify(accountService, never()).updatePassword(any(), any());
    }

    @Test
    void changePassword_throwsWhenValidationFails() {
        authenticateWithJwt("acc-123", "hocvien01");
        when(accountService.getAccountById("acc-123")).thenReturn(activeAccount);

        AppException emptyOld = assertThrows(
                AppException.class,
                () -> authService.changePassword(ChangePasswordRequest.builder()
                        .oldPassword("")
                        .newPassword("newSecret456")
                        .build())
        );
        assertEquals(ErrorCode.EMPTY_OLD_PASSWORD, emptyOld.getErrorCode());

        AppException shortNew = assertThrows(
                AppException.class,
                () -> authService.changePassword(ChangePasswordRequest.builder()
                        .oldPassword("oldSecret123")
                        .newPassword("12345")
                        .build())
        );
        assertEquals(ErrorCode.INVALID_NEW_PASSWORD, shortNew.getErrorCode());

        AppException mismatch = assertThrows(
                AppException.class,
                () -> authService.changePassword(ChangePasswordRequest.builder()
                        .oldPassword("oldSecret123")
                        .newPassword("newSecret456")
                        .confirmPassword("otherSecret")
                        .build())
        );
        assertEquals(ErrorCode.PASSWORD_CONFIRMATION_MISMATCH, mismatch.getErrorCode());
    }

    @Test
    void changePassword_throwsWhenOldPasswordIncorrectOrNewMatchesOld() {
        authenticateWithJwt("acc-123", "hocvien01");
        when(accountService.getAccountById("acc-123")).thenReturn(activeAccount);

        AppException wrongOld = assertThrows(
                AppException.class,
                () -> authService.changePassword(ChangePasswordRequest.builder()
                        .oldPassword("wrongOldPassword")
                        .newPassword("newSecret456")
                        .confirmPassword("newSecret456")
                        .build())
        );
        assertEquals(ErrorCode.INVALID_OLD_PASSWORD, wrongOld.getErrorCode());

        AppException unchanged = assertThrows(
                AppException.class,
                () -> authService.changePassword(ChangePasswordRequest.builder()
                        .oldPassword("oldSecret123")
                        .newPassword("oldSecret123")
                        .confirmPassword("oldSecret123")
                        .build())
        );
        assertEquals(ErrorCode.PASSWORD_UNCHANGED, unchanged.getErrorCode());

        verify(accountService, never()).updatePassword(any(), any());
        verify(refreshTokenService, never()).revokeAllByAccountId(any());
    }
}
