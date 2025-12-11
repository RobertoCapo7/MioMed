package com.telemedicina.MioMed.config;

import com.telemedicina.MioMed.config.VaultManager;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.Ssl;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Configuration;

import java.net.URL;

@Configuration
public class ServerConfig implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {

    @Override
    public void customize(TomcatServletWebServerFactory factory) {
        System.out.println("Avvio Web Server... Recupero password SSL da Vault...");
        URL keystoreUrl = this.getClass().getClassLoader().getResource("springboot.p12");
        if (keystoreUrl == null) {
            throw new RuntimeException("Errore critico: File 'springboot.p12' non trovato nel classpath!");
        }
        Ssl ssl = new Ssl();
        ssl.setEnabled(true);
        ssl.setKeyStore("classpath:springboot.p12");
        ssl.setKeyStore(keystoreUrl.toString());
        ssl.setKeyStoreType("PKCS12");
        ssl.setKeyAlias("springboot");
        ssl.setKeyStorePassword(VaultManager.getInstance().getSecret("data","Keystore"));

        factory.setSsl(ssl);
        factory.setPort(8444);

        System.out.println("SSL Configurato. Tomcat start.");
    }
}