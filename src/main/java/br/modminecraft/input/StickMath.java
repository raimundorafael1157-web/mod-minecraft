package br.modminecraft.input;

/** Tratamento dos analógicos: zona morta radial com reescala, para não haver salto ao sair dela. */
public final class StickMath {
    public static final float DEFAULT_DEAD_ZONE = 0.15F;
    public static final float MAX_DEAD_ZONE = 0.40F;
    public static final float DEFAULT_SENSITIVITY = 1.0F;
    public static final float MIN_SENSITIVITY = 0.25F;
    public static final float MAX_SENSITIVITY = 2.0F;
    /** Giro com o analógico no máximo e sensibilidade de 100%. */
    public static final float LOOK_DEGREES_PER_SECOND = 200.0F;

    public record Axis2(float x, float y) {
        public static final Axis2 ZERO = new Axis2(0, 0);

        public float length() {
            return (float) Math.sqrt(x * x + y * y);
        }

        public boolean isZero() {
            return x == 0 && y == 0;
        }
    }

    private StickMath() {}

    public static Axis2 applyDeadZone(float x, float y, float deadZone) {
        float dz = Math.max(0, Math.min(MAX_DEAD_ZONE, deadZone));
        float length = (float) Math.sqrt(x * x + y * y);
        if (!(length > dz)) {
            return Axis2.ZERO;
        }
        float scaled = Math.min(1.0F, (length - dz) / (1.0F - dz));
        return new Axis2(x / length * scaled, y / length * scaled);
    }

    /** Graus a girar neste quadro. Curva quadrática: precisão perto do centro, velocidade na borda. */
    public static Axis2 lookDelta(Axis2 stick, float sensitivity, float seconds) {
        float s = Math.max(MIN_SENSITIVITY, Math.min(MAX_SENSITIVITY, sensitivity));
        float k = stick.length() * LOOK_DEGREES_PER_SECOND * s * seconds;
        return new Axis2(stick.x() * k, stick.y() * k);
    }
}
