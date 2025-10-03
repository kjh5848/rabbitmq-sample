package com.rabbitmq.rabbitmq_2;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/webhook")
public class GithubWebhookController {

    private final GithubWebhookService githubWebhookService;
    private final ObjectMapper objectMapper;

    @PostMapping("/github")
    public ResponseEntity<String> onGithubPush(
            @RequestHeader("X-GitHub-Event") String event,
            @RequestBody String payload
    ) throws IOException {

        if (!"push".equals(event)) {
            return ResponseEntity.ok("푸시 이벤트가 아님");
        }

        RabbitmqDTO message = githubWebhookService.sendReadmeMessage(payload);
        if (message == null) {
            return ResponseEntity.ok(" README.md 변경되지 않음");
        }

        String messageJson = objectMapper.writeValueAsString(message);
        return ResponseEntity.ok("RabbitMQ에 게시: " + messageJson);
    }
}
