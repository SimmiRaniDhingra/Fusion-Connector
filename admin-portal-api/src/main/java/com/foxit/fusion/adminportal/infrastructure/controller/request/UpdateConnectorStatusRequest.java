package com.foxit.fusion.adminportal.infrastructure.controller.request;

public record UpdateConnectorStatusRequest(
        String status,
        String errorMessage
) {}
