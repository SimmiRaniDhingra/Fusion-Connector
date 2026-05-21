package com.foxit.fusion.adminportal.application.query.org;

import java.util.List;

public record ListOrgsResponse(List<OrgResponse> data, String nextCursor, boolean hasMore) {}
