package fr.prisme.messages;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toolbar;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

import de.robv.android.xposed.XposedBridge;

final class Chrome {
    private static final Typeface TITLE = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final String BUGLE_TOOLBAR = "com.google.android.apps.messaging.ui.toolbar.BugleToolbar";
    private static final int MAX_VIEWS = 900;

    private final View root;
    private final String activityName;
    private final Resources resources;
    private final float density;
    private final SparseArray<String> names = new SparseArray<>();
    private final Map<View, Background> backgrounds = new IdentityHashMap<>();
    private final Map<TextView, Typeface> titles = new IdentityHashMap<>();
    private final ArrayList<View> menuPlates = new ArrayList<>();
    private final ArrayList<View> extraActions = new ArrayList<>();
    private final ArrayList<View> replyChips = new ArrayList<>();
    private final ArrayList<TextView> namesInList = new ArrayList<>();
    private final ArrayList<View> inboxRows = new ArrayList<>();
    private final int[] position = new int[2];
    private final int[] sourcePosition = new int[2];
    private final int[] rootPosition = new int[2];
    private final boolean inspectSamsungBeta;

    EditText composer;
    ViewGroup messageList;
    private View messageAnchor;
    private View toolbar;
    private View search;
    private View startChat;
    private View send;
    private TextView title;
    private ImageView wallpaper;
    private int visited;
    private int toolbarScore;
    private String previousReport;
    private boolean draftScreen;
    private boolean homeRoot;
    private boolean threadRoot;
    private TextView headerLabel;
    private View tallerHeader;
    private int originalHeaderHeight;
    private int styledHeaderHeight;

    Chrome(View root, String activityName, boolean inspectSamsungBeta) {
        this.root = root;
        this.activityName = activityName;
        this.inspectSamsungBeta = inspectSamsungBeta;
        resources = root.getResources();
        density = resources.getDisplayMetrics().density;
    }

    void update() {
        composer = null;
        messageList = null;
        messageAnchor = null;
        toolbar = null;
        search = null;
        startChat = null;
        send = null;
        title = null;
        headerLabel = null;
        wallpaper = null;
        draftScreen = false;
        homeRoot = false;
        threadRoot = false;
        visited = 0;
        toolbarScore = 0;
        menuPlates.clear();
        extraActions.clear();
        replyChips.clear();
        namesInList.clear();
        inboxRows.clear();
        root.getLocationInWindow(rootPosition);
        inspect(root, 0);
        if (title == null) {
            title = headerLabel;
        }

        boolean conversation = composer != null || threadRoot
                || activityName.equals("com.google.android.apps.messaging.ui.conversation.LaunchConversationActivity");
        boolean inbox = !conversation && (homeRoot || startChat != null || !namesInList.isEmpty()
                || activityName.endsWith("ConversationListActivity"));
        boolean dark = (resources.getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (title != null && !title.getTextColors().isStateful()) {
            dark = Color.luminance(title.getCurrentTextColor()) > .55f;
        }

        if (conversation) {
            if (messageList == null || (messageAnchor != null && !contains(messageList, messageAnchor))) {
                messageList = enclosingMessageList(messageAnchor);
            }
            View dock = composer == null ? null : findDock(composer);
            if (composer != null && apply(dock, GlassSurface.Role.DOCK, dark)) {
                apply(composer, null, dark);
            }
            apply(send, GlassSurface.Role.ACTION, dark);
            for (View chip : replyChips) {
                apply(chip, GlassSurface.Role.SEARCH, dark);
            }
            for (View plate : menuPlates) {
                apply(plate, reactionPlate(plate) ? GlassSurface.Role.REACTIONS : GlassSurface.Role.MENU, dark);
            }
            report(dock);
        }
        resizeHeader(conversation || inbox ? toolbar : null);
        if (conversation || inbox || draftScreen) {
            apply(toolbar, GlassSurface.Role.HEADER, dark);
            styleTitle(title);
        }
        if (inbox) {
            apply(search == toolbar ? null : search, GlassSurface.Role.SEARCH, dark);
            apply(startChat, GlassSurface.Role.ACTION, dark);
            for (View action : extraActions) {
                apply(action, GlassSurface.Role.ACTION, dark);
            }
            for (TextView name : namesInList) {
                styleTitle(name);
            }
            for (View row : inboxRows) {
                if (!row.isSelected() && !row.isActivated()) {
                    apply(row, GlassSurface.Role.INBOX_ROW, dark);
                }
            }
        }
        prune();
    }

    private void inspect(View view, int depth) {
        if (depth > 24 || visited >= MAX_VIEWS || view.getVisibility() != View.VISIBLE) {
            return;
        }
        visited++;
        String name = name(view);
        if (view instanceof ViewGroup) {
            identifyGroup((ViewGroup) view, name);
        }
        switch (name) {
            case "compose_message_text":
                if (view instanceof EditText) {
                    composer = (EditText) view;
                }
                break;
            case "message_text":
            case "message_body":
                if (messageAnchor == null && view instanceof TextView) {
                    messageAnchor = view;
                }
                break;
            case "conversation_name":
                if (view instanceof TextView) {
                    namesInList.add((TextView) view);
                }
                break;
            case "conversation_title":
            case "conversation_header_title":
            case "toolbar_title":
            case "action_bar_title":
                if (view instanceof TextView && atTop(view)) {
                    title = (TextView) view;
                }
                break;
            case "search_bar":
            case "conversation_search_bar":
            case "open_search_bar_text_view_container":
                if (atTop(view)) {
                    search = view;
                }
                break;
            case "recipient_text_view":
                draftScreen = view instanceof EditText;
                break;
            case "home_fragment_container":
            case "conversation_list_root_container":
                homeRoot = true;
                break;
            case "conversation_root_container":
            case "conversation_and_compose_container_full_view":
            case "conversation_and_compose_container_split_view":
                threadRoot = true;
                break;
            case "start_new_conversation_button":
            case "home_nav_dock_compose_view":
            case "start_chat_fab":
                startChat = view;
                break;
            case "penpal_fab":
            case "search_fab":
                extraActions.add(view);
                break;
            case "conversation_suggestions_view":
                if (view instanceof ViewGroup) {
                    collectReplyChips((ViewGroup) view, 0);
                }
                break;
            case "send_message_button":
            case "send_message_button_container":
                if (send == null || contains(view, send)) {
                    send = view;
                }
                break;
            case "conversation_wallpaper_image":
            case "chat_wallpaper_image":
            case "wallpaper_image":
            case "conversation_wallpaper":
            case "chat_wallpaper":
            case "conversation_container_background":
                if (view instanceof ImageView && view.getWidth() > root.getWidth() * .65f) {
                    wallpaper = (ImageView) view;
                }
                break;
            default:
                break;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount() && visited < MAX_VIEWS; i++) {
                inspect(group.getChildAt(i), depth + 1);
            }
        }
    }

    private void identifyGroup(ViewGroup group, String name) {
        switch (name) {
            case "message_list":
            case "conversation_message_list":
            case "message_list_recycler_view":
                messageList = group;
                break;
            case "conversation_list_item":
            case "conversation_list_item_view":
            case "swipeableContainer":
                if (group.getWidth() > root.getWidth() * .70f
                        && group.getHeight() >= dp(48) && group.getHeight() < dp(152)) {
                    inboxRows.add(group);
                }
                break;
            case "message_context_menu":
            case "message_action_menu":
            case "message_reaction_picker":
            case "reaction_picker":
            case "reaction_hugo_anchor":
                if (group.getHeight() >= dp(32) && group.getHeight() < root.getHeight() * .60f) {
                    menuPlates.add(group);
                }
                break;
            default:
                break;
        }
        if (group.getWidth() < root.getWidth() * .66f
                || group.getHeight() < dp(37) || group.getHeight() > dp(128)) {
            return;
        }
        int score = 0;
        if (group instanceof Toolbar || appCompatToolbar(group)
                || group.getClass().getName().equals(BUGLE_TOOLBAR)) {
            score = 3;
        } else if (name.equals("toolbar") || name.equals("action_bar")
                || name.equals("conversation_toolbar") || name.equals("conversation_header")
                || name.equals("conversation_app_bar") || name.equals("conversation_action_bar")
                || name.equals("search_toolbar")) {
            score = 2;
        } else if (group.getBackground() != null && group.getChildCount() >= 3 && atTop(group)
                && hasHeaderControls(group)) {
            score = 1;
        }
        if (score > toolbarScore && atTop(group)) {
            toolbar = group;
            toolbarScore = score;
            headerLabel = null;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof TextView && !(child instanceof EditText)
                        && child.getVisibility() == View.VISIBLE && child.getWidth() > dp(48)) {
                    if (headerLabel == null || ((TextView) child).getTextSize() > headerLabel.getTextSize()) {
                        headerLabel = (TextView) child;
                    }
                }
            }
        }
    }

    private boolean hasHeaderControls(ViewGroup group) {
        int buttons = 0;
        boolean label = false;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            if (child.isClickable() && child.getWidth() >= dp(32) && child.getWidth() <= dp(72)) {
                buttons++;
            }
            if (child instanceof TextView && !(child instanceof EditText)
                    && child.getWidth() >= dp(36)) {
                label = true;
            }
        }
        return buttons >= 2 && label;
    }

    private void collectReplyChips(ViewGroup group, int depth) {
        if (depth > 4) {
            return;
        }
        for (int i = 0; i < group.getChildCount() && replyChips.size() < 12; i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            if (child.isClickable() && child.getBackground() != null && child.getHeight() >= dp(28)
                    && child.getHeight() <= dp(56) && child.getWidth() < root.getWidth() * .76f) {
                replyChips.add(child);
            } else if (child instanceof ViewGroup) {
                collectReplyChips((ViewGroup) child, depth + 1);
            }
        }
    }

    private View findDock(EditText input) {
        View best = null;
        for (ViewParent p = input.getParent(); p instanceof ViewGroup; p = p.getParent()) {
            ViewGroup group = (ViewGroup) p;
            if (group == root || group.getHeight() > dp(174)) {
                break;
            }
            String id = name(group);
            if (id.equals("compose_message_view") || id.equals("compose_message_container")
                    || id.equals("compose_message_text_container") || id.equals("compose_message_box")) {
                if (group.getWidth() >= dp(120) && group.getHeight() >= dp(40)
                        && group.getBackground() != null) {
                    best = group;
                }
            } else if (best == null && group.getBackground() != null && group.getHeight() >= dp(42)
                    && group.getWidth() >= dp(160) && group.getChildCount() > 1
                    && group.getWidth() > input.getWidth() + dp(20)) {
                best = group;
            }
        }
        return best;
    }

    private ViewGroup enclosingMessageList(View anchor) {
        if (anchor == null) {
            return null;
        }
        for (ViewParent p = anchor.getParent(); p instanceof ViewGroup; p = p.getParent()) {
            ViewGroup group = (ViewGroup) p;
            if (group == root || (composer != null && contains(group, composer))) {
                break;
            }
            if (group.getId() == android.R.id.list || group.canScrollVertically(-1)
                    || group.canScrollVertically(1)) {
                return group;
            }
        }
        return null;
    }

    private boolean apply(View view, GlassSurface.Role role, boolean dark) {
        if (view == null || !view.isShown() || view.getWidth() == 0 || view.getHeight() == 0) {
            return false;
        }
        Drawable current = view.getBackground();
        Background patch = backgrounds.get(view);
        if (role == null && current == null) {
            return false;
        }
        if (patch != null && current == patch.replacement && (role != patch.role || dark != patch.dark)) {
            patch.restore(view);
            current = view.getBackground();
            patch = null;
        }
        if (patch == null || current != patch.replacement) {
            GlassSurface glass = role == null ? null : new GlassSurface(role, dark, density);
            Drawable material = NativeShape.withMaterial(current, glass == null
                    ? new ColorDrawable(Color.TRANSPARENT) : glass);
            if (material == null) {
                return false;
            }
            ColorStateList nativeTint = patch != null && view.getBackgroundTintList() == null
                    ? patch.tint : view.getBackgroundTintList();
            patch = new Background(current, material, glass, nativeTint, role, dark);
            backgrounds.put(view, patch);
            setBackground(view, material);
            view.setBackgroundTintList(null);
        }
        patch.seen = true;
        if (patch.glass != null && role != GlassSurface.Role.ACTION && role != GlassSurface.Role.INBOX_ROW) {
            view.getLocationInWindow(position);
            patch.glass.setBackdrop(wallpaper, position[0], position[1], sourcePosition);
        }
        return true;
    }

    private void styleTitle(TextView text) {
        if (text == null) {
            return;
        }
        if (text.getTypeface() != TITLE) {
            titles.put(text, text.getTypeface());
            text.setTypeface(TITLE);
        }
    }

    private void resizeHeader(View header) {
        if (header != tallerHeader) {
            restoreHeaderHeight();
        }
        if (header == null || !header.getClass().getName().equals(BUGLE_TOOLBAR)
                || root.getHeight() < root.getWidth()
                || resources.getConfiguration().fontScale > 1.3f) {
            restoreHeaderHeight();
            return;
        }
        ViewGroup.LayoutParams params = header.getLayoutParams();
        if (params == null || (header == tallerHeader && params.height == styledHeaderHeight)
                || params.height < dp(48) || params.height > dp(64)) {
            return;
        }
        tallerHeader = header;
        originalHeaderHeight = params.height;
        styledHeaderHeight = params.height + Math.round(dp(8));
        params.height = styledHeaderHeight;
        header.setLayoutParams(params);
    }

    private void restoreHeaderHeight() {
        if (tallerHeader != null) {
            ViewGroup.LayoutParams params = tallerHeader.getLayoutParams();
            if (params != null && params.height == styledHeaderHeight) {
                params.height = originalHeaderHeight;
                tallerHeader.setLayoutParams(params);
            }
            tallerHeader = null;
        }
    }

    private void prune() {
        Iterator<Map.Entry<View, Background>> it = backgrounds.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<View, Background> entry = it.next();
            if (entry.getValue().seen) {
                entry.getValue().seen = false;
            } else {
                entry.getValue().restore(entry.getKey());
                it.remove();
            }
        }
        Iterator<Map.Entry<TextView, Typeface>> labels = titles.entrySet().iterator();
        while (labels.hasNext()) {
            Map.Entry<TextView, Typeface> entry = labels.next();
            if (entry.getKey() != title && !namesInList.contains(entry.getKey())) {
                restoreTitle(entry);
                labels.remove();
            }
        }
    }

    void clear() {
        restoreHeaderHeight();
        for (Map.Entry<View, Background> entry : backgrounds.entrySet()) {
            entry.getValue().restore(entry.getKey());
        }
        backgrounds.clear();
        for (Map.Entry<TextView, Typeface> entry : titles.entrySet()) {
            restoreTitle(entry);
        }
        titles.clear();
    }

    private static void restoreTitle(Map.Entry<TextView, Typeface> entry) {
        if (entry.getKey().getTypeface() == TITLE) {
            entry.getKey().setTypeface(entry.getValue());
        }
    }

    private void report(View dock) {
        if (!inspectSamsungBeta) {
            return;
        }
        String report = "entête=" + describe(toolbar) + ", saisie=" + describe(dock)
                + ", fil=" + describe(messageList) + ", bulle native=" + describe(messageAnchor)
                + ", fond natif=" + describe(wallpaper) + ", menus=" + menuPlates.size();
        if (!report.equals(previousReport)) {
            XposedBridge.log("Prisme Samsung " + report);
            previousReport = report;
        }
    }

    private String describe(View view) {
        return view == null ? "—" : view.getClass().getSimpleName() + "/" + name(view);
    }

    private boolean reactionPlate(View view) {
        return name(view).contains("reaction");
    }

    String name(View view) {
        int id = view.getId();
        if (id == View.NO_ID) {
            return "";
        }
        String value = names.get(id);
        if (value == null) {
            try {
                value = resources.getResourceEntryName(id);
            } catch (Resources.NotFoundException absent) {
                value = "";
            }
            names.put(id, value);
        }
        return value;
    }

    private boolean atTop(View view) {
        view.getLocationInWindow(position);
        int top = position[1] - rootPosition[1];
        return top >= 0 && top <= dp(116);
    }

    private float dp(float value) {
        return value * density;
    }

    private static boolean appCompatToolbar(View view) {
        for (Class<?> type = view.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().equals("androidx.appcompat.widget.Toolbar")) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(View parent, View child) {
        for (View view = child; view != null;) {
            if (view == parent) {
                return true;
            }
            ViewParent next = view.getParent();
            view = next instanceof View ? (View) next : null;
        }
        return false;
    }

    static void setBackground(View view, Drawable drawable) {
        boolean relative = view.isPaddingRelative();
        int start = relative ? view.getPaddingStart() : view.getPaddingLeft();
        int end = relative ? view.getPaddingEnd() : view.getPaddingRight();
        int top = view.getPaddingTop();
        int bottom = view.getPaddingBottom();
        view.setBackground(drawable);
        if (relative) {
            view.setPaddingRelative(start, top, end, bottom);
        } else {
            view.setPadding(start, top, end, bottom);
        }
    }

    private static final class Background {
        final Drawable original;
        final Drawable replacement;
        final GlassSurface glass;
        final ColorStateList tint;
        final GlassSurface.Role role;
        final boolean dark;
        boolean seen;

        Background(Drawable original, Drawable replacement, GlassSurface glass, ColorStateList tint,
                   GlassSurface.Role role, boolean dark) {
            this.original = original;
            this.replacement = replacement;
            this.glass = glass;
            this.tint = tint;
            this.role = role;
            this.dark = dark;
        }

        void restore(View view) {
            if (view.getBackground() == replacement) {
                ColorStateList currentTint = view.getBackgroundTintList();
                setBackground(view, original);
                if (currentTint == null) {
                    view.setBackgroundTintList(tint);
                }
            }
        }
    }
}
