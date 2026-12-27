package com.softcode.backend.config;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.softcode.backend.model.Challenge;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.ChallengeRepository;
import com.softcode.backend.repository.UserRepository;

/**
 * Seeds initial development data idempotently on startup.
 * Safe to re-run — guarded by email/title checks so it never duplicates.
 */
@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner initData(UserRepository userRepository, ChallengeRepository challengeRepository) {
        return args -> {
            if (userRepository.findByEmail("test@softcode.dev").isEmpty()) {
                User testUser = new User("Test User", "test@softcode.dev", "test-hash");
                userRepository.save(testUser);
                log.info("Inserted test user: {}", testUser.getEmail());
            } else {
                log.info("Test user already exists, skipping insert");
            }

            if (challengeRepository.findByTitle("TaskFlow Layering Review").isEmpty()) {
                Challenge codeChallenge = new Challenge(
                        "TaskFlow Layering Review",
                        "Review a small Spring Boot TaskFlow API for clean Controller -> Service -> Repository layering.",
                        "EASY",
                        "ARCHITECTURE",
                        "Download the starter project, fix any layering violations locally in your IDE, zip the project (max 10 MB), and upload it for analysis.",
                        List.of(
                                "No service or repository depends on a controller (ARCH-01).",
                                "No controller depends directly on a repository (ARCH-02)."),
                        "https://example.com/softcode/taskflow-starter.zip",
                        "{\"rules\":[\"ARCH-01\",\"ARCH-02\"]}");
                challengeRepository.save(codeChallenge);
                log.info("Inserted challenge: {}", codeChallenge.getTitle());
            }

            if (challengeRepository.findByTitle("Scalable Web Service Design").isEmpty()) {
                Challenge designChallenge = new Challenge(
                        "Scalable Web Service Design",
                        "Draw a fault-tolerant web service architecture using load balancers, app instances, databases, and cache nodes.",
                        "MEDIUM",
                        "SYSTEM_DESIGN",
                        "Place components on the canvas, connect traffic and data edges, and submit your design for deterministic rule checks.",
                        List.of(
                                "A load balancer routes traffic to at least two app instances (SCALE-01).",
                                "When two or more app instances share a database, include a cache layer (SCALE-02)."),
                        null,
                        "{\"rules\":[\"SCALE-01\",\"SCALE-02\"]}");
                challengeRepository.save(designChallenge);
                log.info("Inserted challenge: {}", designChallenge.getTitle());
            }
        };
    }
}
