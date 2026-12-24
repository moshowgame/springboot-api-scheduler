package com.software.dev.config;

import com.ulisesbocchio.jasyptspringboot.configuration.StringEncryptorBuilder;
import com.ulisesbocchio.jasyptspringboot.properties.JasyptEncryptorConfigurationProperties;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * 环境变量值加解密器：复用 jasypt 的配置（jasypt.encryptor.*），
 * 使用独立的 bean 名，避免影响 jasypt 对配置文件 ENC(...) 密文的自动解密。
 */
@Configuration
public class EnvCryptoConfig {

    @Bean("envStringEncryptor")
    public StringEncryptor envStringEncryptor(ConfigurableEnvironment environment) {
        JasyptEncryptorConfigurationProperties properties =
                JasyptEncryptorConfigurationProperties.bindConfigProps(environment);
        return new StringEncryptorBuilder(properties, "jasypt.encryptor").build();
    }
}
