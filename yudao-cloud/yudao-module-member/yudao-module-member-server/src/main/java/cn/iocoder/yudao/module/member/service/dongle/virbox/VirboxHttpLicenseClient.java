package cn.iocoder.yudao.module.member.service.dongle.virbox;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Virbox 云签硬件锁 OpenAPI 客户端（026）
 *
 * 接口见 specs/026-dongle-offline-license/contracts/virbox-openapi.md。
 * 密钥只用于 HMAC 签名，不写入日志。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "yudao.maxlabel.virbox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class VirboxHttpLicenseClient implements VirboxLicenseClient {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Resource
    private VirboxProperties properties;

    private volatile HttpClient httpClient;

    @Override
    public VirboxSyncResult publish(String shellNumber, LocalDateTime startTime, LocalDateTime endTime, String remark) {
        if (StrUtil.isBlank(shellNumber) || startTime == null || endTime == null) {
            return VirboxSyncResult.fail("下发许可参数不完整", false);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("shellNumber", shellNumber);
        body.put("licenseId", properties.getLicenseId());
        body.put("force", true);
        body.put("isForever", false);
        body.put("startTime", toEpochSecond(startTime));
        body.put("endTime", toEpochSecond(endTime));
        body.put("concurrent", properties.getConcurrent());
        body.put("concurrentType", properties.getConcurrentType());
        if (properties.getModules() != null && !properties.getModules().isEmpty()) {
            body.put("module", properties.getModules());
        }
        if (StrUtil.isNotBlank(remark)) {
            body.put("remark", StrUtil.maxLength(remark, 200));
        }
        CallResult result = call("/v2/sv/dlm/issueAddLicense", body);
        if (!result.success) {
            return VirboxSyncResult.fail(result.message, result.retryable);
        }
        VirboxSyncResult syncResult = VirboxSyncResult.ok(null);
        VirboxLicenseInfo info = queryLicenseInternal(shellNumber);
        if (info != null && StrUtil.isNotBlank(info.getLicGuid())) {
            syncResult.setRemoteRef(info.getLicGuid());
        }
        return syncResult;
    }

    @Override
    public VirboxSyncResult revoke(String shellNumber, String reason) {
        if (StrUtil.isBlank(shellNumber)) {
            return VirboxSyncResult.fail("锁号为空", false);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("shellNumber", shellNumber);
        body.put("licenseId", properties.getLicenseId());
        CallResult delete = call("/v2/sv/dlm/issueDeleteLicense", body);
        if (!delete.success) {
            return VirboxSyncResult.fail(delete.message, delete.retryable);
        }
        CallResult lock = switchStatus(shellNumber, "LOCK");
        if (!lock.success) {
            return VirboxSyncResult.fail("收回许可成功但锁定锁失败：" + lock.message, lock.retryable);
        }
        log.info("[revoke][锁({}) 已删除许可并锁定，原因：{}]", mask(shellNumber), StrUtil.maxLength(reason, 60));
        return VirboxSyncResult.ok(null);
    }

    @Override
    public VirboxSyncResult restore(String shellNumber, LocalDateTime startTime, LocalDateTime endTime, String remark) {
        CallResult unlock = switchStatus(shellNumber, "UNLOCK");
        if (!unlock.success) {
            return VirboxSyncResult.fail("解锁失败：" + unlock.message, unlock.retryable);
        }
        return publish(shellNumber, startTime, endTime, remark);
    }

    @Override
    public void ensureAutoUpgrade(String shellNumber) {
        if (StrUtil.isBlank(shellNumber) || !properties.isAutoUpgradeOnRegister()) {
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("shellNumber", shellNumber);
        body.put("autoUpgrade", true);
        CallResult result = call("/v2/sv/dm/autoUpgradeSwitcher", body);
        if (!result.success) {
            log.warn("[ensureAutoUpgrade][锁({}) 开启自动升级失败：{}]", mask(shellNumber), result.message);
        }
    }

    @Override
    public VirboxLicenseInfo queryLicense(String shellNumber) {
        return queryLicenseInternal(shellNumber);
    }

    private VirboxLicenseInfo queryLicenseInternal(String shellNumber) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("shellNumber", shellNumber);
        body.put("licenseId", properties.getLicenseId());
        body.put("currentPage", 1);
        body.put("pageSize", 10);
        CallResult result = call("/v2/sv/dlm/getLicenseDetail", body);
        if (!result.success || result.json == null) {
            return null;
        }
        JsonNode rows = result.json.path("data").path("rows");
        if (!rows.isArray()) {
            return null;
        }
        JsonNode latest = null;
        for (JsonNode row : rows) {
            if (row.path("status").asInt(-1) != 0) {
                continue;
            }
            if (latest == null || row.path("updateTime").asLong(0) >= latest.path("updateTime").asLong(0)) {
                latest = row;
            }
        }
        if (latest == null) {
            return null;
        }
        VirboxLicenseInfo info = new VirboxLicenseInfo();
        info.setLicGuid(text(latest, "licGuid"));
        info.setShellNumber(text(latest, "shellNumber"));
        info.setStatus(latest.path("status").isNumber() ? latest.path("status").asInt() : null);
        info.setIsForever(latest.path("isForever").isBoolean() ? latest.path("isForever").asBoolean() : null);
        info.setStartTime(fromEpochSecond(longValue(latest, "startTime")));
        info.setEndTime(fromEpochSecond(longValue(latest, "endTime")));
        info.setUpgradeStatus(latest.path("upgradeStatus").isNumber() ? latest.path("upgradeStatus").asInt() : null);
        info.setFailedMsg(text(latest, "failedMsg"));
        return info;
    }

    private CallResult switchStatus(String shellNumber, String operation) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("shellNumber", shellNumber);
        item.put("operation", operation);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", List.of(item));
        CallResult result = call("/v2/sv/dm/switchStatus", body);
        if (!result.success) {
            return result;
        }
        JsonNode items = result.json.path("data").path("items");
        if (items.isArray() && !items.isEmpty()) {
            JsonNode row = items.get(0);
            String opResult = row.path("result").asText("");
            if ("FAILED".equalsIgnoreCase(opResult)) {
                String desc = row.path("desc").asText("状态变更失败");
                return new CallResult(false, false, desc, null);
            }
        }
        return result;
    }

    private CallResult call(String path, Map<String, Object> body) {
        if (StrUtil.isBlank(properties.getAppId()) || StrUtil.isBlank(properties.getSecret())
                || properties.getLicenseId() == null) {
            return new CallResult(false, false, "Virbox OpenAPI 配置不完整（appId/secret/licenseId）", null);
        }
        String bodyStr;
        try {
            bodyStr = OBJECT_MAPPER.writeValueAsString(body);
        } catch (Exception e) {
            return new CallResult(false, false, "请求序列化失败", null);
        }
        String timestamp = String.valueOf(System.currentTimeMillis());
        String nonce = UUID.randomUUID().toString();
        String sign;
        try {
            sign = sign(timestamp, nonce, path, bodyStr, properties.getSecret());
        } catch (Exception e) {
            return new CallResult(false, false, "签名计算失败", null);
        }
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(trimTrailingSlash(properties.getBaseUrl()) + path))
                    .timeout(Duration.ofMillis(properties.getReadTimeoutMs()))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("SenseAppID", properties.getAppId())
                    .header("SenseTimestamp", timestamp)
                    .header("SenseNonce", nonce)
                    .header("SenseSign", sign)
                    .POST(HttpRequest.BodyPublishers.ofString(bodyStr, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = client().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int httpStatus = response.statusCode();
            if (httpStatus >= 500) {
                return new CallResult(false, true, "Virbox HTTP " + httpStatus, null);
            }
            JsonNode json;
            try {
                json = OBJECT_MAPPER.readTree(response.body());
            } catch (Exception e) {
                return new CallResult(false, httpStatus >= 400, "Virbox 响应解析失败(HTTP " + httpStatus + ")", null);
            }
            int code = json.path("code").asInt(-1);
            String desc = json.path("desc").asText("");
            if (httpStatus >= 400 || code != 0) {
                boolean retryable = httpStatus >= 500 || code == -1;
                log.warn("[call][path={} 锁号={} 失败 code={} desc={}]", path, mask(text(body, "shellNumber")),
                        code, StrUtil.maxLength(desc, 120));
                return new CallResult(false, retryable, StrUtil.blankToDefault(desc, "Virbox 调用失败 code=" + code), json);
            }
            return new CallResult(true, false, desc, json);
        } catch (Exception e) {
            log.warn("[call][path={} 异常：{}]", path, e.getClass().getSimpleName());
            return new CallResult(false, true, "Virbox 请求异常：" + e.getClass().getSimpleName(), null);
        }
    }

    private HttpClient client() {
        if (httpClient == null) {
            synchronized (this) {
                if (httpClient == null) {
                    httpClient = HttpClient.newBuilder()
                            .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                            .followRedirects(HttpClient.Redirect.NORMAL)
                            .build();
                }
            }
        }
        return httpClient;
    }

    private long toEpochSecond(LocalDateTime time) {
        return time.atZone(ZoneId.of(properties.getZone())).toEpochSecond();
    }

    private LocalDateTime fromEpochSecond(Long epochSecond) {
        if (epochSecond == null || epochSecond <= 0) {
            return null;
        }
        return LocalDateTime.ofInstant(Instant.ofEpochSecond(epochSecond), ZoneId.of(properties.getZone()));
    }

    private static String sign(String timestamp, String nonce, String path, String body, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal((timestamp + nonce + path + body).getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(digest);
    }

    private static String text(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }

    private static Long longValue(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        if (value.isNumber()) {
            return value.asLong();
        }
        String text = value.asText("");
        try {
            return Long.parseLong(text.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String mask(String lockNo) {
        if (lockNo == null || lockNo.length() <= 4) {
            return lockNo;
        }
        return lockNo.substring(0, 2) + "****" + lockNo.substring(lockNo.length() - 2);
    }

    private record CallResult(boolean success, boolean retryable, String message, JsonNode json) {
    }

}
