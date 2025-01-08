package com.qualys.itam.psapi.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.cloud.vault.config.PropertyNameTransformer;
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

    @Value("#{'${spring.cloud.vault.dynamic-secret-path}'.split(',')}")
    private Set<String> dynamicSecretPaths;

    @Value("${spring.cloud.vault.dynamic-secret-enabled}")
    private boolean dynamicSecretEnabled;
    @Bean("vaultConfigurer")
    public VaultConfigurer vaultConfigurer() {
        return new VaultConfigurer() {
            @Override
            public void addSecretBackends(SecretBackendConfigurer configurer) {

                if (dynamicSecretEnabled) {
                    log.info("Dynamic Secret Enabled: {} ", dynamicSecretEnabled);
                    for (String path : dynamicSecretPaths) {
                        PropertyNameTransformer propertyNameTransformer = new PropertyNameTransformer();
                        if (path.endsWith("grc_user")) {
                            propertyNameTransformer.addKeyTransformation("password", "spring.datasource.password");
                            propertyNameTransformer.addKeyTransformation("username", "spring.datasource.username");
                            configurer.add(path, propertyNameTransformer);
                        }
                    }
                }
                for (String secretPath : secretPaths) {
                    configurer.add(secretPath);
                }
                configurer.registerDefaultKeyValueSecretBackends(false);
                configurer.registerDefaultDiscoveredSecretBackends(true);
            }
        };
    }
}