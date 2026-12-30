package com.skillroute.job;

import com.skillroute.properties.BilibiliProperties;
import com.skillroute.redis.RecheckNoticeManager;
import com.skillroute.service.AdminBilibiliVideoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * B 站视频失效检测定时任务（2026-12-28 重构：@Scheduled 从 Service 抽出，job 包专职调度）。
 * 只做调度、开关判断与通知写入，业务执行委托 service 接口（低耦合：job → service 单向依赖）。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class BilibiliRecheckJob {

    private final AdminBilibiliVideoService bilibiliVideoService;
    private final BilibiliProperties bilibiliProperties;
    private final RecheckNoticeManager recheckNoticeManager;

    /**
     * 每日批量失效检测（04 B-B2-08：定时任务每日 1 次为常态；app.bilibili.recheck-enabled 开关）。
     * 检测完写入失效通知（失效>0 写入 TTL 24h，=0 清除），管理端进入时轻提示（2026-12-28）。
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void dailyRecheck() {
        if (!bilibiliProperties.isRecheckEnabled()) {
            return;
        }
        log.info("开始每日 B 站视频失效检测（定时）");
        Map<String, Object> result = bilibiliVideoService.recheckAll(null);
        long invalid = result.get("invalid") instanceof Number n ? n.longValue() : 0L;
        recheckNoticeManager.save(invalid);
        log.info("每日失效检测完成 invalid={}，通知已{}", invalid, invalid > 0 ? "写入" : "清除");
    }
}
