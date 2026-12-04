package edu.bjfu.senzhi.backend.common.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD}) // 规定RequireLogin可以贴在类或方法上
@Retention(RetentionPolicy.RUNTIME)     // 让 requireLogin在运行时仍然可以读取
@Documented         // 生成的api文档也显示这个标记
public @interface RequireLogin {

}