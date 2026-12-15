package com.sky.context;

public class BaseContext {

    // 静态字段：类加载时 new 一次，全局唯一（所有线程共用这一个 ThreadLocal 对象）
    public static ThreadLocal<Long> threadLocal = new ThreadLocal<>();

    public static void setCurrentId(Long id) {
        threadLocal.set(id);
    }

    public static Long getCurrentId() {
        return threadLocal.get();
    }

    public static void removeCurrentId() {
        threadLocal.remove();
    }

}
