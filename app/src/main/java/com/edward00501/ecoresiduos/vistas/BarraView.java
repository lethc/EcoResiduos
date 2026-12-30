package com.edward00501.ecoresiduos.vistas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.edward00501.ecoresiduos.R;

/** Una barra horizontal que ocupa parte del ancho. */
public class BarraView extends View {
    private final Paint relleno = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borde = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float nivel;

    public BarraView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        borde.setStyle(Paint.Style.STROKE);
        borde.setStrokeWidth(getResources().getDisplayMetrics().density);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setColor(@ColorInt int color) {
        relleno.setColor(color);
        // Solo el blanco necesita borde para verse.
        borde.setColor(ColorUtils.calculateLuminance(color) > 0.85
                ? ContextCompat.getColor(getContext(), R.color.borde) : color);
        invalidate();
    }

    public void setNivel(float nivel) {
        this.nivel = nivel;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float medio = borde.getStrokeWidth() / 2;
        float ancho = Math.max(getWidth() * nivel, getHeight());
        float radio = getHeight() / 4f;
        canvas.drawRoundRect(medio, medio, ancho - medio, getHeight() - medio, radio, radio, relleno);
        canvas.drawRoundRect(medio, medio, ancho - medio, getHeight() - medio, radio, radio, borde);
    }
}
