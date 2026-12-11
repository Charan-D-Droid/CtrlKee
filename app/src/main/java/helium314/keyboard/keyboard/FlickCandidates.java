/*
 * SPDX-License-Identifier: GPL-3.0-only
 */

package helium314.keyboard.keyboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.SparseArray;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import helium314.keyboard.keyboard.internal.KeyDrawParams;
import helium314.keyboard.latin.SuggestedWords;
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo;
import helium314.keyboard.latin.dictionary.Dictionary;

/**
 * Flick predictions: words that continue the sentence are shown above the letter key they start with, and
 * flicking up from that key inserts them. Between words these are next-word predictions, often several words
 * long (see {@link SuggestedWords#mPhrases}); while a word is being typed they are completions of it, filed
 * under the next letter to type. The suggestion strip is not affected. All methods must be called on the UI thread.
 */
public final class FlickCandidates {
    private static final int MAX_CONSIDERED = SuggestedWords.MAX_SUGGESTIONS;
    /** Flick must end this far (in key heights) above where the finger went down. */
    private static final float MIN_RISE = 0.3f;
    private static final float TEXT_SIZE_RATIO = 0.6f;
    /** Single words are shrunk to this many key widths, multi-word phrases may be wider. */
    private static final float MAX_WORD_WIDTH_RATIO = 2.0f;
    private static final float MAX_PHRASE_WIDTH_RATIO = 3.2f;
    private static final float MIN_GAP_PX = 6f;

    // key letter (lower case) -> candidate, in ranking order
    private static final SparseArray<SuggestedWordInfo> sCandidates = new SparseArray<>();
    private static final ArrayList<Integer> sRanking = new ArrayList<>();
    // what is drawn over the key; differs from the committed word when the typed word is committed together with it
    private static final SparseArray<String> sDisplay = new SparseArray<>();
    private static final SparseArray<SuggestedWordInfo> sScratch = new SparseArray<>();
    private static final SparseArray<String> sScratchDisplay = new SparseArray<>();
    private static final ArrayList<Integer> sScratchRanking = new ArrayList<>();
    // letters whose candidate did not fit without overlapping a better-ranked one at the last draw
    private static final SparseArray<Boolean> sHidden = new SparseArray<>();
    private static final ArrayList<RectF> sDrawn = new ArrayList<>();

    private FlickCandidates() {}

    /** Rebuilds the candidates from the new suggestions. @return true if they changed. */
    public static boolean update(@NonNull final SuggestedWords words) {
        // keep the old candidates while a gesture is still being traced, the final words replace them
        if (words.mInputStyle == SuggestedWords.INPUT_STYLE_UPDATE_BATCH) return false;
        sScratch.clear();
        sScratchDisplay.clear();
        sScratchRanking.clear();
        if (!words.isPunctuationSuggestions()) {
            final String typed = words.mTypedWordInfo == null ? "" : words.mTypedWordInfo.mWord;
            final boolean hasPhrases = words.mPhrases != null && !words.mPhrases.isEmpty();
            if (typed.isEmpty() && hasPhrases) {
                fill(words.mPhrases, "");
            } else {
                // the typed word is complete: the words that may follow it come first, then completions of the typed word
                if (hasPhrases) fillContinuations(words.mPhrases, typed);
                final ArrayList<SuggestedWordInfo> list = new ArrayList<>(words.size());
                for (int i = 0; i < words.size(); i++) list.add(words.getInfo(i));
                fill(list, typed);
            }
        }
        return swapIfChanged();
    }

    /** Phrases of the form "typed next ..." go over the key of the first letter of what follows the typed word. */
    private static void fillContinuations(@NonNull final List<SuggestedWordInfo> phrases, @NonNull final String typed) {
        final String prefix = typed + " ";
        for (final SuggestedWordInfo info : phrases) {
            if (!info.mWord.startsWith(prefix) || info.mWord.length() <= prefix.length()) continue;
            final String rest = info.mWord.substring(prefix.length());
            final int first = rest.codePointAt(0);
            if (!Character.isLetter(first)) continue;
            put(Character.toLowerCase(first), info, rest);
        }
    }

    private static void put(final int letter, @NonNull final SuggestedWordInfo info, @NonNull final String display) {
        if (sScratch.indexOfKey(letter) >= 0) return;
        sScratch.put(letter, info);
        sScratchDisplay.put(letter, display);
        sScratchRanking.add(letter);
    }

    private static void fill(@NonNull final List<SuggestedWordInfo> infos, @NonNull final String typed) {
        // mid-word the candidates share the typed letters, so each goes above the key of the letter that comes next
        final int typedLength = typed.codePointCount(0, typed.length());
        int considered = 0;
        for (int i = 0; i < infos.size() && considered < MAX_CONSIDERED; i++) {
            final SuggestedWordInfo info = infos.get(i);
            final String word = info.mWord;
            if (info.isKindOf(SuggestedWordInfo.KIND_TYPED) || info.isKindOf(SuggestedWordInfo.KIND_HARDCODED)
                    || word.isEmpty() || info.isEmoji()) {
                continue;
            }
            considered++;
            if (typedLength > 0 && (word.indexOf(' ') >= 0 || word.codePointCount(0, word.length()) <= typedLength
                    || !word.regionMatches(true, 0, typed, 0, typed.length()))) {
                continue; // not a completion of what is typed (e.g. a correction)
            }
            final int next = word.codePointAt(word.offsetByCodePoints(0, typedLength));
            if (!Character.isLetter(next)) continue;
            final int letter = Character.toLowerCase(next);
            put(letter, info, word);
        }
    }

    /** @return true if there were candidates */
    public static boolean clear() {
        sScratch.clear();
        sScratchDisplay.clear();
        sScratchRanking.clear();
        return swapIfChanged();
    }

    private static boolean swapIfChanged() {
        // the user's own words are drawn first, so they are not hidden by an overlapping dictionary word (stable sort)
        sScratchRanking.sort((a, b) -> Boolean.compare(isLearned(sScratch.get(b)), isLearned(sScratch.get(a))));
        boolean same = sScratch.size() == sCandidates.size() && sScratchRanking.equals(sRanking);
        for (int i = 0; same && i < sScratch.size(); i++) {
            same = sScratch.keyAt(i) == sCandidates.keyAt(i)
                    && sScratch.valueAt(i).mWord.equals(sCandidates.valueAt(i).mWord)
                    && sScratchDisplay.valueAt(i).equals(sDisplay.valueAt(i));
        }
        if (same) return false;
        sCandidates.clear();
        sDisplay.clear();
        sRanking.clear();
        sHidden.clear();
        for (int i = 0; i < sScratch.size(); i++) {
            sCandidates.put(sScratch.keyAt(i), sScratch.valueAt(i));
            sDisplay.put(sScratchDisplay.keyAt(i), sScratchDisplay.valueAt(i));
        }
        sRanking.addAll(sScratchRanking);
        return true;
    }

    private static boolean isLearned(@NonNull final SuggestedWordInfo info) {
        return info.mSourceDict != null && info.mSourceDict.mDictType.equals(Dictionary.TYPE_USER_HISTORY);
    }

    /** The candidate shown above the key with this code (works for upper and lower case keys). */
    @Nullable
    public static SuggestedWordInfo get(final int keyCode) {
        if (sCandidates.size() == 0 || !Character.isLetter(keyCode)) return null;
        final int letter = Character.toLowerCase(keyCode);
        return sHidden.get(letter, false) ? null : sCandidates.get(letter);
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

    /**
     * Draws the candidates above their keys, best-ranked first. A candidate that would overlap one already drawn is
     * left out (and can't be flicked either); {@code params} gives the colours and the base text size.
     */
    public static void draw(@NonNull final Canvas canvas, @NonNull final Keyboard keyboard,
            final int paddingLeft, final int paddingTop, @NonNull final Paint paint,
            @NonNull final KeyDrawParams params) {
        sHidden.clear();
        if (sCandidates.size() == 0) return;
        final SparseArray<Key> keyByLetter = new SparseArray<>();
        for (final Key key : keyboard.getSortedKeys()) {
            if (key.isEnabled() && !key.isModifier() && Character.isLetter(key.getCode())) {
                keyByLetter.put(Character.toLowerCase(key.getCode()), key);
            }
        }
        final float baseSize = params.mLetterSize * TEXT_SIZE_RATIO;
        paint.setAntiAlias(true);
        paint.setTypeface(params.mTypeface);
        paint.setColor(params.mHintLetterColor);
        paint.setTextAlign(Paint.Align.CENTER);
        sDrawn.clear();
        for (final int letter : sRanking) {
            final Key key = keyByLetter.get(letter);
            final String text = sDisplay.get(letter);
            if (key == null || text == null) continue;
            paint.setTextSize(baseSize);
            final boolean phrase = text.indexOf(' ') >= 0;
            final float maxWidth = key.getDrawWidth() * (phrase ? MAX_PHRASE_WIDTH_RATIO : MAX_WORD_WIDTH_RATIO);
            final float width = paint.measureText(text);
            final float size = width > maxWidth ? baseSize * maxWidth / width : baseSize;
            paint.setTextSize(size);
            final float textWidth = Math.min(width, maxWidth);
            final float viewWidth = canvas.getWidth();
            // keep the text inside the view
            final float centerX = Math.max(textWidth / 2f, Math.min(viewWidth - textWidth / 2f,
                    key.getDrawX() + paddingLeft + key.getDrawWidth() / 2f));
            final float keyTop = key.getY() + paddingTop;
            // text centre sits on the key's top edge; on the top row keep it inside the view
            final float baseline = Math.max(keyTop + size * 0.35f, size);
            final RectF box = new RectF(centerX - textWidth / 2f - MIN_GAP_PX, baseline - size,
                    centerX + textWidth / 2f + MIN_GAP_PX, baseline + size * 0.25f);
            boolean overlaps = false;
            for (final RectF other : sDrawn) {
                if (RectF.intersects(other, box)) { overlaps = true; break; }
            }
            if (overlaps) {
                sHidden.put(letter, true);
                continue;
            }
            sDrawn.add(box);
            canvas.drawText(text, centerX, baseline, paint);
        }
    }
}
