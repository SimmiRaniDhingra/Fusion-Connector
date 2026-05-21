package com.foxit.fusion.adminportal.domain.port;

public interface ApiKeyHashingPort {
    String hash(String rawKey);
    boolean verify(String rawKey, String hash);
}
