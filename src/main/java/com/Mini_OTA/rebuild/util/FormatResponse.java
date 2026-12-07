package com.Mini_OTA.rebuild.util;

import com.Mini_OTA.rebuild.domain.response.RestResponse;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import org.jspecify.annotations.Nullable;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@ControllerAdvice
public class FormatResponse implements ResponseBodyAdvice {
    @Override
    public boolean supports(MethodParameter returnType, Class converterType) {

        return true;
    }


    @Override
    public  Object beforeBodyWrite(@Nullable Object body,
                                   MethodParameter returnType,
                                   MediaType selectedContentType,
                                   Class selectedConverterType,
                                   ServerHttpRequest request,
                                   ServerHttpResponse response) {
        ServletServerHttpResponse servlet= (ServletServerHttpResponse) response;
        // int status = res.getServletResponse();
        RestResponse<Object> res=new RestResponse<Object>();
        int status= servlet.getServletResponse().getStatus();
        //get annotation method
        ApiMessage apiMessage=returnType.getMethodAnnotation(ApiMessage.class);

        if (body instanceof String || body instanceof Resource) {
            return body;
        }
        // springdoc's OpenAPI JSON (/v3/api-docs, served as byte[]) must stay unwrapped for Swagger UI / Postman import.
        if (request.getURI().getPath().startsWith("/v3/api-docs")) {
            return body;
        }

        if (status>=400)
        {
            return body;
        }
        else {
            res.setStatuscode(status);
            res.setMessage(apiMessage!= null ? apiMessage.value():"Call Api success");
            res.setData(body);
        }


        return res;

    }
}
