package com.arktall.admission.web.dto;

import com.arktall.core.task.TaskStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Registro no eSocial como tarefa (DEC-RH-111): o evento, o prazo e o recibo. Só para o RH. */
public record RegistrationResponse(String event, UUID taskId, TaskStatus status, LocalDate dueDate,
                                   UUID receiptFileId, Instant receivedAt) {
}
