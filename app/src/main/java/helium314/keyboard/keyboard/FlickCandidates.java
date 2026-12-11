/*
 * SPDX-License-Identifier: GPL-3.0-only
 */

package helium314.keyboard.keyboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.SparseArray;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import helium314.keyboard.keyboard.internal.KeyDrawParams;
import helium314.keyboard.latin.SuggestedWords;
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo;

/**
 * Flick predictions: the current suggestions are shown above the key of their first letter, and
 * flicking up from that key commits the word. Holds the candidates (one per first letter) and the
 * geometry for drawing and hit-testing. All methods must be called on the UI thread.
 */
public final class FlickCandidates {
    private static final int MAX_CONSIDERED = SuggestedWords.MAX_SUGGESTIONS;
    /** Flick must end this far (in key heights) above where the finger went down. */
    private static final float MIN_RISE = 0.3f;
    private static final float TEXT_SIZE_RATIO = 0.6f;
    /** Longer words are shrunk to this many key widths so they don't run into the neighbours' words. */
    private static final float MAX_TEXT_WIDTH_RATIO = 1.0f;

    // next letter to type (lower case; the first letter if nothing is typed yet) -> best-ranked suggestion
    private static final SparseArray<SuggestedWordInfo> sCandidates = new SparseArray<>();
    private static final SparseArray<SuggestedWordInfo> sScratch = new SparseArray<>();

    private FlickCandidates() {}

    /** Rebuilds the candidates from the strip's suggestions. @return true if they changed. */
    public static boolean update(@NonNull final SuggestedWords words) {
        // keep the old candidates while a gesture is still being traced, the final words replace them
        if (words.mInputStyle == SuggestedWords.INPUT_STYLE_UPDATE_BATCH) return false;
        sScratch.clear();
        if (!words.isPunctuationSuggestions()) {
            // mid-word the candidates share the typed letters, so each goes above the key of the letter that comes next
            final String typed = words.mTypedWordInfo == null ? "" : words.mTypedWordInfo.mWord;
            final int typedLength = typed.codePointCount(0, typed.length());
            int considered = 0;
            for (int i = 0; i < words.size() && considered < MAX_CONSIDERED; i++) {
                final SuggestedWordInfo info = words.getInfo(i);
                final String word = info.mWord;
                if (info.isKindOf(SuggestedWordInfo.KIND_TYPED) || info.isKindOf(SuggestedWordInfo.KIND_HARDCODED)
                        || word.isEmpty() || info.isEmoji() || word.indexOf(' ') >= 0) { // phrases are not flicked
                    continue;
                }
                considered++;
                if (typedLength > 0 && (word.codePointCount(0, word.length()) <= typedLength
                        || !word.regionMatches(true, 0, typed, 0, typed.length()))) {
                    continue; // not a completion of what is typed (e.g. a correction)
                }
                final int next = word.codePointAt(word.offsetByCodePoints(0, typedLength));
                if (!Character.isLetter(next)) continue;
                final int letter = Character.toLowerCase(next);
                if (sScratch.indexOfKey(letter) < 0) sScratch.put(letter, info);
            }
        }
        return swapIfChanged();
    }

    /** @return true if there were candidates */
    public static boolean clear() {
        sScratch.clear();
        return swapIfChanged();
    }

    private static boolean swapIfChanged() {
        boolean same = sScratch.size() == sCandidates.size();
        for (int i = 0; same && i < sScratch.size(); i++) {
            same = sScratch.keyAt(i) == sCandidates.keyAt(i)
                    && sScratch.valueAt(i).mWord.equals(sCandidates.valueAt(i).mWord);
        }
        if (same) return false;
        sCandidates.clear();
        for (int i = 0; i < sScratch.size(); i++) {
            sCandidates.put(sScratch.keyAt(i), sScratch.valueAt(i));
        }
        return true;
    }

    /** The candidate shown above the key with this code (works for upper and lower case keys). */
    @Nullable
    public static SuggestedWordInfo get(final int keyCode) {
        if (sCandidates.size() == 0 || !Character.isLetter(keyCode)) return null;
        return sCandidates.get(Character.toLowerCase(keyCode));
    }

    /**
     * @param x x in keyboard coordinates
     * @param y y in keyboard coordinates
     * @param downX x of the touch-down in keyboard coordinates
     * @param downY y of the touch-down in keyboard coordinates
     * @return true if the pointer has moved up from where it went down far enough, and not too far sideways,
     * to count as a flick.
     */
    public static boolean isFlick(@NonNull final Key key, final int downX, final int downY, final int x, final int y) {
        return downY - y > MIN_RISE * key.getHeight() && Math.abs(x - downX) < key.getWidth();
    }

    /** Draws the candidates above their keys; {@code params} gives the colours and the base text size. */
    public static void draw(@NonNull final Canvas canvas, @NonNull final Keyboard keyboard,
            final int paddingLeft, final int paddingTop, @NonNull final Paint paint,
            @NonNull final KeyDrawParams params) {
        if (sCandidates.size() == 0) return;
        final float baseSize = params.mLetterSize * TEXT_SIZE_RATIO;
        paint.setAntiAlias(true);
        paint.setTypeface(params.mTypeface);
        paint.setColor(params.mHintLetterColor);
        paint.setTextAlign(Paint.Align.CENTER);
        for (final Key key : keyboard.getSortedKeys()) {
            if (!key.isEnabled() || key.isModifier()) continue;
            final SuggestedWordInfo info = get(key.getCode());
            if (info == null) continue;
            paint.setTextSize(baseSize);
            final float maxWidth = key.getDrawWidth() * MAX_TEXT_WIDTH_RATIO;
            final float width = paint.measureText(info.mWord);
            final float size = width > maxWidth ? baseSize * maxWidth / width : baseSize;
            paint.setTextSize(size);
            final float centerX = key.getDrawX() + paddingLeft + key.getDrawWidth() / 2f;
            final float keyTop = key.getY() + paddingTop;
            // text centre sits on the key's top edge; on the top row keep it inside the view
            final float baseline = Math.max(keyTop + size * 0.35f, size);
            canvas.drawText(info.mWord, centerX, baseline, paint);
        }
    }
}
