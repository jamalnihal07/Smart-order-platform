package com.smartorderlogistics.userservice.integration;

import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.repository.UserRepository;
import com.smartorderlogistics.userservice.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class UserRegistrationConcurrencyIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    private ExecutorService executorService;

    @BeforeEach
    void setUp() {
        executorService = Executors.newFixedThreadPool(2);

        userRepository.deleteAll();
    }

    @AfterEach
    void tearDown() {
        executorService.shutdownNow();
    }

    @Test
    void concurrentRegistrationWithSameEmail_shouldAllowOnlyOneUser()
            throws Exception {

        String email =
                "concurrent-registration@test.com";

        CountDownLatch startLatch =
                new CountDownLatch(1);

        Future<RegistrationResult> first =
                executorService.submit(() -> {

                    awaitStartSignal(startLatch);

                    return register(email);
                });

        Future<RegistrationResult> second =
                executorService.submit(() -> {

                    awaitStartSignal(startLatch);

                    return register(email);
                });

        startLatch.countDown();

        RegistrationResult firstResult =
                first.get(10, TimeUnit.SECONDS);

        RegistrationResult secondResult =
                second.get(10, TimeUnit.SECONDS);

        int successfulRegistrations =
                count(
                        RegistrationResult.SUCCESS,
                        firstResult,
                        secondResult
                );

        int rejectedRegistrations =
                count(
                        RegistrationResult.CONFLICT,
                        firstResult,
                        secondResult
                );

        assertEquals(
                1,
                successfulRegistrations,
                "Exactly one registration must succeed"
        );

        assertEquals(
                1,
                rejectedRegistrations,
                "Exactly one registration must be rejected"
        );

        assertEquals(
                1,
                userRepository.count()
        );
    }

    private RegistrationResult register(
            String email
    ) {

        try {

            userService.registerUser(
                    "Concurrent",
                    "User",
                    email,
                    "Password123!"
            );

            return RegistrationResult.SUCCESS;

        } catch (DataIntegrityViolationException ex) {

            return RegistrationResult.CONFLICT;

        } catch (RuntimeException ex) {

            /*
             * UserAlreadyExistsException represents the normal
             * application-level duplicate detection path.
             */
            if (ex instanceof
                    com.smartorderlogistics.userservice.exception
                            .UserAlreadyExistsException) {

                return RegistrationResult.CONFLICT;
            }

            throw ex;
        }
    }

    private void awaitStartSignal(
            CountDownLatch startLatch
    ) {

        try {

            boolean started =
                    startLatch.await(
                            10,
                            TimeUnit.SECONDS
                    );

            assertTrue(
                    started,
                    "Registration test did not receive start signal"
            );

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Registration test thread interrupted",
                    ex
            );
        }
    }

    private int count(
            RegistrationResult expected,
            RegistrationResult first,
            RegistrationResult second
    ) {

        return (first == expected ? 1 : 0)
                + (second == expected ? 1 : 0);
    }

    private enum RegistrationResult {
        SUCCESS,
        CONFLICT
    }
}