package com.rizki.aibackend.client;

public interface AiProviderClient {

    String providerName();

    AiProviderResponse generate(AiProviderRequest request);
}
