package com.smartorderlogistics.userservice.integration;

import com.smartorderlogistics.userservice.entity.Role;
import com.smartorderlogistics.userservice.entity.RoleName;
import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.entity.UserStatus;
import com.smartorderlogistics.userservice.repository.RoleRepository;
import com.smartorderlogistics.userservice.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class UserOptimisticLockIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager entityManager;

    private ExecutorService executorService;

    @BeforeEach
    void setUp() {
        executorService = Executors.newFixedThreadPool(2);

        userRepository.deleteAll();
    }

    @Test
    void concurrentUpdates_shouldDetectOptimisticLockConflict()
            throws Exception {

        Role userRole = roleRepository.findByName(RoleName.USER)
                .orElseThrow();

        User user = new User(
                "Original",
                "User",
                "optimistic-lock@test.com",
                "test-password-hash",
                UserStatus.ACTIVE
        );

        user.addRole(userRole);

        User savedUser = userRepository.save(user);

        Long userId = savedUser.getId();

        /*
         * First transaction loads the entity and keeps its
         * version unchanged until the update.
         */
        TransactionTemplate firstTransaction =
                new TransactionTemplate(transactionManager);

        /*
         * Second transaction has its own independent persistence
         * context and therefore its own stale entity instance.
         */
        TransactionTemplate secondTransaction =
                new TransactionTemplate(transactionManager);

        CountDownLatch firstLoaded =
                new CountDownLatch(1);

        CountDownLatch secondLoaded =
                new CountDownLatch(1);

        CountDownLatch allowUpdates =
                new CountDownLatch(1);

        Future<UpdateResult> firstOperation =
                executorService.submit(() ->
                        executeConcurrentUpdate(
                                firstTransaction,
                                userId,
                                "First",
                                firstLoaded,
                                secondLoaded,
                                allowUpdates
                        )
                );

        Future<UpdateResult> secondOperation =
                executorService.submit(() ->
                        executeConcurrentUpdate(
                                secondTransaction,
                                userId,
                                "Second",
                                secondLoaded,
                                firstLoaded,
                                allowUpdates
                        )
                );

        /*
         * Wait until both transactions have loaded the same
         * initial version.
         */
        assertTrue(
                firstLoaded.await(10, TimeUnit.SECONDS),
                "First transaction did not load the entity"
        );

        assertTrue(
                secondLoaded.await(10, TimeUnit.SECONDS),
                "Second transaction did not load the entity"
        );

        /*
         * Both transactions now hold the same initial version.
         */
        allowUpdates.countDown();

        UpdateResult firstResult =
                firstOperation.get(
                        10,
                        TimeUnit.SECONDS
                );

        UpdateResult secondResult =
                secondOperation.get(
                        10,
                        TimeUnit.SECONDS
                );

        /*
         * Exactly one transaction must succeed.
         */
        assertEquals(
                1,
                count(
                        UpdateResult.SUCCESS,
                        firstResult,
                        secondResult
                ),
                "Exactly one concurrent update must succeed"
        );

        /*
         * Exactly one transaction must fail with optimistic
         * locking.
         */
        assertEquals(
                1,
                count(
                        UpdateResult.OPTIMISTIC_LOCK_CONFLICT,
                        firstResult,
                        secondResult
                ),
                "Exactly one concurrent update must fail with optimistic locking"
        );

        /*
         * Verify that exactly one update actually reached
         * the database.
         */
        User finalUser =
                userRepository.findById(userId)
                        .orElseThrow();

        boolean firstUpdateWon =
                "First".equals(finalUser.getFirstName());

        boolean secondUpdateWon =
                "Second".equals(finalUser.getFirstName());

        assertTrue(
                firstUpdateWon || secondUpdateWon,
                "Final user must contain one of the successful updates"
        );

        assertEquals(
                1L,
                finalUser.getVersion(),
                "User version must increment exactly once"
        );
    }

    private UpdateResult executeConcurrentUpdate(
            TransactionTemplate transactionTemplate,
            Long userId,
            String firstName,
            CountDownLatch currentLoaded,
            CountDownLatch otherLoaded,
            CountDownLatch allowUpdates
    ) {

        try {

            return transactionTemplate.execute(status -> {

                User user =
                        userRepository.findByIdWithRoles(userId)
                                .orElseThrow();

                /*
                 * Signal that this transaction has loaded the
                 * entity and therefore captured its version.
                 */
                currentLoaded.countDown();

                /*
                 * Wait until the other transaction has also loaded
                 * the same version.
                 */
                try {

                    boolean otherReady =
                            otherLoaded.await(
                                    10,
                                    TimeUnit.SECONDS
                            );

                    if (!otherReady) {
                        throw new IllegalStateException(
                                "Other transaction did not load user"
                        );
                    }

                    /*
                     * Do not update until both transactions are ready.
                     */
                    boolean updateAllowed =
                            allowUpdates.await(
                                    10,
                                    TimeUnit.SECONDS
                            );

                    if (!updateAllowed) {
                        throw new IllegalStateException(
                                "Concurrent update signal was not released"
                        );
                    }

                } catch (InterruptedException ex) {

                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                            "Concurrent test thread interrupted",
                            ex
                    );
                }

                user.updateProfile(
                        firstName,
                        "User"
                );

                userRepository.saveAndFlush(user);

                return UpdateResult.SUCCESS;
            });

        } catch (OptimisticLockingFailureException ex) {

            return UpdateResult.OPTIMISTIC_LOCK_CONFLICT;

        } catch (RuntimeException ex) {

            /*
             * Spring may wrap the optimistic locking exception
             * differently depending on the persistence path.
             */
            if (containsOptimisticLockException(ex)) {
                return UpdateResult.OPTIMISTIC_LOCK_CONFLICT;
            }

            throw ex;
        }
    }

    private boolean containsOptimisticLockException(
            Throwable throwable
    ) {

        Throwable current = throwable;

        while (current != null) {

            if (current instanceof
                    jakarta.persistence.OptimisticLockException) {

                return true;
            }

            current = current.getCause();
        }

        return false;
    }

    private int count(
            UpdateResult expected,
            UpdateResult first,
            UpdateResult second
    ) {

        return (first == expected ? 1 : 0)
                + (second == expected ? 1 : 0);
    }

    private enum UpdateResult {
        SUCCESS,
        OPTIMISTIC_LOCK_CONFLICT
    }
}