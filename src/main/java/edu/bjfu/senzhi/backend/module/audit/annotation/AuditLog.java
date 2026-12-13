package edu.bjfu.senzhi.backend.module.audit.annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 在需要记录的公开业务方法上使用。禁止把用户输入拼进注解。 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditLog {
    String bizType();
    String operation();
    String role() default "";
    // 对象ID在参数列表中的下标；-1表示不从参数读取。
    int idArg() default -1;
    // 仅用于返回 Long ID 或 Map 中 id 的新增操作。
    boolean resultId() default false;
    int sourceOrgArg() default -1;
    int targetOrgArg() default -1;
    // 多角色场景可传入服务端确定的 RoleCode 参数下标。
    int roleArg() default -1;
}
