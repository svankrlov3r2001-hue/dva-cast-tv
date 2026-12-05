package com.dangvietanh.cast.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.dangvietanh.cast.R;
import com.dangvietanh.cast.UiHelper;

/**
 * Borderless Liquid Glass TV Alert Modal matching DVA Play iOS `showUnavailableMovieAlert`
 * for upcoming ("Sắp công chiếu") and discontinued ("Đã dừng công chiếu") movies.
 */
public class UnavailableMovieAlertModal {

    private final Context context;
    private final View backgroundToBlur;

    private final FrameLayout rootOverlay;
    private final LinearLayout mainCard;
    private final FrameLayout iconCircle;
    private final ImageView iconIv;
    private final TextView badgePillTv;
    private final TextView titleTv;
    private final TextView messageTv;
    private final TextView btnConfirm;

    private Runnable onVisibilityChanged;
    private boolean showing = false;

    public UnavailableMovieAlertModal(Context context, View backgroundToBlur) {
        this.context = context;
        this.backgroundToBlur = backgroundToBlur;

        rootOverlay = new FrameLayout(context);
        rootOverlay.setBackground(UiHelper.createOverlayBackdropDrawable());
        rootOverlay.setVisibility(View.GONE);
        rootOverlay.setClickable(true);
        UiHelper.makeNonFocusable(rootOverlay);
        UiHelper.setFocusBlocked(rootOverlay, true);
        rootOverlay.setClipChildren(false);
        rootOverlay.setClipToPadding(false);

        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int screenW = dm.widthPixels > 0 ? dm.widthPixels : UiHelper.dp(context, 960);
        int cardW = Math.min(UiHelper.dp(context, 460), Math.round(screenW * 0.82f));

        mainCard = new LinearLayout(context);
        mainCard.setOrientation(LinearLayout.VERTICAL);
        mainCard.setGravity(Gravity.CENTER_HORIZONTAL);
        mainCard.setClipChildren(false);
        mainCard.setClipToPadding(false);
        mainCard.setPadding(UiHelper.dp(context, 28), UiHelper.dp(context, 26),
                UiHelper.dp(context, 28), UiHelper.dp(context, 24));
        UiHelper.applyGlassCardStyle(mainCard, context, 28, UiHelper.COLOR_SURFACE_GLASS, 20);
        mainCard.setClipToOutline(false);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                cardW, FrameLayout.LayoutParams.WRAP_CONTENT);
        cardLp.gravity = Gravity.CENTER;
        rootOverlay.addView(mainCard, cardLp);

        iconCircle = new FrameLayout(context);
        iconIv = new ImageView(context);
        iconIv.setImageResource(R.drawable.ic_info);
        iconCircle.addView(iconIv, new FrameLayout.LayoutParams(
                UiHelper.dp(context, 26), UiHelper.dp(context, 26), Gravity.CENTER));
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(
                UiHelper.dp(context, 54), UiHelper.dp(context, 54));
        icLp.bottomMargin = UiHelper.dp(context, 12);
        mainCard.addView(iconCircle, icLp);

        badgePillTv = new TextView(context);
        badgePillTv.setTextSize(11f);
        badgePillTv.setTypeface(null, Typeface.BOLD);
        badgePillTv.setPadding(UiHelper.dp(context, 12), UiHelper.dp(context, 4),
                UiHelper.dp(context, 12), UiHelper.dp(context, 4));
        LinearLayout.LayoutParams bpLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bpLp.bottomMargin = UiHelper.dp(context, 10);
        mainCard.addView(badgePillTv, bpLp);

        titleTv = new TextView(context);
        titleTv.setTextColor(UiHelper.COLOR_TEXT_PRIMARY);
        titleTv.setTextSize(20f);
        titleTv.setTypeface(null, Typeface.BOLD);
        titleTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tLp.bottomMargin = UiHelper.dp(context, 10);
        mainCard.addView(titleTv, tLp);

        messageTv = new TextView(context);
        messageTv.setTextColor(UiHelper.COLOR_TEXT_SECONDARY);
        messageTv.setTextSize(13.5f);
        messageTv.setGravity(Gravity.CENTER);
        messageTv.setLineSpacing(UiHelper.dp(context, 3), 1f);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mLp.bottomMargin = UiHelper.dp(context, 22);
        mainCard.addView(messageTv, mLp);

        btnConfirm = new TextView(context);
        btnConfirm.setId(View.generateViewId());
        btnConfirm.setText("Đã hiểu");
        btnConfirm.setTextColor(Color.WHITE);
        btnConfirm.setTextSize(14f);
        btnConfirm.setTypeface(null, Typeface.BOLD);
        btnConfirm.setGravity(Gravity.CENTER);
        btnConfirm.setMinWidth(UiHelper.dp(context, 160));
        btnConfirm.setPadding(UiHelper.dp(context, 28), UiHelper.dp(context, 11),
                UiHelper.dp(context, 28), UiHelper.dp(context, 11));
        UiHelper.applyFocusableGlassButton(btnConfirm, context, UiHelper.GLASS_RADIUS_DP, true);
        btnConfirm.setNextFocusUpId(btnConfirm.getId());
        btnConfirm.setNextFocusDownId(btnConfirm.getId());
        btnConfirm.setNextFocusLeftId(btnConfirm.getId());
        btnConfirm.setNextFocusRightId(btnConfirm.getId());
        btnConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hide();
            }
        });
        mainCard.addView(btnConfirm, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    public View getView() {
        return rootOverlay;
    }

    public boolean isShowing() {
        return showing;
    }

    public void setOnVisibilityChangedListener(Runnable listener) {
        this.onVisibilityChanged = listener;
    }

    public boolean hasValidFocus() {
        return UiHelper.isValidInteractiveFocus(rootOverlay.findFocus(), rootOverlay);
    }

    public boolean ensureValidFocus() {
        if (!showing) return false;
        return UiHelper.requestTvFocus(btnConfirm);
    }

    /**
     * Shows alert and returns true if status is "upcoming" or "stopped".
     * Returns false for all playable statuses.
     */
    public boolean showIfUnavailable(String movieTitle, String status) {
        if (!"upcoming".equals(status) && !"stopped".equals(status)) {
            return false;
        }
        String cleanTitle = movieTitle != null ? movieTitle.trim() : "";
        String quotedTitle = !cleanTitle.isEmpty() ? ("\"" + cleanTitle + "\"") : "này";

        if ("upcoming".equals(status)) {
            iconCircle.setBackground(UiHelper.createPillDrawable(
                    context, 27, Color.argb(46, 250, 204, 21), Color.argb(140, 250, 204, 21), 1.2f));
            iconIv.setColorFilter(Color.parseColor("#FACC15"), PorterDuff.Mode.SRC_IN);
            badgePillTv.setText("Sắp công chiếu");
            UiHelper.applyServerEpisodeBadgeStyle(badgePillTv, context, "upcoming", 99);
            titleTv.setText("Sắp công chiếu");
            messageTv.setText("Bộ phim " + quotedTitle
                    + " sẽ được công chiếu trong thời gian sớm nhất. Vui lòng quay lại sau để thưởng thức!");
        } else {
            iconCircle.setBackground(UiHelper.createPillDrawable(
                    context, 27, Color.argb(56, 148, 163, 184), Color.argb(135, 148, 163, 184), 1.2f));
            iconIv.setColorFilter(Color.parseColor("#CBD5E1"), PorterDuff.Mode.SRC_IN);
            badgePillTv.setText("Dừng công chiếu");
            UiHelper.applyServerEpisodeBadgeStyle(badgePillTv, context, "stopped", 99);
            titleTv.setText("Đã dừng công chiếu");
            messageTv.setText("Bộ phim " + quotedTitle
                    + " hiện đã dừng công chiếu trên hệ thống. Rất mong bạn thông cảm, vui lòng quay lại sau hoặc lựa chọn tác phẩm khác!");
        }

        showing = true;
        rootOverlay.animate().cancel();
        mainCard.animate().cancel();
        UiHelper.setBackdropBlur(backgroundToBlur, true);
        rootOverlay.setAlpha(0f);
        rootOverlay.setVisibility(View.VISIBLE);
        UiHelper.setFocusBlocked(rootOverlay, false);
        if (onVisibilityChanged != null) onVisibilityChanged.run();
        mainCard.setScaleX(0.94f);
        mainCard.setScaleY(0.94f);
        rootOverlay.animate().alpha(1f).setDuration(190).setListener(null).start();
        mainCard.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(210)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        UiHelper.postTvFocus(btnConfirm);
        return true;
    }

    public void hide() {
        if (!showing) return;
        showing = false;
        rootOverlay.animate().cancel();
        UiHelper.setFocusBlocked(rootOverlay, true);
        UiHelper.setBackdropBlur(backgroundToBlur, false);
        rootOverlay.animate()
                .alpha(0f)
                .setDuration(150)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        rootOverlay.setVisibility(View.GONE);
                        if (onVisibilityChanged != null) onVisibilityChanged.run();
                    }
                })
                .start();
    }
}
