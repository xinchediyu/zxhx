package com.skillroute.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * B 站接口配置（app.bilibili.*）：元数据拉取与失效检测的外部依赖参数。
 */
@Component
@ConfigurationProperties(prefix = "app.bilibili")
@Data
public class BilibiliProperties {

    /** B 站开放接口基础地址 */
    private String apiBaseUrl = "https://api.bilibili.com";
    /** 连接超时（毫秒，外部调用有限超时） */
    private long connectTimeoutMs = 3000;
    /** 读取超时（毫秒） */
    private long readTimeoutMs = 5000;
    /** 每日批量失效检测开关（@Scheduled 常态任务，false=关闭只留手动补偿） */
    private boolean recheckEnabled = true;
}
