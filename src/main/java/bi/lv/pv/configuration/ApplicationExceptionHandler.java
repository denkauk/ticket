package bi.lv.pv.configuration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApplicationExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    protected ResponseEntity<Object> handleConflict(Exception ex, WebRequest request) throws Exception {
        var headers = "";
        if (request.getHeaderNames().hasNext()) {
            var headerName = request.getHeaderNames().next();
            var headerValues = "";
            if (request.getHeaderValues(headerName) != null) {
                headerValues += String.join(", ", request.getHeaderValues(headerName));
            }
            headers += headerName + " [" + headerValues + "]\r\n";
        }

        var parameters = "";
        if (request.getParameterNames().hasNext()) {
            var parameterName = request.getParameterNames().next();
            var parameterValues = "";
            if (request.getParameterValues(parameterName) != null) {
                parameterValues += String.join(", ", request.getParameterValues(parameterName));
            }
            parameters += parameterName + " [" + parameterValues + "]\r\n";
        }

        LOGGER.error("ContextPath: {}, RemoteUser: {}, UserPrincipal: {}, Headers: {}, Parameters: {}",
                request.getContextPath(), request.getRemoteUser(),
                request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "",
                headers, parameters);
        throw new Exception(ex.getMessage(), ex);
    }

}
