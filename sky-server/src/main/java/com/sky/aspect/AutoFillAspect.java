package com.sky.aspect;

import com.sky.annotation.AutoFill;
import com.sky.constant.AutoFillConstant;
import com.sky.context.BaseContext;
import com.sky.enumeration.OperationType;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

/**
 * 自定义切面，实现公共字段（创建时间、创建人、更新时间、修改人）自动填充
 */
@Slf4j
@Aspect
@Component
public class AutoFillAspect {

    /**
     * 切入点：拦截 com.sky.mapper 包下所有带有 @AutoFill 注解的方法
     */
    @Pointcut("execution(* com.sky.mapper.*.*(..)) && @annotation(com.sky.annotation.AutoFill)")
    public void autoFillPointCut() {
    }

    /**
     * 前置通知：在目标方法执行前，为实体对象的公共字段赋值
     *
     * @param joinPoint 连接点
     */
    @Before("autoFillPointCut()")
    public void autoFill(JoinPoint joinPoint) {
        log.info("开始进行公共字段自动填充...");

        // 获取目标方法上的 @AutoFill 注解，得到当前数据库操作类型
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        AutoFill autoFill = signature.getMethod().getAnnotation(AutoFill.class);
        OperationType operationType = autoFill.value();

        // 获取目标方法的参数，约定第一个参数为需要进行公共字段填充的实体对象
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0 || args[0] == null) {
            return;
        }
        Object entity = args[0];

        // 准备公共字段的赋值
        LocalDateTime now = LocalDateTime.now();
        Long currentId = BaseContext.getCurrentId();

        // 插入操作需要填充创建时间和创建人
        if (operationType == OperationType.INSERT) {
            fillField(entity, AutoFillConstant.SET_CREATE_TIME, LocalDateTime.class, now);
            fillField(entity, AutoFillConstant.SET_CREATE_USER, Long.class, currentId);
        }

        // 插入和更新操作都需要填充更新时间和修改人
        fillField(entity, AutoFillConstant.SET_UPDATE_TIME, LocalDateTime.class, now);
        fillField(entity, AutoFillConstant.SET_UPDATE_USER, Long.class, currentId);
    }

    /**
     * 通过反射调用实体对象的 setter 方法完成字段赋值
     *
     * @param entity     实体对象
     * @param methodName setter 方法名
     * @param paramType  参数类型
     * @param value      要赋的值
     */
    private void fillField(Object entity, String methodName, Class<?> paramType, Object value) {
        try {
            Method method = entity.getClass().getDeclaredMethod(methodName, paramType);
            method.invoke(entity, value);
        } catch (Exception e) {
            log.error("公共字段自动填充失败，方法：{}", methodName, e);
            throw new RuntimeException("公共字段自动填充失败", e);
        }
    }
}
