package com.rabbitmq.rabbitmq_2;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RabbitmqDTO {
    private String repo;
    private String commit;
    private String message;
    private String file;
    private String event;
    private String timestamp;
}