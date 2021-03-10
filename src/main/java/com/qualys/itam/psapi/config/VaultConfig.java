package com.qualys.itam.psapi.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.cloud.vault.config.SecretBackendConfigurer;
import org.springframework.cloud.vault.config.VaultBootstrapPropertySourceConfiguration;
import org.springframework.cloud.vault.config.VaultConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Configuration
@AutoConfigureBefore(VaultBootstrapPropertySourceConfiguration.class)
@Slf4j
public class VaultConfig {

    @Value("#{'${spring.cloud.vault.application-name}'.split(',')}")
    private Set<String> secretPaths;

    @Value("${spring.cloud.vault.authentication}")
    private String authentication;
    @Bean("vaultConfigurer")
    public VaultConfigurer vaultConfigurer() {
        return new VaultConfigurer() {
            @Override
            public void addSecretBackends(SecretBackendConfigurer configurer) {

                /*if(authentication.equalsIgnoreCase("TOKEN")) {
                    configurer.registerDefaultGenericSecretBackends(true);
                    configurer.registerDefaultDiscoveredSecretBackends(false);
                    return;
                }*/
                for (String secretPath : secretPaths) {
                    configurer.add(secretPath);
                }

                configurer.registerDefaultKeyValueSecretBackends(false);
                configurer.registerDefaultDiscoveredSecretBackends(true);
            }
        };
    }
}