package com.smartorderlogistics.inventoryservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
@RequiredArgsConstructor
public class IdempotencyHashService {

    private final ObjectMapper objectMapper;

    public String generateHash(Object request) {

        try {
            String json = objectMapper.writeValueAsString(request);

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash =
                    digest.digest(
                            json.getBytes(StandardCharsets.UTF_8)
                    );

            StringBuilder hex = new StringBuilder();

            for (byte value : hash) {
                hex.append(
                        String.format("%02x", value)
                );
            }

            return hex.toString();

        } catch (JacksonException exception) {

            throw new IllegalStateException(
                    "Unable to generate idempotency request hash",
                    exception
            );

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is not available",
                    exception
            );
        }
    }
}