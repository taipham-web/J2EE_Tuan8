package webbanhang.webbanhang.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import webbanhang.webbanhang.controller.AuthController;
import webbanhang.webbanhang.entity.Role;
import webbanhang.webbanhang.entity.User;
import webbanhang.webbanhang.service.UserService;

import java.io.IOException;
import java.util.Map;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserService userService;

    public OAuth2LoginSuccessHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        if (!(authentication instanceof OAuth2AuthenticationToken)
                || !(authentication.getPrincipal() instanceof OAuth2User oauthUser)) {
            response.sendRedirect(request.getContextPath() + "/auth/login?oauthError=1");
            return;
        }

        Map<String, Object> attributes = oauthUser.getAttributes();
        String email = asString(attributes.get("email"));
        String fullName = asString(attributes.get("name"));

        if (email == null || email.isBlank()) {
            response.sendRedirect(request.getContextPath() + "/auth/login?oauthEmailMissing=1");
            return;
        }

        User user = userService.findOrCreateOAuthUser(fullName, email);
        HttpSession session = request.getSession(true);
        session.setAttribute(AuthController.SESSION_USER_ID, user.getId());

        String roleName = user.getRole() != null ? user.getRole().getName() : Role.ROLE_USER;
        session.setAttribute(AuthController.SESSION_USER_ROLE, roleName);

        if (Role.ROLE_ADMIN.equalsIgnoreCase(roleName)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        response.sendRedirect(request.getContextPath() + "/shop?justLoggedIn=1");
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
    }
}
