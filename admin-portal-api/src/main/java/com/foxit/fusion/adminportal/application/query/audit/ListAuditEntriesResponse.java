package com.foxit.fusion.adminportal.application.query.audit;

import java.util.List;

public record ListAuditEntriesResponse(List<AuditEntryResponse> data, String nextCursor, boolean hasMore) {}
