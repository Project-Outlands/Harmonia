package top.outlands.harmonia.api.audio;

public record AudioPosition(float x, float y, float z) {
    public static final AudioPosition ZERO = new AudioPosition(0.0F, 0.0F, 0.0F);

    public AudioPosition {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
            throw new IllegalArgumentException("position components must be finite");
        }
    }
}
