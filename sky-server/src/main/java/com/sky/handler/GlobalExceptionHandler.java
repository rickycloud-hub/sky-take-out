package com.sky.handler;

import com.sky.constant.MessageConstant;
import com.sky.exception.BaseException;
import com.sky.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 全局异常处理器，处理项目中抛出的业务异常
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 捕获业务异常
     * @param ex
     * @return
     */
    @ExceptionHandler
    public Result exceptionHandler(BaseException ex){
        log.error("异常信息：{}", ex.getMessage());
        return Result.error(ex.getMessage());
    }

    /**
     * 捕获唯一键冲突异常（如新增员工时用户名重复）
     * @param ex
     * @return
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result duplicateKeyExceptionHandler(DuplicateKeyException ex){
        String message = ex.getMostSpecificCause().getMessage();
        log.error("唯一键冲突异常：{}", message);
        if (message != null && message.contains("Duplicate entry")) {
            Matcher matcher = Pattern.compile("Duplicate entry '(.*?)' for key").matcher(message);
            if (matcher.find()) {
                String value = matcher.group(1);
                if (message.contains("idx_username")) {
                    return Result.error("用户名 " + value + " " + MessageConstant.ALREADY_EXISTS);
                }
                return Result.error(value + " " + MessageConstant.ALREADY_EXISTS);
            }
        }
        return Result.error(MessageConstant.UNKNOWN_ERROR);
    }

}
