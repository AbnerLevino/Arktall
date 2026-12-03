package com.arktall.membership.invite;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * Token do link de convite: base64url de 16 bytes do id da empresa + 32 bytes aleatórios (256 bits — chute é
 * inviável, sem necessidade de limite de tentativas). A empresa no próprio token permite aplicar o RLS dela antes
 * de procurar o convite: nenhuma porta lateral no RLS. O banco guarda só o sha256.
 */
final class InviteToken {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int SECRET_BYTES = 32;

    private InviteToken() {
    }

    static String generate(UUID companyId) {
        byte[] secret = new byte[SECRET_BYTES];
        RANDOM.nextBytes(secret);
        ByteBuffer buffer = ByteBuffer.allocate(16 + SECRET_BYTES);
        buffer.putLong(companyId.getMostSignificantBits()).putLong(companyId.getLeastSignificantBits()).put(secret);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer.array());
    }

    /** Empresa embutida no token, ou vazio se o token não tem o formato esperado. */
    static Optional<UUID> companyOf(String token) {
        if (token == null || token.length() > 100) {
            return Optional.empty();
        }
        try {
            byte[] bytes = Base64.getUrlDecoder().decode(token);
            if (bytes.length != 16 + SECRET_BYTES) {
                return Optional.empty();
            }
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            return Optional.of(new UUID(buffer.getLong(), buffer.getLong()));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
