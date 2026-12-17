package tz.co.harusiyangu.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Pluggable Tanzania SMS gateway adapter.
 * Defaults to 'mock' (simulated delivery for local dev/testing).
 * Set harusi.sms.provider=beem (Beem Africa) with api-key & secret-key to send live Tanzania SMS.
 */
@Service
public class SmsGatewayService {

    public record SmsResult(String status, String provider, String reference) {}

    @Value("${harusi.sms.provider:mock}")
    private String provider;

    @Value("${harusi.sms.sender-id:HARUSIYANGU}")
    private String senderId;

    @Value("${harusi.sms.api-key:}")
    private String apiKey;

    @Value("${harusi.sms.secret-key:}")
    private String secretKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    public String normalizeTzPhone(String rawPhone) {
        if (rawPhone == null) return "";
        String digits = rawPhone.replaceAll("[^0-9]", "");
        if (digits.startsWith("0") && digits.length() == 10) {
            return "255" + digits.substring(1);
        }
        return digits;
    }

    public SmsResult sendSms(String rawPhone, String message) {
        String normalized = normalizeTzPhone(rawPhone);
        if (normalized.length() < 9) {
            return new SmsResult("FAILED", provider, "Invalid phone number");
        }

        if ("beem".equalsIgnoreCase(provider) && !apiKey.isBlank() && !secretKey.isBlank()) {
            return sendViaBeemAfrica(normalized, message);
        }

        // Default local/sandbox simulated delivery
        String ref = "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new SmsResult("SIMULATED", "mock", ref);
    }

    private SmsResult sendViaBeemAfrica(String phone255, String message) {
        try {
            String escapedMsg = message.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
            String body = "{\"source_addr\":\"" + senderId + "\",\"encoding\":0,\"message\":\"" + escapedMsg
                    + "\",\"recipients\":[{\"recipient_id\":1,\"dest_addr\":\"" + phone255 + "\"}]}";
            String auth = Base64.getEncoder().encodeToString((apiKey + ":" + secretKey).getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://apisms.beem.africa/v1/send"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Basic " + auth)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                return new SmsResult("SENT", "beem", "HTTP-" + resp.statusCode());
            }
            return new SmsResult("FAILED", "beem", "HTTP-" + resp.statusCode());
        } catch (Exception ex) {
            return new SmsResult("FAILED", "beem", ex.getClass().getSimpleName());
        }
    }
}
