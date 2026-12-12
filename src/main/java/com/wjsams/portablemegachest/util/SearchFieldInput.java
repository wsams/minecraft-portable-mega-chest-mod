package com.wjsams.portablemegachest.util;

/**
 * Pure key-policy for mega GUI search/passcode fields (vanilla creative-search pattern).
 * <p>
 * While a field can consume input, non-Escape keys must be consumed by the screen so overlay
 * mods (e.g. JEI bookmark = {@code A}) cannot run a post-{@code keyPressed} handler that
 * suppresses the following {@code charTyped}. Escape must <em>not</em> be consumed so
 * {@code super.keyPressed} can still close the container.
 */
public final class SearchFieldInput {
    private SearchFieldInput() {}

    /**
     * @param fieldCanConsumeInput {@code EditBox.canConsumeInput()} (active + focused + editable)
     * @param editBoxHandledKey    whether the box already handled the key (arrows, backspace, …)
     * @param isEscape             whether the event is Escape
     * @return {@code true} if the screen should return true from {@code keyPressed} without
     *         calling {@code super}; {@code false} to fall through (including Escape-to-close)
     */
    public static boolean shouldConsumeKeyPress(
            boolean fieldCanConsumeInput,
            boolean editBoxHandledKey,
            boolean isEscape) {
        if (!fieldCanConsumeInput) {
            return false;
        }
        if (editBoxHandledKey) {
            return true;
        }
        return !isEscape;
    }
}
