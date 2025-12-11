package com.example.miomed.Api;

import android.content.Context;
import java.security.cert.CertificateException;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class BackendClient {
    public static final String BACKEND_URL = "https://192.168.1.184:8444/";
    public static final String KEYCLOAK_URL = "https://192.168.1.184:8443/";
    private static Retrofit retrofitBackend = null;
    private static Retrofit retrofitKeycloak = null;

    public static BackendApiService getApiService(Context context) {
        if (retrofitBackend == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient unsafeClient = getUnsafeOkHttpClient();

            OkHttpClient authClient = unsafeClient.newBuilder()
                    .addInterceptor(logging)
                    .addInterceptor(new AuthInterceptor(context))
                    .authenticator(new TokenAuthenticator(context))
                    .build();

            retrofitBackend = new Retrofit.Builder()
                    .baseUrl(BACKEND_URL)
                    .client(authClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofitBackend.create(BackendApiService.class);
    }


    public static BackendApiService getKeycloakService(Context context) {
        if (retrofitKeycloak == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient unsafeClient = getUnsafeOkHttpClient();
            OkHttpClient keycloakClient = unsafeClient.newBuilder()
                    .addInterceptor(logging)
                    .build();

            retrofitKeycloak = new Retrofit.Builder()
                    .baseUrl(KEYCLOAK_URL)
                    .client(keycloakClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofitKeycloak.create(BackendApiService.class);
    }

    public static BackendApiService getKeycloakService() {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(KEYCLOAK_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        return retrofit.create(BackendApiService.class);
    }
    private static OkHttpClient getUnsafeOkHttpClient() {
        try {
            final TrustManager[] trustAllCerts = new TrustManager[] {
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {}
                        @Override
                        public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {}
                        @Override
                        public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[]{}; }
                    }
            };

            final SSLContext sslContext = SSLContext.getInstance("SSL");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            final SSLSocketFactory sslSocketFactory = sslContext.getSocketFactory();

            OkHttpClient.Builder builder = new OkHttpClient.Builder();
            builder.sslSocketFactory(sslSocketFactory, (X509TrustManager)trustAllCerts[0]);
            builder.hostnameVerifier((hostname, session) -> true);

            return builder.build();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}