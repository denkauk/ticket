package bi.lv.pv.configuration;

import bi.lv.pv.service.RequestLogService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class ApiRequestLogger extends OncePerRequestFilter {

    @Autowired
    private RequestLogService requestLogService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        var uri = request.getRequestURI();
        return !uri.startsWith("/api");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        var uri = request.getRequestURI();
        if (uri.startsWith("/api/addTicket") || uri.startsWith("/api/routeStations") || uri.startsWith("/api/routeTickets")
                || uri.startsWith("/api/ticketValidation") || uri.startsWith("/api/externalTicketValidation")
                || uri.startsWith("/api/addTicketValidation") || uri.startsWith("/api/routetrain")) {
            var startTime = System.currentTimeMillis();
            var reqInfo = new StringBuilder()
                    .append("[")
                    .append(startTime % 10000)  // request ID
                    .append("] ")
                    .append(request.getMethod())
                    .append(" ")
                    .append(request.getRequestURL());

            if (request.getQueryString() != null) {
                reqInfo.append("?")
                        .append(request.getQueryString());
            }

            if (request.getAuthType() != null) {
                reqInfo.append(", authType=")
                        .append(request.getAuthType());
            }

            if (request.getUserPrincipal() != null) {
                reqInfo.append(", principalName=")
                        .append(request.getUserPrincipal().getName());
            }
            var requestString = new StringBuilder()
                    .append("=> ")
                    .append(reqInfo);

            var wrappedRequest = new ContentCachingRequestWrapper(request);
            var wrappedResponse = new ContentCachingResponseWrapper(response);
            filterChain.doFilter(wrappedRequest, wrappedResponse);

            var requestBody = getContentAsString(wrappedRequest.getContentAsByteArray());
            if (!requestBody.isEmpty()) {
                requestString.append("; Request body: ")
                        .append(requestBody);
            }
            logger.debug(requestString);

            var duration = System.currentTimeMillis() - startTime;
            var buf = wrappedResponse.getContentAsByteArray();
            var responseString = new StringBuilder()
                    .append("<= ")
                    .append(reqInfo)
                    .append(" returned status=")
                    .append(response.getStatus())
                    .append(" in ")
                    .append(duration)
                    .append("ms; Response body: ")
                    .append(getContentAsString(buf));
            logger.debug(responseString);

            wrappedResponse.copyBodyToResponse();
        } else if (uri.startsWith("/api/addPhysicalTicket") || uri.startsWith("/api/addWhitelist") || uri.startsWith("/api/trip-registration")) {
            var object = "";
            if (uri.startsWith("/api/addPhysicalTicket")) {
                object = "physical_tickets";
            } else if (uri.startsWith("/api/addWhitelist")) {
                object = "cards";
            } else if (uri.startsWith("/api/trip-registration")) {
                object = "trips";
            }

            var wrappedRequest = new ContentCachingRequestWrapper(request);
            var wrappedResponse = new ContentCachingResponseWrapper(response);
            filterChain.doFilter(wrappedRequest, wrappedResponse);

            var requestBody = getContentAsString(wrappedRequest.getContentAsByteArray());
            var responseBody = getContentAsString(wrappedResponse.getContentAsByteArray());

            requestLogService.save(object, requestBody, responseBody);

            wrappedResponse.copyBodyToResponse();
        } else {
            filterChain.doFilter(request, response);
        }
    }

    private String getContentAsString(byte[] buf) {
        if (buf == null || buf.length == 0) {
            return "";
        }
        return new String(buf, StandardCharsets.UTF_8);
    }

}