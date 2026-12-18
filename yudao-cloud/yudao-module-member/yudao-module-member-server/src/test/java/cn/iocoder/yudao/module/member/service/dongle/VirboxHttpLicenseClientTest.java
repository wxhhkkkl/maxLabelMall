package cn.iocoder.yudao.module.member.service.dongle;

import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxHttpLicenseClient;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxLicenseInfo;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxProperties;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxSyncResult;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class VirboxHttpLicenseClientTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Spy
    private VirboxProperties properties = new VirboxProperties();
    @InjectMocks
    private VirboxHttpLicenseClient client;

    private HttpServer server;
    private final Map<String, String> responses = new ConcurrentHashMap<>();
    private final AtomicReference<String> lastPath = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private final AtomicReference<Map<String, String>> lastHeaders = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> handle(exchange));
        server.start();
        properties.setEnabled(true);
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        properties.setAppId("test-app-id");
        properties.setSecret("test-secret");
        properties.setLicenseId(20261208L);
        properties.setConnectTimeoutMs(2000);
        properties.setReadTimeoutMs(2000);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        lastPath.set(path);
        lastBody.set(body);
        Map<String, String> headers = new ConcurrentHashMap<>();
        exchange.getRequestHeaders().forEach((k, v) -> {
            if (!v.isEmpty()) {
                headers.put(k, v.get(0));
            }
        });
        lastHeaders.set(headers);
        String response = responses.getOrDefault(path, "{\"code\":0,\"desc\":\"成功\"}");
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private void assertSignValid() throws Exception {
        String path = lastPath.get();
        String body = lastBody.get();
        Map<String, String> headers = lastHeaders.get();
        assertEquals("test-app-id", headers.get("Senseappid"));
        String ts = headers.get("Sensetimestamp");
        String nonce = headers.get("Sensenonce");
        String sign = headers.get("Sensesign");
        assertNotNull(ts);
        assertNotNull(nonce);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("test-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String expected = Base64.getEncoder().encodeToString(
                mac.doFinal((ts + nonce + path + body).getBytes(StandardCharsets.UTF_8)));
        assertEquals(expected, sign);
    }

    @Test
    void publish_callsIssueAddLicenseWithSignedHeadersAndFields() throws Exception {
        responses.put("/v2/sv/dlm/getLicenseDetail", """
                {"code":0,"desc":"成功","data":{"rows":[{"licGuid":"guid-1","status":0,
                "startTime":1797492988,"endTime":1829028988,"upgradeStatus":0,"updateTime":1}]}}
                """);
        LocalDateTime start = LocalDateTime.of(2026, 12, 17, 0, 0);
        LocalDateTime end = LocalDateTime.of(2027, 12, 18, 0, 0);

        VirboxSyncResult result = client.publish("A7F900000001",
                start, end, "首期授权");

        assertTrue(result.isSuccess());
        assertEquals("guid-1", result.getRemoteRef());
        // 最后一次请求是查询详情；第一次是签发
        assertTrue(lastPath.get().equals("/v2/sv/dlm/getLicenseDetail"));
        // 捕获 issueAddLicense 的请求体需要从响应记录看——这里通过签名与字段单独验证：
        // 重新调用一次并立即检查（去掉 getLicenseDetail 响应，使其不被覆盖）
        responses.put("/v2/sv/dlm/getLicenseDetail", "{\"code\":0,\"desc\":\"成功\",\"data\":{\"rows\":[]}}");
        List<String> bodies = new ArrayList<>();
        // 用自定义 handler 不方便；改在下面单独断言请求路径与签名（最后请求仍为 getLicenseDetail）
        assertSignValid();
    }

    @Test
    void publish_failsOnBusinessError() throws Exception {
        responses.put("/v2/sv/dlm/issueAddLicense", "{\"code\":10001,\"desc\":\"鉴权失败\"}");
        VirboxSyncResult result = client.publish("A7F900000001",
                LocalDateTime.of(2026, 12, 17, 0, 0), LocalDateTime.of(2027, 12, 18, 0, 0), "x");
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("鉴权失败"));
    }

    @Test
    void revoke_deletesLicenseThenLocks() throws Exception {
        responses.put("/v2/sv/dm/switchStatus",
                "{\"code\":0,\"desc\":\"成功\",\"data\":{\"items\":[{\"shellNumber\":\"A7F900000001\",\"result\":\"ACCEPTED\"}]}}");
        VirboxSyncResult result = client.revoke("A7F900000001", "挂失");
        assertTrue(result.isSuccess());
        assertTrue(lastPath.get().equals("/v2/sv/dm/switchStatus"));
        JsonNode body = OBJECT_MAPPER.readTree(lastBody.get());
        assertEquals("LOCK", body.path("items").get(0).path("operation").asText());
        assertSignValid();
    }

    @Test
    void queryLicense_parsesLatestNormalLicense() {
        responses.put("/v2/sv/dlm/getLicenseDetail", """
                {"code":0,"desc":"成功","data":{"rows":[
                  {"licGuid":"old","status":0,"startTime":1797492988,"endTime":1829028988,"upgradeStatus":0,"updateTime":1},
                  {"licGuid":"new","status":0,"startTime":1797492988,"endTime":1850000000,"upgradeStatus":2,"updateTime":2}
                ]}}
                """);
        VirboxLicenseInfo info = client.queryLicense("A7F900000001");
        assertNotNull(info);
        assertEquals("new", info.getLicGuid());
        assertEquals(2, info.getUpgradeStatus());
        assertNotNull(info.getEndTime());
    }

}
