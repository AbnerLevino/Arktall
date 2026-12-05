package com.arktall.core.audit;

/** Ações auditadas (ADMISSAO-TECNICO §7.3). Texto livre no banco (auditoria genérica); a lista vive aqui. */
public enum AuditAction {
    CREATE,
    INVITE,
    ACCEPT_INVITE,
    UPDATE_RECORD,
    VIEW_SENSITIVE,
    UPLOAD_FILE,
    DOWNLOAD_FILE,
    ACKNOWLEDGE,
    SUBMIT,
    APPROVE,
    RETURN,
    WAIVE,
    GENERATE_DOCUMENT,
    EXPORT,
    REOPEN,
    CONCLUDE,
    CANCEL,
    LEGAL_HOLD_ON,
    LEGAL_HOLD_OFF,
    DISPOSAL_ELIGIBLE,
    DISPOSE,
    UPDATE_SETTINGS,
    MARK_RETURN,
    RETURN_BATCH,
    SCHEDULE_EXAM,
    EXAM_RESULT,
    ACCEPT_DOCUMENT,
    REGISTRATION_RECEIPT
}
