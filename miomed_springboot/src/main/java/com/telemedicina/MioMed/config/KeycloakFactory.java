package com.telemedicina.MioMed.config;

import jakarta.ws.rs.client.ClientBuilder;
import org.jboss.resteasy.client.jaxrs.ResteasyClient;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.stereotype.Component;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.cert.X509Certificate;

@Component
public class KeycloakFactory {

    public Keycloak createClient() {
        System.out.println("[KeycloakFactory] Richiesta istanza... Interrogo Vault...");
        ResteasyClient resteasyClient = buildTrustAllClient();

        return KeycloakBuilder.builder()
                .serverUrl("https://localhost:8443")
                .realm("master")
                .clientId("admin-cli")
                .username("admin")
                .resteasyClient(resteasyClient)
                .password(VaultManager.getInstance().getSecret("data", "Keycloak"))
                .build();
    }

    private ResteasyClient buildTrustAllClient() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() { return null; }
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                    }
            };

            SSLContext sc = SSLContext.getInstance("TLS");
            sc.init(null, trustAllCerts, new java.security.SecureRandom());

            return (ResteasyClient) ClientBuilder.newBuilder()
                    .sslContext(sc)
                    .hostnameVerifier((hostname, session) -> true)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Errore creazione client SSL Trust-All: " + e.getMessage(), e);
        }
    }
}