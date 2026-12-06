package fr.prisme.messages;

import android.view.View;
import android.view.ViewTreeObserver;

import java.util.Locale;

final class ScreenStyle {
    private static final long UPDATE_DELAY_MS = 64;

    private final View root;
    private final Chrome chrome;
    private final BubbleTint bubbles;
    private final Runnable update = this::update;
    private final ViewTreeObserver.OnGlobalLayoutListener layout = this::onLayout;
    private final ViewTreeObserver.OnScrollChangedListener scroll = this::onScroll;
    private boolean layoutChanged;
    private boolean scheduled;
    private boolean stopped;

    ScreenStyle(View root, String activityName, boolean inspectSamsungBeta) {
        this.root = root;
        chrome = new Chrome(root, activityName, inspectSamsungBeta);
        bubbles = new BubbleTint(chrome);
    }

    void start() {
        ViewTreeObserver observer = root.getViewTreeObserver();
        observer.addOnGlobalLayoutListener(layout);
        observer.addOnScrollChangedListener(scroll);
        onLayout();
    }

    void stop() {
        if (stopped) {
            return;
        }
        stopped = true;
        root.removeCallbacks(update);
        ViewTreeObserver observer = root.getViewTreeObserver();
        if (observer.isAlive()) {
            observer.removeOnGlobalLayoutListener(layout);
            observer.removeOnScrollChangedListener(scroll);
        }
        bubbles.clear();
        chrome.clear();
    }

    private void onLayout() {
        layoutChanged = true;
        schedule();
    }

    private void onScroll() {
        if (chrome.messageList != null && chrome.composer != null) {
            schedule();
        }
    }

    private void schedule() {
        if (!scheduled && !stopped) {
            scheduled = root.postDelayed(update, UPDATE_DELAY_MS);
        }
    }

    private void update() {
        scheduled = false;
        if (stopped || !root.isAttachedToWindow()) {
            return;
        }
        try {
            if (layoutChanged) {
                layoutChanged = false;
                chrome.update();
            }
            if (chrome.composer != null && chrome.messageList != null) {
                bubbles.update(chrome.messageList, isRcsHint(chrome.composer.getHint()));
            } else {
                bubbles.clear();
            }
        } catch (RuntimeException failure) {
            stop();
            MessagesModule.reportFailure(failure);
        }
    }

    static boolean isRcsHint(CharSequence hint) {
        if (hint == null || hint.length() > 40) {
            return false;
        }
        String label = hint.toString().replace('\u00a0', ' ').replace('\u202f', ' ')
                .trim().toLowerCase(Locale.ROOT);
        switch (label) {
            case "rcs message":
            case "message rcs":
            case "chat rcs":
            case "rcs chat":
            case "message rcs chiffré":
            case "encrypted rcs message":
                return true;
            default:
                return false;
        }
    }
}
