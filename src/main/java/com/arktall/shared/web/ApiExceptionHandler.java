package com.arktall.shared.web;

import com.arktall.company.department.exception.DepartmentCycleException;
import com.arktall.company.department.exception.DepartmentNotFoundException;
import com.arktall.company.exception.CompanyClosedException;
import com.arktall.company.exception.CompanyNotFoundException;
import com.arktall.company.exception.CompanySearchTooShortException;
import com.arktall.company.exception.CompanyStatusUnchangedException;
import com.arktall.company.exception.InvalidTaxIdException;
import com.arktall.company.exception.TaxIdAlreadyInUseException;
import com.arktall.identity.authentication.exception.InvalidCredentialsException;
import com.arktall.identity.person.exception.EmailAlreadyInUseException;
import com.arktall.identity.session.exception.InvalidSessionException;
import com.arktall.membership.exception.DepartmentManagerAlreadyAssignedException;
import com.arktall.membership.exception.DepartmentManagerAssignmentNotFoundException;
import com.arktall.membership.exception.InactiveMembershipException;
import com.arktall.membership.exception.ManagerRoleRequiredException;
import com.arktall.membership.exception.MembershipAlreadyOpenException;
import com.arktall.membership.exception.MembershipNotFoundException;
import com.arktall.membership.exception.MembershipTypeException;
import com.arktall.platform.exception.PersonAlreadyPlatformAdminException;
import com.arktall.platform.exception.PlatformAdminNotFoundException;
import com.arktall.shared.authorization.exception.CompanyNotActiveException;
import com.arktall.shared.authorization.exception.MissingOrInvalidAccessTokenException;
import com.arktall.shared.authorization.exception.NotAuthorizedAsPlatformAdminException;
import com.arktall.shared.authorization.exception.NotAuthorizedForCompanyException;
import com.arktall.shared.web.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(EmailAlreadyInUseException.class)
    public ResponseEntity<ApiError> handleEmailAlreadyInUse(EmailAlreadyInUseException ex) {
        return error(HttpStatus.CONFLICT, "E-mail já cadastrado.");
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiError> handleInvalidCredentials(InvalidCredentialsException ex) {
        return error(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos.");
    }

    @ExceptionHandler(InvalidSessionException.class)
    public ResponseEntity<ApiError> handleInvalidSession(InvalidSessionException ex) {
        return error(HttpStatus.UNAUTHORIZED, "Sessão inválida ou expirada.");
    }

    @ExceptionHandler(InvalidTaxIdException.class)
    public ResponseEntity<ApiError> handleInvalidTaxId(InvalidTaxIdException ex) {
        return error(HttpStatus.BAD_REQUEST, "CNPJ inválido.");
    }

    @ExceptionHandler(TaxIdAlreadyInUseException.class)
    public ResponseEntity<ApiError> handleTaxIdAlreadyInUse(TaxIdAlreadyInUseException ex) {
        return error(HttpStatus.CONFLICT, "CNPJ já cadastrado.");
    }

    @ExceptionHandler(CompanyNotFoundException.class)
    public ResponseEntity<ApiError> handleCompanyNotFound(CompanyNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Empresa não encontrada.");
    }

    @ExceptionHandler(CompanyClosedException.class)
    public ResponseEntity<ApiError> handleCompanyClosed(CompanyClosedException ex) {
        return error(HttpStatus.CONFLICT,
                "Empresa encerrada não muda mais de status. Se ela voltar, cadastre-a como empresa nova.");
    }

    @ExceptionHandler(CompanyStatusUnchangedException.class)
    public ResponseEntity<ApiError> handleCompanyStatusUnchanged(CompanyStatusUnchangedException ex) {
        return error(HttpStatus.CONFLICT, "A empresa já está nesse status.");
    }

    @ExceptionHandler(PersonAlreadyPlatformAdminException.class)
    public ResponseEntity<ApiError> handlePersonAlreadyPlatformAdmin(PersonAlreadyPlatformAdminException ex) {
        return error(HttpStatus.CONFLICT, "Pessoa já é administradora da plataforma.");
    }

    @ExceptionHandler(PlatformAdminNotFoundException.class)
    public ResponseEntity<ApiError> handlePlatformAdminNotFound(PlatformAdminNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Administrador de plataforma não encontrado.");
    }

    @ExceptionHandler(DepartmentNotFoundException.class)
    public ResponseEntity<ApiError> handleDepartmentNotFound(DepartmentNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Departamento não encontrado.");
    }

    @ExceptionHandler(DepartmentCycleException.class)
    public ResponseEntity<ApiError> handleDepartmentCycle(DepartmentCycleException ex) {
        return error(HttpStatus.BAD_REQUEST, "Essa mudança criaria um ciclo na hierarquia de departamentos.");
    }

    @ExceptionHandler(MembershipNotFoundException.class)
    public ResponseEntity<ApiError> handleMembershipNotFound(MembershipNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Vínculo não encontrado.");
    }

    @ExceptionHandler(CompanySearchTooShortException.class)
    public ResponseEntity<ApiError> handleCompanySearchTooShort(CompanySearchTooShortException ex) {
        return error(HttpStatus.BAD_REQUEST, "Digite pelo menos 3 caracteres do nome ou do CNPJ.");
    }

    @ExceptionHandler(MembershipAlreadyOpenException.class)
    public ResponseEntity<ApiError> handleMembershipAlreadyOpen(MembershipAlreadyOpenException ex) {
        return error(HttpStatus.CONFLICT, "Essa pessoa já tem um vínculo aberto nessa empresa.");
    }

    @ExceptionHandler(InactiveMembershipException.class)
    public ResponseEntity<ApiError> handleInactiveMembership(InactiveMembershipException ex) {
        return error(HttpStatus.CONFLICT, "O vínculo já foi encerrado.");
    }

    @ExceptionHandler(MembershipTypeException.class)
    public ResponseEntity<ApiError> handleMembershipType(MembershipTypeException ex) {
        return error(HttpStatus.CONFLICT, "O vínculo não tem o tipo esperado para essa operação.");
    }

    @ExceptionHandler(ManagerRoleRequiredException.class)
    public ResponseEntity<ApiError> handleManagerRoleRequired(ManagerRoleRequiredException ex) {
        return error(HttpStatus.CONFLICT, "Só um vínculo com papel MANAGER pode gerenciar um departamento.");
    }

    @ExceptionHandler(DepartmentManagerAlreadyAssignedException.class)
    public ResponseEntity<ApiError> handleDepartmentManagerAlreadyAssigned(
            DepartmentManagerAlreadyAssignedException ex) {
        return error(HttpStatus.CONFLICT, "Esse vínculo já gerencia esse departamento.");
    }

    @ExceptionHandler(DepartmentManagerAssignmentNotFoundException.class)
    public ResponseEntity<ApiError> handleDepartmentManagerAssignmentNotFound(
            DepartmentManagerAssignmentNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Essa atribuição de gerência não existe ou já foi encerrada.");
    }

    @ExceptionHandler(MissingOrInvalidAccessTokenException.class)
    public ResponseEntity<ApiError> handleMissingOrInvalidAccessToken(MissingOrInvalidAccessTokenException ex) {
        return error(HttpStatus.UNAUTHORIZED, "Token de acesso ausente ou inválido.");
    }

    @ExceptionHandler(NotAuthorizedForCompanyException.class)
    public ResponseEntity<ApiError> handleNotAuthorizedForCompany(NotAuthorizedForCompanyException ex) {
        return error(HttpStatus.FORBIDDEN, "Você não tem autorização para agir nessa empresa.");
    }

    @ExceptionHandler(CompanyNotActiveException.class)
    public ResponseEntity<ApiError> handleCompanyNotActive(CompanyNotActiveException ex) {
        return error(HttpStatus.FORBIDDEN, "Essa empresa está suspensa ou encerrada.");
    }

    @ExceptionHandler(NotAuthorizedAsPlatformAdminException.class)
    public ResponseEntity<ApiError> handleNotAuthorizedAsPlatformAdmin(NotAuthorizedAsPlatformAdminException ex) {
        return error(HttpStatus.FORBIDDEN, "Essa ação exige acesso de administrador da plataforma.");
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleMaxUploadSize(
            org.springframework.web.multipart.MaxUploadSizeExceededException ex) {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "O arquivo passa de 10 MB.");
    }

    /** Todas as exceções de domínio novas (ver {@link ApiException}). */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException ex) {
        return error(ex.getStatus(), ex.getMessage());
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), message, Instant.now()));
    }
}
