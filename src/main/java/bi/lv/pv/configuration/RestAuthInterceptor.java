package bi.lv.pv.configuration;

import bi.lv.pv.model.RestUserAuthorization;
import bi.lv.pv.service.RestUserAuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

public class RestAuthInterceptor implements HandlerInterceptor {

    @Autowired
    private RestUserAuthorizationService restUserAuthorizationService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String HEADER_ACCOUNT_ID = "Account-ID";
        String HEADER_AUTHORIZATION = "Authorization";
        String HEADER_TOKEN = "Token";

        final String accountId = request.getHeader(HEADER_ACCOUNT_ID);
        final String authToken = request.getHeader(HEADER_AUTHORIZATION);
        final String token = request.getHeader(HEADER_TOKEN);
        Optional<RestUserAuthorization> userAuthorization = restUserAuthorizationService.getByAccountId(accountId);

        if (StringUtils.isNotBlank(token)) {
            if (userAuthorization.isEmpty() || !userAuthorization.get().getToken().equals(token)){
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }
        } else {
            if (userAuthorization.isEmpty() || !userAuthorization.get().getToken().equals(authToken)){
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }
        }

        return true;
    }
}
