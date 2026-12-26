package com.Mini_OTA.rebuild.error;

import com.Mini_OTA.rebuild.error.exception.AppException;
import com.Mini_OTA.rebuild.error.exception.TooManyRequestException;
import com.Mini_OTA.rebuild.error.exception.UnauthorizedException;
import com.Mini_OTA.rebuild.domain.response.RestResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestCookieException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLSyntaxErrorException;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class Global_exception {
    private static final Logger log = LoggerFactory.getLogger(Global_exception.class);

    @ExceptionHandler(AppException.class)
    public ResponseEntity<RestResponse<Object>> handleAppException(AppException ex){
        RestResponse<Object> res = new RestResponse<>();
        res.setStatuscode(ex.getStatus().value());
        if (ex instanceof UnauthorizedException unauthorized) {
            res.setError(unauthorized.getCode());
            res.setMessage(unauthorized.getMessage());
        } else {
            res.setError(errorValue(ex));
            res.setMessage(ex.getResponseMessage());
        }
        if (ex instanceof TooManyRequestException tooMany) {
            res.setData(Map.of("retryAfter", tooMany.getRetryAfter()));
        }
        return ResponseEntity.status(ex.getStatus()).body(res);
    }
    private static Object errorValue(AppException ex){
        List<String> errors = ex.getErrors();
        if (errors == null || (errors.isEmpty() && !ex.isAlwaysArray())) {
            return ex.getMessage();
        }
        return ex.isAlwaysArray() || errors.size() > 1 ? errors : errors.get(0);
    }
    @ExceptionHandler(value = {AuthorizationDeniedException.class})
    public ResponseEntity<RestResponse<Object>> access_denied(AuthorizationDeniedException ExceptMessage){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated()) {
            RestResponse<Object> res = new RestResponse<Object>();
            res.setStatuscode(HttpStatus.UNAUTHORIZED.value());
            res.setMessage("Token incorrect");
            res.setError("Full authentication is required to access this resource");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                    .body(res);
        }
        String messages = ExceptMessage.getMessage();
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError(messages);
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.FORBIDDEN.value());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(res);
    }
    @ExceptionHandler(value = {DataIntegrityViolationException.class})
    public ResponseEntity<RestResponse<Object>> data_violation(DataIntegrityViolationException ExceptMessage){
        String messages = ExceptMessage.getMessage();
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError(messages);
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.INTERNAL_SERVER_ERROR .value());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(res);
    }
    @ExceptionHandler(SQLSyntaxErrorException.class)
    public ResponseEntity<RestResponse<Object>> sql_syntax_error(SQLSyntaxErrorException ex){
        log.error("SQL syntax error: {}", ex.getMessage(), ex);
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError("No data");
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.INTERNAL_SERVER_ERROR.value());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(res);
    }
    @ExceptionHandler(value={HttpMessageNotReadableException.class,
            NoResourceFoundException.class, MissingRequestCookieException.class, BadJwtException.class,
            HttpClientErrorException.BadRequest.class, RestClientResponseException.class, InvalidDataAccessApiUsageException.class})
    public ResponseEntity<RestResponse<Object>> handleIDexception(Exception ExceptMessage) {
        String messages = ExceptMessage.getMessage();
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError(messages);
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.BAD_REQUEST.value());

        return ResponseEntity.badRequest().body(res);
    }
    @ExceptionHandler({MethodArgumentNotValidException.class})
    public ResponseEntity<RestResponse<Object>> email_blank(MethodArgumentNotValidException ex){
        BindingResult result =ex.getBindingResult();
        final List<FieldError> fieldErrors=result.getFieldErrors();
        List<String> errors=fieldErrors.stream().map(Global_exception::fieldErrorMessage).toList();
        RestResponse<Object> res= new RestResponse<Object>();
        res.setError(errors.size() >1 ? errors:errors.get(0));
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.BAD_REQUEST.value());
        return ResponseEntity.badRequest().body(res);
    }
    @ExceptionHandler({BindException.class})
    public ResponseEntity<RestResponse<Object>> bind_exception(BindException ex){
        List<String> errors=ex.getBindingResult().getAllErrors().stream()
                .map(t -> t instanceof FieldError fe ? fieldErrorMessage(fe) : t.getDefaultMessage())
                .toList();
        RestResponse<Object> res= new RestResponse<Object>();
        res.setError(errors.isEmpty() ? "Invalid request parameters" : errors.size() >1 ? errors:errors.get(0));
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.BAD_REQUEST.value());
        return ResponseEntity.badRequest().body(res);
    }
    @ExceptionHandler({MethodArgumentTypeMismatchException.class})
    public ResponseEntity<RestResponse<Object>> type_mismatch(MethodArgumentTypeMismatchException ex){
        RestResponse<Object> res= new RestResponse<Object>();
        res.setError(typeMismatchMessage(ex.getName(), ex.getRequiredType()));
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.BAD_REQUEST.value());
        return ResponseEntity.badRequest().body(res);
    }
    private static String fieldErrorMessage(FieldError fe){
        if (fe.isBindingFailure() && fe.contains(TypeMismatchException.class)) {
            return typeMismatchMessage(fe.getField(), fe.unwrap(TypeMismatchException.class).getRequiredType());
        }
        if (fe.isBindingFailure()) {
            return fe.getField() + " has an invalid value";
        }
        return fe.getDefaultMessage();
    }
    private static String typeMismatchMessage(String field, Class<?> requiredType){
        if (requiredType != null && (Number.class.isAssignableFrom(requiredType)
                || (requiredType.isPrimitive() && requiredType != boolean.class && requiredType != char.class))) {
            return field + " must be a number";
        }
        return field + " has an invalid value";
    }
}
