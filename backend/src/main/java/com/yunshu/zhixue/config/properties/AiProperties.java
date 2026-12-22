package com.yunshu.zhixue.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 大模型接入配置（app.ai.*）：OpenAI 兼容协议，密钥仅保存在服务端。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    /** 大模型 API Base URL（OpenAI 兼容）。 */
    private String baseUrl = "";

    /** API Key（仅服务端使用，绝不返回前端）。 */
    private String apiKey = "";

    /** 模型名称。 */
    private String model = "";

    /** 连接超时（毫秒）。 */
    private int connectTimeoutMs = 3000;

    /** 单次请求读取超时（毫秒）。 */
    private int readTimeoutMs = 30000;

    /** 失败重试次数（不含首次）。 */
    private int maxRetries = 1;
}
