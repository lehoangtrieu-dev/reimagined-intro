package noobtrieu.reimaginedintro.client.pack;

import com.google.gson.annotations.SerializedName;

public record TitleAnimationSettings(
    int columns, int rows, int frames, int fps,
    int width, int height,
    @SerializedName("offset_x") int offsetX,
    @SerializedName("offset_y") int offsetY,
    @SerializedName("start_ms") int startMs,
    @SerializedName("handoff_ms") int handoffMs,
    @SerializedName("blend_ms") int blendMs
) {
    public boolean isValid(long duration) {
        return columns > 0 && rows > 0 && frames > 0 && frames <= (long) columns * rows
            && fps > 0 && fps <= 120 && width > 0 && height > 0
            && startMs >= 0 && handoffMs > startMs && blendMs >= 0
            && (long) handoffMs + blendMs <= duration;
    }

    public int frameAt(long elapsed) {
        long raw = (elapsed - startMs) * fps / 1000L;
        if (raw <= 0L) return 0;
        if (raw >= frames - 1) return frames - 1;
        return (int) raw;
    }

    public float blendAt(long elapsed) {
        if (elapsed < handoffMs) return 0.0f;
        if (blendMs == 0) return 1.0f;
        float t = Math.max(0.0f, Math.min(1.0f, (elapsed - handoffMs) / (float) blendMs));
        return t * t * (3 - 2 * t);
    }
}
