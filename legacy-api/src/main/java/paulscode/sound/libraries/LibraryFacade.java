package paulscode.sound.libraries;

/**
 * The classes in this package exist so that mods compiled against the original Paulscode jars start: they keep the
 * original class, constructor, field and method descriptors. Nothing backs them, though - Harmonia has no OpenAL
 * library object to hand out - so every operation throws instead of quietly doing nothing or returning a value that
 * would send the caller down the wrong path.
 */
final class LibraryFacade {
    private LibraryFacade() {
    }

    static UnsupportedOperationException unsupported(String owner, String method) {
        return new UnsupportedOperationException(
                owner + "." + method + "() is not available: paulscode.sound.libraries is a compatibility façade that "
                        + "only keeps the original Paulscode signatures linkable. Drive audio through "
                        + "paulscode.sound.SoundSystem or the Harmonia API instead."
        );
    }
}
