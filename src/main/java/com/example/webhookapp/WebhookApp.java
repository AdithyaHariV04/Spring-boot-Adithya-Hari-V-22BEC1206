package com.example.webhookapp;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
public class WebhookApp {

    public static void main(String[] args) {
        SpringApplication.run(WebhookApp.class, args);
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public CommandLineRunner run(RestTemplate restTemplate) {
        return args -> {
            // === Step 1: Generate webhook + token ===
            Map<String, String> body = new HashMap<>();
            body.put("name", "John Doe"); // TODO: replace with your real name
            body.put("regNo", "REG12347"); // TODO: replace with your real reg no
            body.put("email", "john@example.com"); // TODO: replace with your real email

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);
            String initUrl = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

            String webhookUrl;
            String accessToken;

            try {
                ResponseEntity<Map> response = restTemplate.exchange(initUrl, HttpMethod.POST, entity, Map.class);
                System.out.println("✅ GenerateWebhook response: " + response.getBody());

                Map resp = response.getBody();
                webhookUrl = resp.get("webhook").toString();
                accessToken = resp.get("accessToken").toString();
            } catch (Exception e) {
                System.out.println("❌ Could not generate webhook/token: " + e.getMessage());
                e.printStackTrace();
                return;
            }

            // === Common headers for submission (note: plain token, no 'Bearer ') ===
            HttpHeaders submitHeaders = new HttpHeaders();
            submitHeaders.setContentType(MediaType.APPLICATION_JSON);
            submitHeaders.set("Authorization", accessToken);

            // === Step 2: Q1 SQL ===
            String q1 = """
                    SELECT
                        p.AMOUNT AS SALARY,
                        CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS NAME,
                        TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE,
                        d.DEPARTMENT_NAME
                    FROM PAYMENTS p
                    JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID
                    JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
                    WHERE DAY(p.PAYMENT_TIME) <> 1
                    ORDER BY p.AMOUNT DESC
                    LIMIT 1;
                    """;

            Map<String, String> submission = new HashMap<>();
            submission.put("finalQuery", q1);

            HttpEntity<Map<String, String>> submitEntity = new HttpEntity<>(submission, submitHeaders);

            try {
                ResponseEntity<String> submitResponse = restTemplate.exchange(webhookUrl, HttpMethod.POST, submitEntity,
                        String.class);

                System.out.println("✅ Submission Response:");
                System.out.println(submitResponse.getBody());
            } catch (Exception e) {
                System.out.println("❌ Error submitting Q1: " + e.getMessage());
                e.printStackTrace();
            }

            System.out.println("🎉 Done submitting Q1.");
        };
    }
}
