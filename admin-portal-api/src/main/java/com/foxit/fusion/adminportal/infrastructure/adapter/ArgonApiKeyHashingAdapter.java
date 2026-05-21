package com.foxit.fusion.adminportal.infrastructure.adapter;

import com.foxit.fusion.adminportal.domain.port.ApiKeyHashingPort;
import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;
import org.springframework.stereotype.Component;

@Component
public class ArgonApiKeyHashingAdapter implements ApiKeyHashingPort {

    private final Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);

    @Override
    public String hash(String rawKey) {
        return argon2.hash(2, 65536, 1, rawKey.toCharArray());
    }

    @Override
    public boolean verify(String rawKey, String hash) {
        return argon2.verify(hash, rawKey.toCharArray());
    }
}
