package com.yunshu.zhixue.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置（app.jwt.*）：密钥与有效期由环境变量注入，不写入代码仓库。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** HS256 签名密钥（至少 32 字节）。 */
    private String secret;

    /** Token 有效期（分钟），默认 12 小时。 */
    private long expireMinutes = 720;

    /** 签发者标识。 */
    private String issuer = "yunshu-zhixue";
}
