package com.arktall.core.file;

import java.util.Optional;

/**
 * Tipo real do arquivo pelos primeiros bytes ("magic numbers"), nunca pela extensão nem pelo Content-Type que o
 * navegador declara. Aceitos: PDF, JPEG, PNG. HEIC é reconhecido só para dar a mensagem certa (DEC-RH-69 item 5).
 */
public enum FileType {
    PDF("application/pdf", "pdf"),
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    /** Só para o pacote gerado ao contador; nunca aceito em upload. */
    ZIP("application/zip", "zip");

    private final String contentType;
    private final String extension;

    FileType(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    static Optional<FileType> detect(byte[] b) {
        if (b.length >= 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F' && b[4] == '-') {
            return Optional.of(PDF);
        }
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of(JPEG);
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return Optional.of(PNG);
        }
        return Optional.empty();
    }

    /** HEIC/HEIF: caixa "ftyp" com marca heic/heix/mif1/msf1 a partir do byte 4. */
    static boolean looksLikeHeic(byte[] b) {
        if (b.length < 12 || b[4] != 'f' || b[5] != 't' || b[6] != 'y' || b[7] != 'p') {
            return false;
        }
        String brand = new String(b, 8, 4, java.nio.charset.StandardCharsets.US_ASCII);
        return brand.startsWith("hei") || brand.equals("mif1") || brand.equals("msf1") || brand.startsWith("hev");
    }
}
