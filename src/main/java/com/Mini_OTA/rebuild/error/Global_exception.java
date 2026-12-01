package com.Mini_OTA.rebuild.error;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.response.RestResponse;
import org.aspectj.weaver.ast.Not;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestCookieException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class Global_exception {
    @ExceptionHandler(value = {ExceptionMessageArrayList.class})
    public ResponseEntity<RestResponse<Object>> handleIDexception(ExceptionMessageArrayList ExceptMessage){
        RestResponse<Object> res=new RestResponse<>();
        res.setError(ExceptMessage.isAlwaysArray() || ExceptMessage.getErrors().size() >1 ? ExceptMessage.getErrors():ExceptMessage.getErrors().get(0));
        res.setMessage("Call API success");
        res.setStatuscode(HttpStatus.BAD_REQUEST.value());
        return ResponseEntity.badRequest().body(res);
    }
    @ExceptionHandler(value = {Confict.class})
    public ResponseEntity<RestResponse<Object>> conflict(Confict ExceptMessage){
        RestResponse<Object> res=new RestResponse<>();
        res.setError(ExceptMessage.getErrors().size() >1 ? ExceptMessage.getErrors():ExceptMessage.getErrors().get(0));
        res.setMessage("Call API success");
        res.setStatuscode(HttpStatus.CONFLICT.value());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(res);
    }
    @ExceptionHandler(value = {NotFound.class})
    public ResponseEntity<RestResponse<Object>> conflict(NotFound ExceptMessage){
        RestResponse<Object> res=new RestResponse<>();
        res.setError(ExceptMessage.getErrors().size() >1 ? ExceptMessage.getErrors():ExceptMessage.getErrors().get(0));
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.NOT_FOUND.value());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(res);
    }
    @ExceptionHandler(value = {Forbidden.class})
    public ResponseEntity<RestResponse<Object>> forbidden(Forbidden ExceptMessage){
        String messages = ExceptMessage.getMessage();
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError(messages);
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.FORBIDDEN.value());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(res);
    }
    @ExceptionHandler(value = {Gone.class})
    public ResponseEntity<RestResponse<Object>> gone(Gone ExceptMessage){
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError(ExceptMessage.getMessage());
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.GONE.value());
        return ResponseEntity.status(HttpStatus.GONE).body(res);
    }
    @ExceptionHandler(value = {UnprocessableEntity.class})
    public ResponseEntity<RestResponse<Object>> unprocessableEntity(UnprocessableEntity ExceptMessage){
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError(ExceptMessage.getMessage());
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.UNPROCESSABLE_ENTITY.value());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(res);
    }
    @ExceptionHandler(value = {ServiceUnavailable.class})
    public ResponseEntity<RestResponse<Object>> serviceUnavailable(ServiceUnavailable ExceptMessage){
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError(ExceptMessage.getMessage());
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.SERVICE_UNAVAILABLE.value());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(res);
    }
    @ExceptionHandler(value = {TooManyRequest.class})
    public ResponseEntity<RestResponse<Object>> too_many_request(TooManyRequest ExceptMessage){
        String messages = ExceptMessage.getMessage();
        RestResponse<Object> res = new RestResponse<Object>();
        res.setError(messages);
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.TOO_MANY_REQUESTS.value());
        res.setData(Map.of("retryAfter", ExceptMessage.getRetryAfter()));
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(res);
    }
    @ExceptionHandler(value = {AuthorizationDeniedException.class})
    public ResponseEntity<RestResponse<Object>> access_denied(AuthorizationDeniedException ExceptMessage){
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
    @ExceptionHandler(value={ExceptMessage.class, HttpMessageNotReadableException.class,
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
        List<String> errors=fieldErrors.stream().map(t -> t.getDefaultMessage()).toList();
        RestResponse<Object> res= new RestResponse<Object>();
        res.setError(errors.size() >1 ? errors:errors.get(0));
        res.setMessage("Call API failed");
        res.setStatuscode(HttpStatus.BAD_REQUEST.value());
        return ResponseEntity.badRequest().body(res);
    }
//    @ExceptionHandler({DataIntegrityViolationException.class})
//    public ResponseEntity<RestResponse<Object>> onetoone(){
//        RestResponse<Object> res = new RestResponse<Object>();
//        res.setError("This room is only has a discount");
//        res.setMessage("Call API failed");
//        res.setStatuscode(HttpStatus.BAD_REQUEST.value());
//        return ResponseEntity.badRequest().body(res);
//    }
}
