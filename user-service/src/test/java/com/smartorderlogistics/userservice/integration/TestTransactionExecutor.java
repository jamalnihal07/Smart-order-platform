package com.smartorderlogistics.userservice.integration;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.Callable;

@Component
public class TestTransactionExecutor {

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public <T> T execute(Callable<T> operation) {

        try {
            return operation.call();

        } catch (Exception ex) {

            throw new IllegalStateException(
                    "Test transaction failed",
                    ex
            );
        }
    }
}