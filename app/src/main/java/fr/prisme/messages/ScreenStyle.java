package fr.prisme.messages;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.EditText;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

final class ScreenStyle {
    private static final long UPDATE_DELAY_MS = 96;

    private final View root;
    private final int composeFieldId;
    private final int listId;
    private final int messageTextId;
    private final int startChatId;
    private final int toolbarId;
    private final int searchBarId;
    private final int sendButtonId;
    private final BubbleTint bubbles;
    private final Map<View, Glass> glass = new IdentityHashMap<>();
    private final Runnable update = this::update;
    private final ViewTreeObserver.OnGlobalLayoutListener layout = this::onLayout;
    private final ViewTreeObserver.OnScrollChangedListener scroll = this::onScroll;

    private boolean layoutChanged;
    private boolean scheduled;
    private boolean stopped;
    private boolean rcs;
    private ViewGroup messageList;

    ScreenStyle(View root) {
        this.root = root;
        Resources resources = root.getResources();
        composeFieldId = id(resources, "compose_message_text");
        listId = id(resources, "message_list");
        messageTextId = id(resources, "message_text");
        startChatId = id(resources, "start_new_conversation_button");
        toolbarId = id(resources, "toolbar");
        searchBarId = id(resources, "search_bar");
        sendButtonId = id(resources, "send_message_button_container");
        bubbles = new BubbleTint(messageTextId);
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
        for (Map.Entry<View, Glass> entry : glass.entrySet()) {
            entry.getKey().getOverlay().remove(entry.getValue().drawable);
        }
        glass.clear();
        bubbles.clear();
    }

    private void onLayout() {
        layoutChanged = true;
        schedule();
    }

    private void onScroll() {
        if (rcs && messageList != null && messageTextId != 0) {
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
                updateSurfaces();
            }
            if (rcs && messageList != null) {
                bubbles.update(messageList);
            } else {
                bubbles.clear();
            }
        } catch (RuntimeException failure) {
            stop();
            MessagesModule.reportFailure(failure);
        }
    }

    private void updateSurfaces() {
        View composer = find(composeFieldId);
        View startChat = find(startChatId);
        boolean conversation = composer instanceof EditText && composer.isShown();
        boolean inbox = startChat != null && startChat.isShown();
        View toolbar = (conversation || inbox) ? find(toolbarId) : null;
        View search = inbox && !conversation ? find(searchBarId) : null;
        View send = conversation ? find(sendButtonId) : null;

        rcs = conversation && isRcsHint(((EditText) composer).getHint());
        messageList = null;
        if (rcs && messageTextId != 0) {
            View list = find(listId);
            if (!(list instanceof ViewGroup)) {
                list = find(android.R.id.list);
            }
            if (list instanceof ViewGroup && list.isShown()) {
                messageList = (ViewGroup) list;
            }
        }

        Iterator<Map.Entry<View, Glass>> entries = glass.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<View, Glass> entry = entries.next();
            View view = entry.getKey();
            if (!view.isShown() || (view != toolbar && view != search && view != send
                    && !(conversation && view == composer) && !(inbox && view == startChat))) {
                view.getOverlay().remove(entry.getValue().drawable);
                entries.remove();
            }
        }
        decorate(toolbar, 14);
        decorate(search, 22);
        decorate(send, 22);
        if (conversation) {
            decorate(composer, 22);
        }
        if (inbox) {
            decorate(startChat, 18);
        }
    }

    private void decorate(View view, int cornerDp) {
        if (view == null || !view.isShown() || view.getWidth() == 0 || view.getHeight() == 0) {
            return;
        }
        float density = view.getResources().getDisplayMetrics().density;
        boolean dark = (view.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        Glass state = glass.get(view);
        if (state == null || state.dark != dark || state.density != density) {
            if (state != null) {
                view.getOverlay().remove(state.drawable);
            }
            state = new Glass(dark, density, cornerDp);
            glass.put(view, state);
            view.getOverlay().add(state.drawable);
        }
        int inset = Math.max(1, Math.round(density));
        if (view.getWidth() > 2 * inset && view.getHeight() > 2 * inset) {
            state.drawable.setBounds(inset, inset, view.getWidth() - inset, view.getHeight() - inset);
        } else {
            state.drawable.setBounds(0, 0, 0, 0);
        }
    }

    private View find(int id) {
        return id == 0 ? null : root.findViewById(id);
    }

    private static int id(Resources resources, String name) {
        return resources.getIdentifier(name, "id", MessagesModule.TARGET);
    }

    private static boolean isRcsHint(CharSequence hint) {
        if (hint == null || hint.length() > 32) {
            return false;
        }
        String label = hint.toString().trim();
        return "RCS message".equalsIgnoreCase(label) || "Message RCS".equalsIgnoreCase(label)
                || "Chat RCS".equalsIgnoreCase(label) || "RCS chat".equalsIgnoreCase(label);
    }

    private static final class Glass {
        final GradientDrawable drawable;
        final boolean dark;
        final float density;

        Glass(boolean dark, float density, int cornerDp) {
            this.dark = dark;
            this.density = density;
            int[] colors = dark
                    ? new int[] {0x1CDBEEFF, 0x00DBEEFF, 0x0C74AAFF}
                    : new int[] {0x33FFFFFF, 0x00FFFFFF, 0x106590C0};
            drawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
            drawable.setCornerRadius(cornerDp * density);
            drawable.setStroke(Math.max(1, Math.round(density)),
                    dark ? 0x40BBD9FF : 0x487094B9);
        }
    }
}
