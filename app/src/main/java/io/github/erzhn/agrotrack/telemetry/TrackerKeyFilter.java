package io.github.erzhn.agrotrack.telemetry;

import java.io.IOException;

import io.github.erzhn.agrotrack.fleet.TrackerAuthenticator;
import io.github.erzhn.agrotrack.fleet.TrackerView;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.transaction.TransactionException;
import org.springframework.web.filter.OncePerRequestFilter;

/** Узнаёт трекер по заголовку X-Tracker-Key. Без верного ключа запрос остаётся анонимным и получает 401. */
class TrackerKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Tracker-Key";

    private final TrackerAuthenticator authenticator;

    TrackerKeyFilter(TrackerAuthenticator authenticator) {
        this.authenticator = authenticator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            authenticator.authenticate(request.getHeader(HEADER)).ifPresent(TrackerKeyFilter::remember);
        } catch (DataAccessException | TransactionException e) {
            // База не отвечает. 401 здесь был бы ошибкой: трекер решил бы, что ключ отозван, и выбросил точки.
            logger.warn("Ключ трекера не проверен: база недоступна", e);
            response.setHeader(HttpHeaders.RETRY_AFTER, "10");
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            return;
        }
        chain.doFilter(request, response);
    }

    private static void remember(TrackerView tracker) {
        Authentication authentication = new PreAuthenticatedAuthenticationToken(tracker, null,
                AuthorityUtils.createAuthorityList("ROLE_TRACKER"));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }
}
