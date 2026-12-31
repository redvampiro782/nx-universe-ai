package com.nxuniverse.ai;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Universo de esferas: cada esfera é uma área de conhecimento.
 * O tamanho representa quanto conhecimento ela guarda; as linhas são os
 * flashes semânticos reais gravados na memória.
 */
public class UniverseView extends View {
    public interface OnSphereTap { void onTap(Db.Sphere sphere); }

    private List<Db.Sphere> spheres = new ArrayList<>();
    private List<Db.Flash> flashes = new ArrayList<>();
    private final float[][] pos = new float[64][3]; // x, y, raio (relativos)
    private final float[][] stars = new float[140][3];
    private OnSphereTap listener;
    private long start = System.currentTimeMillis();
    private boolean thinking = false;

    public UniverseView(Context c) {
        super(c);
        Random r = new Random(42);
        for (int i = 0; i < stars.length; i++) {
            stars[i][0] = r.nextFloat(); stars[i][1] = r.nextFloat(); stars[i][2] = 0.6f + r.nextFloat() * 1.8f;
        }
    }
    public void setData(List<Db.Sphere> s, List<Db.Flash> f) {
        spheres = s; flashes = f; layoutSpheres();
        int total = 0;
        for (Db.Sphere sp : s) total += sp.count;
        setContentDescription("Universo NX com " + s.size() + " esferas, " + total
                + " conhecimentos e " + f.size() + " cordas de conhecimento. Toque numa esfera para abrir.");
        invalidate();
    }
    public void setOnSphereTap(OnSphereTap l) { listener = l; }
    public void setThinking(boolean t) { thinking = t; invalidate(); }

    private void layoutSpheres() { layoutSpheres(0); }
    private void layoutSpheres(double rotation) {
        int n = Math.min(spheres.size(), 64);
        int maxCount = 1;
        for (Db.Sphere s : spheres) maxCount = Math.max(maxCount, s.count);
        for (int i = 0; i < n; i++) {
            double angle = (Math.PI * 2 * i) / Math.max(1, n) - Math.PI / 2 + rotation;
            // três anéis vivos: novas/pequenas por fora, fortes mais perto do núcleo
            double ring = (i % 3 == 0) ? 0.30 : (i % 3 == 1) ? 0.38 : 0.455;
            pos[i][0] = (float) (0.5 + Math.cos(angle) * ring);
            pos[i][1] = (float) (0.5 + Math.sin(angle) * ring * 0.92);
            float growth = (float) Math.sqrt((double) spheres.get(i).count / maxCount);
            pos[i][2] = 0.045f + growth * 0.045f;
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float unit = Math.min(w, h);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // fundo espacial
        p.setShader(new RadialGradient(w / 2f, h / 2f, unit * 0.75f,
                new int[]{0xFF0B1E3A, 0xFF050A18, 0xFF02040C},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, p);
        p.setShader(null);
        long now = System.currentTimeMillis();
        float t = (now - start) / 1000f;
        // órbita viva: as esferas giram sozinhas, infinitamente
        layoutSpheres(t * 0.03);
        for (int i = 0; i < stars.length; i++) {
            float tw = 0.45f + 0.55f * (float) Math.abs(Math.sin(t * 0.7 + i));
            p.setColor(Color.argb((int) (160 * tw), 190, 220, 255));
            canvas.drawCircle(stars[i][0] * w, stars[i][1] * h, stars[i][2], p);
        }

        int n = Math.min(spheres.size(), 64);
        // flashes semânticos (conexões reais da memória)
        for (Db.Flash f : flashes) {
            int ia = indexOf(f.a), ib = indexOf(f.b);
            if (ia < 0 || ib < 0) continue;
            float x1 = pos[ia][0] * w, y1 = pos[ia][1] * h;
            float x2 = pos[ib][0] * w, y2 = pos[ib][1] * h;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.4f + (float) f.strength * 1.6f);
            p.setColor(Color.argb(70 + (int) (f.strength * 60), 80, 190, 255));
            canvas.drawLine(x1, y1, x2, y2, p);
            // conhecimento viajando nos DOIS sentidos pela corda:
            // todas as esferas mandam e todas recebem, inclusive as novas.
            float phase = (t * 0.35f + (f.id % 10) / 10f) % 1f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(220, 160, 230, 255));
            canvas.drawCircle(x1 + (x2 - x1) * phase, y1 + (y2 - y1) * phase, 3.2f, p);
            float back = 1f - ((t * 0.35f + (f.id % 7) / 7f) % 1f);
            p.setColor(Color.argb(220, 255, 213, 128));
            canvas.drawCircle(x1 + (x2 - x1) * back, y1 + (y2 - y1) * back, 3.2f, p);
        }
        p.setStyle(Paint.Style.FILL);

        // núcleo central de inteligência
        float pulse = thinking ? 1f + 0.16f * (float) Math.sin(t * 6) : 1f + 0.05f * (float) Math.sin(t * 1.6);
        float coreR = unit * 0.085f * pulse;
        p.setShader(new RadialGradient(w / 2f, h / 2f, coreR * 2.4f,
                new int[]{0xFFB3E5FC, 0xFF29B6F6, 0x0029B6F6},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(w / 2f, h / 2f, coreR * 2.4f, p);
        p.setShader(null);
        p.setColor(0xFFE1F5FE);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(unit * 0.030f);
        p.setFakeBoldText(true);
        canvas.drawText("NX", w / 2f, h / 2f + unit * 0.011f, p);
        p.setFakeBoldText(false);

        // esferas
        for (int i = 0; i < n; i++) {
            Db.Sphere s = spheres.get(i);
            float cx = pos[i][0] * w, cy = pos[i][1] * h;
            float r = pos[i][2] * unit * (1f + 0.03f * (float) Math.sin(t * 1.3 + i * 1.7));
            int base = s.color;
            p.setShader(new RadialGradient(cx - r * 0.35f, cy - r * 0.35f, r * 1.9f,
                    new int[]{lighten(base), base, darken(base)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.6f);
            p.setColor(Color.argb(150, 170, 225, 255));
            canvas.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            p.setTextSize(Math.max(20f, unit * 0.026f));
            p.setFakeBoldText(true);
            canvas.drawText(String.valueOf(s.count), cx, cy + unit * 0.009f, p);
            p.setFakeBoldText(false);
            p.setTextSize(Math.max(18f, unit * 0.024f));
            p.setColor(0xFFD6EEFF);
            String label = s.name.length() > 16 ? s.name.substring(0, 15) + "…" : s.name;
            float labelWidth = p.measureText(label);
            float labelX = Math.max(labelWidth / 2 + 4, Math.min(w - labelWidth / 2 - 4, cx));
            // alterna nome acima/abaixo para reduzir colisão entre vizinhas
            float labelY = (i % 2 == 0) ? cy + r + unit * 0.032f : cy - r - unit * 0.014f;
            labelY = Math.max(unit * 0.03f, Math.min(h - 6, labelY));
            p.setShadowLayer(6f, 0f, 2f, 0xCC000000);
            canvas.drawText(label, labelX, labelY, p);
            p.clearShadowLayer();
        }
        postInvalidateDelayed(50);
    }

    private int indexOf(long id) {
        for (int i = 0; i < spheres.size() && i < 64; i++) if (spheres.get(i).id == id) return i;
        return -1;
    }
    private int lighten(int c) {
        return Color.rgb(Math.min(255, Color.red(c) + 90), Math.min(255, Color.green(c) + 90), Math.min(255, Color.blue(c) + 90));
    }
    private int darken(int c) {
        return Color.rgb(Color.red(c) / 3, Color.green(c) / 3, Math.min(255, Color.blue(c) / 2 + 30));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP && listener != null) {
            int w = getWidth(), h = getHeight();
            float unit = Math.min(w, h);
            int n = Math.min(spheres.size(), 64);
            float minTouch = 48f * getResources().getDisplayMetrics().density / 2f;
            int best = -1; double bestDist = Double.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                float cx = pos[i][0] * w, cy = pos[i][1] * h, r = pos[i][2] * unit;
                float dx = e.getX() - cx, dy = e.getY() - cy;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist <= Math.max(r + 26, minTouch) && dist < bestDist) {
                    bestDist = dist; best = i;
                }
            }
            if (best >= 0) { listener.onTap(spheres.get(best)); return true; }
        }
        return true;
    }
}
