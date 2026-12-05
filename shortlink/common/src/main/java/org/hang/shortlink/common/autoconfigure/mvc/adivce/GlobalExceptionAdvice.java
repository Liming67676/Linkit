package org.hang.shortlink.common.autoconfigure.mvc.adivce;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.hang.shortlink.common.enums.BaseErrorCode;
import org.hang.shortlink.common.exception.AbstractException;
import org.hang.shortlink.common.exception.ClientException;
import org.hang.shortlink.common.exception.RemoteException;
import org.hang.shortlink.common.exception.ServiceException;
import org.hang.shortlink.common.pojo.Result;
import org.hang.shortlink.common.utils.UserContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.HandlerMethod;

import java.util.Optional;

/**
 * 全局异常处理器
 *
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionAdvice {

    /**
     * 拦截参数验证异常
     */
    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> validExceptionHandler(HttpServletRequest request, MethodArgumentNotValidException e) {
        BindingResult bindingResult = e.getBindingResult();
        FieldError firstFieldError = CollectionUtil.getFirst(bindingResult.getFieldErrors());
        String exceptionStr = Optional.ofNullable(firstFieldError)
                .map(FieldError::getDefaultMessage)
                .orElse(StrUtil.EMPTY);
        String field = Optional.ofNullable(firstFieldError).map(FieldError::getField).orElse(StrUtil.EMPTY);
        Object rejectedValue = Optional.ofNullable(firstFieldError).map(FieldError::getRejectedValue).orElse(null);
        log.warn("validation failed method={}, path={}, query={}, user={}, controller={}, field={}, rejectedValue={}, message={}",
                request.getMethod(), request.getRequestURI(), maskQuery(request.getQueryString()),
                getUser(), getControllerMethod(e.getParameter().getExecutable()), field,
                maskValue(field, rejectedValue), exceptionStr, e);
        return ResponseEntity.badRequest()
                .body(Result.failure(BaseErrorCode.CLIENT_ERROR.code(), exceptionStr));
    }

    /**
     * 拦截应用内抛出的异常
     */
    @ExceptionHandler(value = {AbstractException.class})
    public ResponseEntity<Result<Void>> abstractException(HttpServletRequest request, AbstractException e) {
        if (e.getCause() == null) {
            log.warn("business exception method={}, path={}, query={}, user={}, code={}, message={}, exceptionType={}",
                    request.getMethod(), request.getRequestURI(), maskQuery(request.getQueryString()),
                    getUser(), e.getErrorCode(), e.getErrorMessage(), e.getClass().getName());
        } else {
            log.error("business exception method={}, path={}, query={}, user={}, code={}, message={}, exceptionType={}",
                    request.getMethod(), request.getRequestURI(), maskQuery(request.getQueryString()),
                    getUser(), e.getErrorCode(), e.getErrorMessage(), e.getClass().getName(), e);
        }
        return ResponseEntity.status(resolveStatus(e)).body(Result.failure(e));
    }

    /**
     * 拦截未捕获异常
     */
    @ExceptionHandler(value = Throwable.class)
    public ResponseEntity<Result<Void>> defaultErrorHandler(HttpServletRequest request,Throwable throwable) {
        log.error("system exception method={}, url={}, user={}, exceptionType={}",
                request.getMethod(), getUrl(request), getUser(), throwable.getClass().getName(), throwable);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Result.failure());
    }

    @ExceptionHandler(value = {BindException.class, ConstraintViolationException.class,
            MissingServletRequestParameterException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<Result<Void>> badRequestException(HttpServletRequest request, Exception e) {
        String message = resolveBadRequestMessage(e);
        log.warn("bad request method={}, path={}, query={}, user={}, message={}",
                request.getMethod(), request.getRequestURI(), maskQuery(request.getQueryString()),
                getUser(), message);
        return ResponseEntity.badRequest()
                .body(Result.failure(BaseErrorCode.CLIENT_ERROR.code(), message));
    }

    private HttpStatus resolveStatus(AbstractException e) {
        if (e instanceof ClientException) {
            return HttpStatus.BAD_REQUEST;
        }
        if (e instanceof RemoteException) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        if (e instanceof ServiceException) {
            return e.getCause() == null ? HttpStatus.BAD_REQUEST : HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private String resolveBadRequestMessage(Exception e) {
        if (e instanceof BindException bindException) {
            FieldError fieldError = CollectionUtil.getFirst(bindException.getBindingResult().getFieldErrors());
            return Optional.ofNullable(fieldError)
                    .map(FieldError::getDefaultMessage)
                    .orElse("请求参数不合法");
        }
        if (e instanceof ConstraintViolationException violationException) {
            return violationException.getConstraintViolations().stream()
                    .findFirst()
                    .map(violation -> violation.getMessage())
                    .orElse("请求参数不合法");
        }
        if (e instanceof MissingServletRequestParameterException missingParameterException) {
            return "缺少请求参数：" + missingParameterException.getParameterName();
        }
        if (e instanceof HttpMessageNotReadableException) {
            return "请求体格式不合法";
        }
        return "请求参数不合法";
    }



    private String getUrl(HttpServletRequest request) {
        if (StringUtils.isEmpty(request.getQueryString())) {
            return request.getRequestURL().toString();
        }
        return request.getRequestURL().toString() + "?" + maskQuery(request.getQueryString());
    }

    private String getUser() {
        String username = UserContext.getUserInfo();
        return StringUtils.hasText(username) ? username : "anonymous";
    }

    private String getControllerMethod(Object handler) {
        if (handler instanceof HandlerMethod handlerMethod) {
            return handlerMethod.getBeanType().getName() + "#" + handlerMethod.getMethod().getName();
        }
        return String.valueOf(handler);
    }

    private String maskQuery(String queryString) {
        if (!StringUtils.hasText(queryString)) {
            return "";
        }
        return queryString.replaceAll("(?i)(password|token|secret|key)=([^&]*)", "$1=******");
    }

    private Object maskValue(String field, Object value) {
        if (value == null || !StringUtils.hasText(field)) {
            return value;
        }
        if (field.toLowerCase().contains("password")
                || field.toLowerCase().contains("token")
                || field.toLowerCase().contains("secret")) {
            return "******";
        }
        return value;
    }
}
