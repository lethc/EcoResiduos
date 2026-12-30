package com.edward00501.ecoresiduos.vistas;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.edward00501.ecoresiduos.R;

/** Un tacho de vaivén del color de la norma, lleno hasta cierto nivel. */
public class TachoView extends View {
    private final Paint relleno = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint contorno = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path cuerpo = new Path();
    private final Path tapa = new Path();
    private final Path boca = new Path();
    // Medidas del dibujo; las mismas del icono de la app.
    static final float ANCHO = 15;
    static final float ALTO = 38.5f;
    private static final float BASE_TAPA = 13.5f;

    @ColorInt private int color;
    private float nivel = 1;

    public TachoView(Context contexto, @Nullable AttributeSet atributos) {
        super(contexto, atributos);
        try (TypedArray a = contexto.obtainStyledAttributes(atributos, R.styleable.TachoView)) {
            color = a.getColor(R.styleable.TachoView_tachoColor, ContextCompat.getColor(contexto, R.color.verde));
        }
        contorno.setStyle(Paint.Style.STROKE);
        contorno.setStrokeJoin(Paint.Join.ROUND);

        tapa.moveTo(0, 11.5f);
        tapa.lineTo(0, 7.5f);
        tapa.quadTo(0, 0, 7.5f, 0);
        tapa.quadTo(ANCHO, 0, ANCHO, 7.5f);
        tapa.lineTo(ANCHO, 11.5f);
        tapa.close();
        boca.addRoundRect(3.4f, 4.6f, 11.6f, 8.6f, 1.4f, 1.4f, Path.Direction.CW);
        cuerpo.moveTo(0, BASE_TAPA);
        cuerpo.lineTo(ANCHO, BASE_TAPA);
        cuerpo.lineTo(14.2f, 36.4f);
        cuerpo.quadTo(14.1f, ALTO, 12, ALTO);
        cuerpo.lineTo(3, ALTO);
        cuerpo.quadTo(0.9f, ALTO, 0.8f, 36.4f);
        cuerpo.close();
        // El texto que lo acompaña ya dice qué residuo es.
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setColor(@ColorInt int color) {
        this.color = color;
        invalidate();
    }

    /** De 0, vacío, a 1, lleno. */
    public void setNivel(float nivel) {
        this.nivel = Math.max(0, Math.min(1, nivel));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // El dibujo se centra en el espacio disponible, con lugar para el contorno.
        float escala = Math.min(getWidth() / (ANCHO + 2), getHeight() / (ALTO + 2));
        canvas.save();
        canvas.translate((getWidth() - ANCHO * escala) / 2, (getHeight() - ALTO * escala) / 2);
        canvas.scale(escala, escala);
        contorno.setStrokeWidth(getResources().getDisplayMetrics().density / escala);

        // El blanco no se distingue del fondo: necesita un contorno y un vacío más oscuros.
        boolean claro = ColorUtils.calculateLuminance(color) > 0.85;
        int borde = claro ? ContextCompat.getColor(getContext(), R.color.borde) : color;
        int vacio = claro ? ContextCompat.getColor(getContext(), R.color.linea) : ColorUtils.blendARGB(color, Color.WHITE, 0.82f);

        relleno.setColor(vacio);
        canvas.drawPath(cuerpo, relleno);
        if (nivel > 0) {
            // Algo de contenido siempre se ve, aunque sea poco al lado de los demás.
            float alto = (ALTO - BASE_TAPA) * Math.max(0.1f, nivel);
            canvas.save();
            canvas.clipPath(cuerpo);
            relleno.setColor(color);
            canvas.drawRect(0, ALTO - alto, ANCHO, ALTO, relleno);
            canvas.restore();
        }
        contorno.setColor(borde);
        canvas.drawPath(cuerpo, contorno);
        relleno.setColor(color);
        canvas.drawPath(tapa, relleno);
        canvas.drawPath(tapa, contorno);
        relleno.setColor(claro ? borde : Color.WHITE);
        canvas.drawPath(boca, relleno);
        canvas.restore();
    }
}
