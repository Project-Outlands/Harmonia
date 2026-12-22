package top.outlands.harmonia.api.audio;

public record RolloffModel(float factor) {
    public RolloffModel {
        if (!Float.isFinite(factor) || factor < 0.0F) {
            throw new IllegalArgumentException("rolloff factor must be finite and non-negative");
        }
    }

    public static final RolloffModel DEFAULT = new RolloffModel(1.0F);
}
