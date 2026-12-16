package com.javanibble.module_08.support;

import java.util.List;

import com.javanibble.oauth.v1.ClientCredentials;
import com.javanibble.oauth.v1.GrantType;
import com.javanibble.oauth.v1.TokenRequest;
import com.javanibble.oauth.v1.TokenResponse;

/** OAuth messages full of secrets, so the tests can check that they are hidden. */
public final class SampleTokens {

    public static final String CLIENT_SECRET = "s3cr3t-client";
    public static final String CODE = "auth-code-123";
    public static final String ACCESS_TOKEN = "eyJhbGciOi.access";

    private SampleTokens() {
    }

    /** An authorization-code request from "fintech-app" for two scopes. */
    public static TokenRequest codeRequest() {
        return TokenRequest.newBuilder()
                .setGrantType(GrantType.GRANT_TYPE_AUTHORIZATION_CODE)
                .setClient(ClientCredentials.newBuilder().setClientId("fintech-app").setClientSecret(CLIENT_SECRET))
                .addAllScopes(List.of("accounts", "payments"))
                .setCode(CODE)
                .setRedirectUri("https://fintech.example/callback")
                .build();
    }

    /** A bearer token response valid for an hour. */
    public static TokenResponse bearer() {
        return TokenResponse.newBuilder()
                .setAccessToken(ACCESS_TOKEN)
                .setTokenType("Bearer")
                .setExpiresIn(3_600)
                .setRefreshToken("refresh-456")
                .addScopes("accounts")
                .build();
    }
}
