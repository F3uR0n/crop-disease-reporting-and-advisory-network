package com.cdran.config;

import com.cdran.model.entity.User;
import com.cdran.model.enums.AccountStatus;
import com.cdran.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Tells a pending expert "wait for approval" instead of "wrong password".
 * The account status is shown only when the password is correct, so a stranger cannot use the
 * login page to find out which phone numbers are registered.
 */
@Component
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public LoginFailureHandler(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String reason = exception instanceof DisabledException ? disabledReason(request) : "error";
        response.sendRedirect(request.getContextPath() + "/login?" + reason);
    }

    private String disabledReason(HttpServletRequest request) {
        String phone = request.getParameter("phone");
        String password = request.getParameter("password");
        if (phone == null || password == null) {
            return "error";
        }
        User user = userRepository.findByPhone(phone.trim()).orElse(null);
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            return "error";
        }
        return user.getStatus() == AccountStatus.PENDING_APPROVAL ? "pending" : "suspended";
    }
}
