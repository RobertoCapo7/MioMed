package com.telemedicina.MioMed.config;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.core5.ssl.SSLContextBuilder;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.vault.authentication.SimpleSessionManager;
import org.springframework.vault.authentication.TokenAuthentication;
import org.springframework.vault.client.VaultEndpoint;
import org.springframework.vault.core.VaultTemplate;
import org.springframework.vault.support.VaultResponseSupport;
import org.springframework.web.client.RestTemplate;

import javax.net.ssl.SSLContext;
import java.util.Map;

public class VaultManager {

    private static VaultManager instance;
    private VaultTemplate vaultTemplate;
    private static final String VAULT_HOST = "localhost";
    private static final int VAULT_PORT = 8200;
    private static final String SCHEME = "https";
    private static final String CONTEXT = "MioMedSecret";

    private VaultManager() {}

    public static synchronized VaultManager getInstance() {
        if (instance == null) {
            instance = new VaultManager();
        }
        return instance;
    }

    public void init(String token) throws Exception {
        VaultEndpoint endpoint = VaultEndpoint.create(VAULT_HOST, VAULT_PORT);
        endpoint.setScheme(SCHEME);

        RestTemplate restTemplate = createInsecureRestTemplate();
        ClientHttpRequestFactory factory = restTemplate.getRequestFactory();

        SimpleSessionManager sessionManager = new SimpleSessionManager(new TokenAuthentication(token));

        this.vaultTemplate = new VaultTemplate(endpoint, factory, sessionManager);

        try {
            var response = this.vaultTemplate.read("auth/token/lookup-self");

            if (response == null) {
                throw new Exception("Risposta vuota da Vault: Token non riconosciuto.");
            }

            System.out.println("Token verificato con successo.");

        } catch (Exception e) {
            throw new Exception("Token Vault non valido o scaduto");
        }

        System.out.println("VaultManager inizializzato su " + SCHEME + "://" + VAULT_HOST + ":" + VAULT_PORT);
    }

    public String getSecret(String key, String pathSecret) {
        if (vaultTemplate == null) {
            throw new IllegalStateException("VaultManager non inizializzato! Chiama init(token) prima.");
        }

        try {
            String path =  CONTEXT + "/data/" + pathSecret;
            System.out.println("Leggo da Vault path: " + path);
            VaultResponseSupport<Map> response = vaultTemplate.read(path, Map.class);

            if (response != null && response.getData() != null) {
                Map<String, Object> innerData = (Map<String, Object>) response.getData().get("data");

                if (innerData != null && innerData.containsKey(key)) {
                    return innerData.get(key).toString();
                }
            }
            throw new RuntimeException("Chiave '" + key + "' non trovata nel path: " + path);

        } catch (Exception e) {
            throw new RuntimeException("Errore lettura Vault: " + e.getMessage(), e);
        }
    }

    private RestTemplate createInsecureRestTemplate() throws Exception {
        SSLContext sslContext = SSLContextBuilder.create()
                .loadTrustMaterial((chain, authType) -> true)
                .build();

        CloseableHttpClient httpClient = HttpClients.custom()
                .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                        .setSSLSocketFactory(SSLConnectionSocketFactoryBuilder.create()
                                .setSslContext(sslContext)
                                .setHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                                .build())
                        .build())
                .build();

        return new RestTemplate(new HttpComponentsClientHttpRequestFactory(httpClient));
    }
}