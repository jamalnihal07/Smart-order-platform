package com.smartorderlogistics.userservice.integration;

import com.smartorderlogistics.userservice.entity.Role;
import com.smartorderlogistics.userservice.entity.RoleName;
import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.entity.UserStatus;
import com.smartorderlogistics.userservice.exception.AdminRoleInvariantException;
import com.smartorderlogistics.userservice.repository.AdminInvariantLockRepository;
import com.smartorderlogistics.userservice.repository.RoleRepository;
import com.smartorderlogistics.userservice.repository.UserRepository;
import com.smartorderlogistics.userservice.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class UserServiceConcurrencyIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AdminInvariantLockRepository
            adminInvariantLockRepository;

    private ExecutorService executorService;

    @BeforeEach
    void setUp() {
        executorService = Executors.newFixedThreadPool(2);

        userRepository.deleteAll();

        assertTrue(
                adminInvariantLockRepository.findById(1L).isPresent(),
                "Admin invariant lock row must exist"
        );
    }

    @AfterEach
    void tearDown() {
        executorService.shutdownNow();
    }

    @Test
    void concurrentStatusChanges_shouldNeverRemoveLastActiveAdmin()
            throws Exception {

        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow();

        Role userRole = roleRepository.findByName(RoleName.USER)
                .orElseThrow();

        User adminOne = createUser(
                "admin-one@test.com",
                adminRole,
                userRole
        );

        User adminTwo = createUser(
                "admin-two@test.com",
                adminRole,
                userRole
        );

        User savedAdminOne = userRepository.save(adminOne);
        User savedAdminTwo = userRepository.save(adminTwo);

        CountDownLatch startLatch = new CountDownLatch(1);

        Future<MutationResult> firstOperation =
                executorService.submit(() -> {

                    awaitStartSignal(startLatch);

                    return executeStatusChange(
                            savedAdminOne.getId()
                    );
                });

        Future<MutationResult> secondOperation =
                executorService.submit(() -> {

                    awaitStartSignal(startLatch);

                    return executeStatusChange(
                            savedAdminTwo.getId()
                    );
                });

        /*
         * Both threads are released at approximately the same time.
         */
        startLatch.countDown();

        MutationResult firstResult =
                firstOperation.get(10, TimeUnit.SECONDS);

        MutationResult secondResult =
                secondOperation.get(10, TimeUnit.SECONDS);

        long successfulOperations =
                countSuccessfulOperations(
                        firstResult,
                        secondResult
                );

        long rejectedOperations =
                countRejectedOperations(
                        firstResult,
                        secondResult
                );

        /*
         * Exactly one transaction must deactivate successfully.
         */
        assertEquals(
                1,
                successfulOperations,
                "Exactly one concurrent admin status change must succeed"
        );

        /*
         * The second transaction must be rejected because
         * only one active admin remains.
         */
        assertEquals(
                1,
                rejectedOperations,
                "Exactly one concurrent admin status change must be rejected"
        );

        /*
         * Verify final database state.
         */
        long activeAdminCount =
                userRepository.countUsersByRoleAndStatus(
                        RoleName.ADMIN,
                        UserStatus.ACTIVE
                );

        assertEquals(
                1,
                activeAdminCount,
                "At least one ACTIVE ADMIN must always remain"
        );
    }

    @Test
    void concurrentAdminRoleRemoval_shouldNeverRemoveLastActiveAdmin()
            throws Exception {

        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow();

        Role userRole = roleRepository.findByName(RoleName.USER)
                .orElseThrow();

        User adminOne = createUser(
                "role-admin-one@test.com",
                adminRole,
                userRole
        );

        User adminTwo = createUser(
                "role-admin-two@test.com",
                adminRole,
                userRole
        );

        User savedAdminOne = userRepository.save(adminOne);
        User savedAdminTwo = userRepository.save(adminTwo);

        CountDownLatch startLatch = new CountDownLatch(1);

        Future<MutationResult> firstOperation =
                executorService.submit(() -> {

                    awaitStartSignal(startLatch);

                    return executeAdminRoleRemoval(
                            savedAdminOne.getId()
                    );
                });

        Future<MutationResult> secondOperation =
                executorService.submit(() -> {

                    awaitStartSignal(startLatch);

                    return executeAdminRoleRemoval(
                            savedAdminTwo.getId()
                    );
                });

        startLatch.countDown();

        MutationResult firstResult =
                firstOperation.get(10, TimeUnit.SECONDS);

        MutationResult secondResult =
                secondOperation.get(10, TimeUnit.SECONDS);

        long successfulOperations =
                countSuccessfulOperations(
                        firstResult,
                        secondResult
                );

        long rejectedOperations =
                countRejectedOperations(
                        firstResult,
                        secondResult
                );

        /*
         * Exactly one ADMIN role removal can succeed.
         */
        assertEquals(
                1,
                successfulOperations,
                "Exactly one concurrent ADMIN role removal must succeed"
        );

        /*
         * The other transaction must be rejected because
         * removing both ADMIN roles would violate the invariant.
         */
        assertEquals(
                1,
                rejectedOperations,
                "Exactly one concurrent ADMIN role removal must be rejected"
        );

        /*
         * Exactly one active administrator must remain.
         */
        long activeAdminCount =
                userRepository.countUsersByRoleAndStatus(
                        RoleName.ADMIN,
                        UserStatus.ACTIVE
                );

        assertEquals(
                1,
                activeAdminCount,
                "At least one ACTIVE ADMIN must always remain"
        );
    }

    private MutationResult executeStatusChange(
            Long userId
    ) {
        try {

            userService.changeUserStatus(
                    userId,
                    UserStatus.INACTIVE.name()
            );

            return MutationResult.SUCCESS;

        } catch (AdminRoleInvariantException ex) {

            return MutationResult.REJECTED;

        } catch (RuntimeException ex) {

            throw ex;
        }
    }

    private MutationResult executeAdminRoleRemoval(
            Long userId
    ) {
        try {

            userService.removeRole(
                    userId,
                    RoleName.ADMIN
            );

            return MutationResult.SUCCESS;

        } catch (AdminRoleInvariantException ex) {

            return MutationResult.REJECTED;

        } catch (RuntimeException ex) {

            throw ex;
        }
    }

    private User createUser(
            String email,
            Role adminRole,
            Role userRole
    ) {
        User user = new User(
                "Test",
                "Admin",
                email,
                "test-password-hash",
                UserStatus.ACTIVE
        );

        user.addRole(adminRole);
        user.addRole(userRole);

        return user;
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
                    "Concurrent test did not receive start signal"
            );

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Concurrent test thread was interrupted",
                    ex
            );
        }
    }

    private long countSuccessfulOperations(
            MutationResult first,
            MutationResult second
    ) {
        return countResults(
                MutationResult.SUCCESS,
                first,
                second
        );
    }

    private long countRejectedOperations(
            MutationResult first,
            MutationResult second
    ) {
        return countResults(
                MutationResult.REJECTED,
                first,
                second
        );
    }

    private long countResults(
            MutationResult expected,
            MutationResult first,
            MutationResult second
    ) {
        return (first == expected ? 1 : 0)
                + (second == expected ? 1 : 0);
    }

    private enum MutationResult {
        SUCCESS,
        REJECTED
    }
}