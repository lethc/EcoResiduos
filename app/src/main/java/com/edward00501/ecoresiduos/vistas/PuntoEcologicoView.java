package com.edward00501.ecoresiduos.vistas;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import android.widget.Space;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.edward00501.ecoresiduos.R;
import com.edward00501.ecoresiduos.modelo.TipoResiduo;

/** Los siete tachos en fila, repartidos de borde a borde: la parte dibujada del logo. */
public class PuntoEcologicoView extends LinearLayout {
    public PuntoEcologicoView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        setOrientation(HORIZONTAL);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        int ancho = getResources().getDimensionPixelSize(R.dimen.logo_tacho);
        for (TipoResiduo tipo : TipoResiduo.values()) {
            if (getChildCount() > 0) addView(new Space(contexto), new LayoutParams(0, 1, 1));
            TachoView tacho = new TachoView(contexto, null);
            tacho.setColor(ContextCompat.getColor(contexto, tipo.color));
            addView(tacho, new LayoutParams(ancho, LayoutParams.MATCH_PARENT));
        }
    }
}
