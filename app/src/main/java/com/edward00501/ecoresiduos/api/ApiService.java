package com.edward00501.ecoresiduos.api;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface ApiService {
    /** Crea el registro, o lo reemplaza si el servidor ya tenía ese código. */
    @POST("residuos")
    Call<ResiduoResponse> guardar(@Body ResiduoRequest residuo);

    @DELETE("residuos/{codigo}")
    Call<Void> eliminar(@Path("codigo") String codigo);
}
