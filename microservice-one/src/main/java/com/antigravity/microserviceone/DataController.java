package com.antigravity.microserviceone;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/data")
public class DataController {

    @PostMapping
    public Map<String, Object> processData(@RequestBody Map<String, Object> payload) {
        payload.put("processedBy", "microservice-one");
        payload.put("timestamp", System.currentTimeMillis());
        return payload;
    }
}
