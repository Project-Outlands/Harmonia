package top.outlands.harmonia.api.audio;

public record AudioVelocity(float x, float y, float z) {
    public static final AudioVelocity ZERO = new AudioVelocity(0.0F, 0.0F, 0.0F);

    public AudioVelocity {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
            throw new IllegalArgumentException("velocity components must be finite");
        }
    }
}
