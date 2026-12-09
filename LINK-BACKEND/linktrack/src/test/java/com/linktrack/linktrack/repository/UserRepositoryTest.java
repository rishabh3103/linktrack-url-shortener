package com.linktrack.linktrack.repository;

import com.linktrack.linktrack.entity.Role;
import com.linktrack.linktrack.entity.User;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void shouldPersistUserWithNormalizedEmailAndTimestamps() {
        User user = User.builder()
                .name("Alice Johnson")
                .email("  Alice.Johnson@Example.COM ")
                .password("$2a$10$abcdefghijklmnopqrstuv")
                .build();

        User saved = userRepository.saveAndFlush(user);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getEmail()).isEqualTo("alice.johnson@example.com");
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(userRepository.existsByEmailIgnoreCase("ALICE.JOHNSON@example.com")).isTrue();
        assertThat(userRepository.findByEmailIgnoreCase("alice.johnson@example.com")).isPresent();
    }

    @Test
    void shouldEnforceUniqueEmailConstraint() {
        User first = User.builder()
                .name("First User")
                .email("duplicate@example.com")
                .password("$2a$10$abcdefghijklmnopqrstuv")
                .build();
        userRepository.saveAndFlush(first);
        entityManager.clear();

        User duplicate = User.builder()
                .name("Second User")
                .email("DUPLICATE@example.com")
                .password("$2a$10$abcdefghijklmnopqrstuv")
                .build();

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldFailValidationForInvalidEmail() {
        User invalid = User.builder()
                .name("Bob")
                .email("not-an-email")
                .password("$2a$10$abcdefghijklmnopqrstuv")
                .build();

        assertThatThrownBy(() -> userRepository.saveAndFlush(invalid))
                .isInstanceOf(ConstraintViolationException.class);
    }
}
