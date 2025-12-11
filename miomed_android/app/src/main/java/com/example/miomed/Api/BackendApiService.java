package com.example.miomed.Api;

import com.example.miomed.Model.Clinical;
import com.example.miomed.RequestResponse.DoctorRequest;
import com.example.miomed.RequestResponse.EmailRequest;
import com.example.miomed.RequestResponse.KeycloakTokenResponse;
import com.example.miomed.Model.ClinicalData;
import com.example.miomed.Model.Dottore;
import com.example.miomed.Model.PatientProfileData;
import com.example.miomed.Model.Paziente;
import com.example.miomed.Model.Referto;
import com.example.miomed.Model.RichiestaVisitaDottore;
import com.example.miomed.Model.RichiestaVisitaPaziente;
import com.example.miomed.Model.Visita;
import com.example.miomed.RequestResponse.RegisterRequest;
import com.example.miomed.RequestResponse.ResponseRequestDoctor;
import com.example.miomed.Model.UploadedFile;
import com.example.miomed.RequestResponse.VisitRequest;
import java.util.List;
import java.util.Map;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface BackendApiService {

    @FormUrlEncoded
    @POST("realms/mio_med/protocol/openid-connect/token")
    Call<KeycloakTokenResponse> loginWithKeycloak(
            @Field("client_id") String clientId,
            @Field("username") String username,
            @Field("password") String password,
            @Field("grant_type") String grantType,
            @Field("totp") String totp
    );

    @FormUrlEncoded
    @POST("realms/mio_med/protocol/openid-connect/token")
    Call<KeycloakTokenResponse> refreshToken(
                                              @Field("grant_type") String grantType,
                                              @Field("client_id") String clientId,
                                              @Field("refresh_token") String refreshToken
    );

    @POST("realms/mio_med/login-actions/reset-credentials")
    @FormUrlEncoded
    Call<Void> resetPasswordEmail(
            @Path("realm") String realm,
            @Field("client_id") String clientId,
            @Field("username") String username
    );

    @POST("users/reset-password-email")
    Call<Void> requestPasswordResetEmail();

    @POST("users/register")
    Call<Void> registerUser(@Body RegisterRequest request);

    @POST("users/logout")
    Call<Void> logoutUser();

    @GET("/doctors/pazienti")
    Call<List<Paziente>> getMyPazienti();

    @POST("/doctors/cartella")
    Call<Clinical> getCartellaByPaziente(@Body Clinical request);

    @POST("/doctors/referti")
    Call<List<Referto>> getRefertiByPaziente(@Body Clinical request);

    @Multipart
    @POST("doctors/request")
    Call<Void> uploadDoctorRequest(
            @Part("nome") RequestBody nome,
            @Part("cognome") RequestBody cognome,
            @Part("email") RequestBody email,
            @Part("specializzazione") RequestBody specializzazione,
            @Part("indirizzo") RequestBody indirizzo,
            @Part("numeroOrdine") RequestBody numeroOrdine,
            @Part("provincia") RequestBody provincia,
            @Part MultipartBody.Part documento,
            @Part MultipartBody.Part curriculum,
            @Part MultipartBody.Part photo
    );

    @GET("profile/personal/data")
    Call<PatientProfileData> getPatientProfile();

    @DELETE("profile/files/{fileId}")
    Call<Void> deleteReferto(@Path("fileId") String fileId);
    @GET("doctors/search")
    Call<List<Dottore>> searchDoctors(@Query("query") String query);

    @GET("admin/pending")
    Call<List<DoctorRequest>> getPendingRequests();

    @POST("admin/response_doctor_request")
    Call<Void> response_request(@Body ResponseRequestDoctor request);

    @POST("admin/documento")
    Call<ResponseBody> downloadDocumento(@Body EmailRequest request);

    @POST("doctors/curriculum")
    Call<ResponseBody> downloadCurriculum(@Body EmailRequest request);

    @POST("admin/curriculum")
    Call<ResponseBody> downloadCurriculumAdmin(@Body EmailRequest request);

    @GET("/doctors/visite")
    Call<List<RichiestaVisitaDottore>> getRichiesteVisite();

    @POST("/doctors/visite/{id}/action")
    Call<RichiestaVisitaPaziente> updateRichiestaStatus(@Path("id") Long richiestaId, @Body Map<String, String> actionBody);
    @DELETE("users/delete")
    Call<Void> deleteMyAccount();

    @GET("profile/clinic/data")
    Call<ClinicalData> getClinicalData();

    @POST("profile/clinic/data")
    Call<Void> saveClinicalData(@Body ClinicalData data);

    @GET("profile/files")
    Call<List<UploadedFile>> getUploadedFiles();
    @Multipart
    @POST("profile/files/upload")
    Call<Void> uploadReferto(@Part MultipartBody.Part file);

    @Multipart
    @POST("/doctors/referto/upload")
    Call<Void> uploadRefertoDottore(
            @Part MultipartBody.Part file,
            @Part("codiceFiscale") RequestBody codiceFiscale
    );

    @GET("profile/files/{fileId}/download")
    Call<ResponseBody> downloadReferto(@Path("fileId") String fileId);

    @GET("/doctors/referto/download/{fileId}")
    Call<ResponseBody> downloadRefertoDottore(@Path("fileId") String id);

    @GET("profile/visite")
    Call<List<Visita>> getVisitePaziente();

    @POST("profile/prenota")
    Call<ResponseBody> sendVisitRequest(@Body VisitRequest request);
}