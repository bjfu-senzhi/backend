package edu.bjfu.senzhi.backend.module.org.service;

import edu.bjfu.senzhi.backend.common.security.LoginUser;

/** M7 权限范围计算服务。所有 M7 写接口均在服务端调用本服务复核。 */
public interface OrgAccessService {
    OrgAccessScope resolve(LoginUser user);

    OrgAccessScope requireCurrent();
}
