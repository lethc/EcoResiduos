package com.edward00501.ecoresiduos.reportes;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.edward00501.ecoresiduos.modelo.Filtro;

import java.time.LocalDate;

/** El filtro que comparten la pantalla de reportes y la hoja de filtros. */
public class ReporteViewModel extends ViewModel {
    /** Empieza con lo que va del mes. */
    public final MutableLiveData<Filtro> filtro = new MutableLiveData<>(
            Filtro.entre(LocalDate.now().withDayOfMonth(1), LocalDate.now()));
}
