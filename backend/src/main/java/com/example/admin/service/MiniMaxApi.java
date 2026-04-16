package com.example.admin.service;

import com.example.admin.config.MiniMaxConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

@Slf4j
@Component
@RequiredArgsConstructor
public class MiniMaxApi {

    private final MiniMaxConfig config;

    public String generate(String prompt) throws Exception {
        URL url = new URL(config.getApiUrl());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + config.getApiKey());
        conn.setDoOutput(true);
        conn.setConnectTimeout(config.getTimeout());
        conn.setReadTimeout(config.getTimeout());

        String jsonBody = String.format("""
            {
                "model": "%s",
                "messages": [
                    {"role": "user", "content": %s}
                ]
            }
            """, config.getModel(), toJsonString(prompt));

        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }

        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            throw new RuntimeException("MiniMax API error: " + responseCode);
        }

        String response;
        try (Scanner scanner = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8)) {
            response = scanner.useDelimiter("\\A").next();
        }

        // 简单解析JSON获取content
        return extractContent(response);
    }

    private String toJsonString(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }

    private String extractContent(String json) {
        // 简单解析：{"choices":[{"message":{"content":"xxx"}}]}
        int contentIndex = json.indexOf("\"content\":\"");
        if (contentIndex == -1) {
            return "推荐这个活动，值得参加！";
        }
        int start = contentIndex + 11;
        int end = json.indexOf("\"", start);
        return json.substring(start, end);
    }
}
