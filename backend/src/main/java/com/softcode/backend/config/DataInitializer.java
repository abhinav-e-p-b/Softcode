package com.softcode.backend.config;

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
 * Temporary Sprint 1 startup test: inserts 1 test User and 1 test Challenge
 * only if they do not already exist, to prove the DB connection works.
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

            if (challengeRepository.findByTitle("Test Challenge").isEmpty()) {
                Challenge testChallenge = new Challenge(
                        "Test Challenge",
                        "Temporary Sprint 1 challenge to verify DB connection.",
                        "EASY",
                        "https://example.com/softcode/test-starter.zip",
                        "{\"rules\":[\"ARCH-01\",\"ARCH-02\"]}");
                challengeRepository.save(testChallenge);
                log.info("Inserted test challenge: {}", testChallenge.getTitle());
            } else {
                log.info("Test challenge already exists, skipping insert");
            }
        };
    }
}
