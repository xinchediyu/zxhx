package com.skillroute.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillroute.properties.BilibiliProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.regex.Pattern;
import com.skillroute.constant.BiliMessageConstant;
import com.skillroute.exception.ThirdPartyUnavailableException;

/**
 * B 站视频客户端（B-B2-02/08，BR-BILI-02/05）：
 * 只做元数据拉取与可达性检测传输；超时受限（BilibiliProperties），失败可识别可降级。
 */
@Component
public class BilibiliVideoClient {

    private static final Logger log = LoggerFactory.getLogger(BilibiliVideoClient.class);

    /** BV 号格式：BV + 10 位字母数字（04 B-B2-02 ≤20 且格式校验） */
    private static final Pattern BV_PATTERN = Pattern.compile("^BV[0-9A-Za-z]{10}$");

    /** 视频不存在的业务码（B 站 view 接口约定） */
    private static final long CODE_NOT_FOUND = -404L;

    private final RestClient rest;
    private final ObjectMapper objectMapper;

    public BilibiliVideoClient(BilibiliProperties properties, ObjectMapper objectMapper) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(properties.getReadTimeoutMs()));
        this.rest = RestClient.builder()
                .baseUrl(properties.getApiBaseUrl())
                .requestFactory(factory)
                .build();
        this.objectMapper = objectMapper;
    }

    /**
     * BV 号格式校验（服务端入口，先于网络调用）
     * @param bvCode BV 号
     * @return 是否合法
     */
    public static boolean isValidBvCode(String bvCode) {
        return bvCode != null && BV_PATTERN.matcher(bvCode).matches();
    }

    /**
     * 拉取视频元数据（BR-BILI-02）。
     * BV 不存在或接口异常统一 503 code=50004（不泄露内部实现细节）。
     *
     * @param bvCode BV 号
     * @return 元数据（标题/封面/时长/UP 主）
     */
    public VideoMetadata fetchMetadata(String bvCode) {
        JsonNode data = callView(bvCode);
        if (data == null) {
            throw new ThirdPartyUnavailableException(BiliMessageConstant.META_FETCH_FAILED);
        }
        return new VideoMetadata(
                data.path("bvid").asText(bvCode),
                data.path("title").asText(null),
                data.path("pic").asText(null),
                data.path("duration").isMissingNode() ? null : data.path("duration").asInt(),
                data.path("owner").path("name").asText(null));
    }

    /**
     * 可达性检测（B-B2-08 失效判定）。
     * 网络失败返回 null（不可判定，调用方跳过不改状态，避免误判失效）。
     *
     * @param bvCode BV 号
     * @return true=正常 false=已失效 null=检测失败（网络/接口异常）
     */
    public Boolean checkReachable(String bvCode) {
        try {
            JsonNode data = callView(bvCode);
            if (data == null) {
                return false;
            }
            return true;
        } catch (Exception e) {
            log.warn("B 站可达性检测失败，跳过本次判定 bvCode={} reason={}", bvCode, e.getMessage());
            return null;
        }
    }

    // ---- 内部工具 ----

    /**
     * 调用 view 接口（网络异常向外抛 50004；业务码 -404 返回 null；其余业务码视为获取失败）
     * @param bvCode BV 号
     * @return data 节点；视频不存在返回 null
     */
    private JsonNode callView(String bvCode) {
        String body;
        try {
            body = rest.get()
                    .uri("/x/web-interface/view?bvid={bv}", bvCode)
                    .retrieve()
                    .body(String.class);
        } catch (Exception e) {
            log.warn("B 站接口调用失败 bvCode={} reason={}", bvCode, e.getMessage());
            throw new ThirdPartyUnavailableException(BiliMessageConstant.META_FETCH_FAILED);
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            long code = root.path("code").asLong(0);
            if (code == CODE_NOT_FOUND) {
                return null;
            }
            if (code != 0 || root.path("data").isMissingNode()) {
                log.warn("B 站接口业务错误 bvCode={} code={}", bvCode, code);
                throw new ThirdPartyUnavailableException(BiliMessageConstant.META_FETCH_FAILED);
            }
            return root.path("data");
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            log.warn("B 站接口响应解析失败 bvCode={}", bvCode);
            throw new ThirdPartyUnavailableException(BiliMessageConstant.META_FETCH_FAILED);
        }
    }

    /**
     * 视频元数据（B 站 view 接口 data 归一化）
     *
     * @param bvCode BV 号
     * @param title 视频标题
     * @param coverUrl 封面 URL
     * @param durationSec 时长（秒）
     * @param upName UP 主名称
     */
    public record VideoMetadata(String bvCode, String title, String coverUrl,
                                Integer durationSec, String upName) {

        /** 元数据缺标题时回退手填值（BR-BILI-02 手填兜底） */
        public String titleOrDefault(String fallback) {
            return title == null || title.isBlank() ? fallback : title;
        }
    }
}
