package com.rabbitmq.rabbitmq_2;

import java.io.IOException;
import java.time.LocalDateTime;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class GithubWebhookService {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public RabbitmqDTO sendReadmeMessage(String payload) throws IOException {
        log.info("웹훅 페이로드 파싱 시작");
        JsonNode root = objectMapper.readTree(payload);
        log.info("페이로드 파싱 완료");

        if (!isReadmeUpdated(root)) {
            log.info("README.md 변경 사항 없음 - 메시지 발행하지 않음");
            return null;
        }

        String repo = root.path("repository").path("full_name").asText("");
        String commitHash = root.path("after").asText("");
        String commitMessage = getCommitMessage(root);

        log.info("발행 준비 - 저장소: {}, 커밋: {}, 메시지: {}", repo, commitHash, commitMessage);

        RabbitmqDTO dto = new RabbitmqDTO(
                repo,
                commitHash,
                commitMessage,
                "README.md",
                RabbitConfig.ROUTING_KEY,
                LocalDateTime.now().toString()
        );

        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, dto);
        log.info("RabbitMQ 발행 완료 - 큐: {}, 라우팅키: {}", RabbitConfig.QUEUE, RabbitConfig.ROUTING_KEY);
        return dto;
    }

    private boolean isReadmeUpdated(JsonNode root) {
        String before = root.path("before").asText("");
        String after = root.path("after").asText("");
        if (before.equals(after)) {
            log.debug("커밋 해시 동일 - before: {}, after: {}", before, after);
            return false;
        }

        JsonNode head = root.path("head_commit");
        boolean updated = containsReadme(head.path("modified"))
                || containsReadme(head.path("added"))
                || containsReadme(head.path("removed"));

        log.debug("README.md 변경 감지 여부: {}", updated);
        return updated;
    }

    private boolean containsReadme(JsonNode files) {
        if (!files.isArray()) {
            return false;
        }
        for (JsonNode file : files) {
            if ("README.md".equalsIgnoreCase(file.asText())) {
                return true;
            }
        }
        return false;
    }

    private String getCommitMessage(JsonNode root) {
        JsonNode commits = root.path("commits");
        if (commits.isArray() && commits.size() > 0) {
            JsonNode lastCommit = commits.get(commits.size() - 1);
            return lastCommit.path("message").asText("");
        }
        return root.path("head_commit").path("message").asText("");
    }
}
