package com.foxit.fusion.adminportal.application.exceptionhandler;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.UUID;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public record ErrorResponse(String code, String message, String requestId) {}

    @ExceptionHandler(TenantNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTenantNotFound(TenantNotFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("TENANT_NOT_FOUND", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(OrgNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrgNotFound(OrgNotFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("ORG_NOT_FOUND", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(AdminNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAdminNotFound(AdminNotFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("ADMIN_NOT_FOUND", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(DuplicateOrgException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateOrg(DuplicateOrgException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("DUPLICATE_ORG", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(RoleEscalationException.class)
    public ResponseEntity<ErrorResponse> handleRoleEscalation(RoleEscalationException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(new ErrorResponse("ROLE_ESCALATION", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(InsufficientRoleException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientRole(InsufficientRoleException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse("INSUFFICIENT_ROLE", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(InvalidInviteTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidInviteToken(InvalidInviteTokenException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ErrorResponse("INVALID_INVITE_TOKEN", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(ConnectorNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleConnectorNotFound(ConnectorNotFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("CONNECTOR_NOT_FOUND", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(DuplicateConnectorException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateConnector(DuplicateConnectorException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("DUPLICATE_CONNECTOR", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(OrgConnectorNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrgConnectorNotFound(OrgConnectorNotFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("ORG_CONNECTOR_NOT_FOUND", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(FieldMapNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleFieldMapNotFound(FieldMapNotFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("FIELD_MAP_NOT_FOUND", ex.getMessage(), UUID.randomUUID().toString()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneral(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred", UUID.randomUUID().toString()));
    }
}
