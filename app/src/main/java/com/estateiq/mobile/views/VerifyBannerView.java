package com.estateiq.mobile.views;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import com.estateiq.mobile.R;

public class VerifyBannerView extends LinearLayout {

    private ImageView ivWarning;
    private TextView tvMessage;
    private TextView tvResend;
    private Runnable onResendClickListener;

    public VerifyBannerView(Context context) {
        super(context);
        init(context);
    }

    public VerifyBannerView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public VerifyBannerView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);

        int padding12dp = dpToPx(12);
        setPadding(padding12dp, padding12dp, padding12dp, padding12dp);

        // Background: rounded 8dp, amber 10% alpha (#1AB45309)
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setColor(Color.parseColor("#1AB45309"));
        background.setCornerRadius(dpToPx(8));
        setBackground(background);

        // Left: warning icon (20dp, amber)
        ivWarning = new ImageView(context);
        int iconSize = dpToPx(20);
        LayoutParams iconParams = new LayoutParams(iconSize, iconSize);
        iconParams.setMarginEnd(dpToPx(8));
        ivWarning.setLayoutParams(iconParams);
        ivWarning.setImageResource(R.drawable.ic_alert_circle);
        int amberColor = ContextCompat.getColor(context, R.color.amber);
        ImageViewCompat.setImageTintList(ivWarning, ColorStateList.valueOf(amberColor));
        addView(ivWarning);

        // Center: TextView "Verify your email to unlock all features" (inter 12sp, charcoal, weight 1)
        tvMessage = new TextView(context);
        LayoutParams messageParams = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        messageParams.setMarginEnd(dpToPx(8));
        tvMessage.setLayoutParams(messageParams);
        tvMessage.setText(R.string.verify_banner_text);
        tvMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvMessage.setTextColor(ContextCompat.getColor(context, R.color.charcoal));
        tvMessage.setTypeface(Typeface.SANS_SERIF);
        addView(tvMessage);

        // Right: TextView "Resend" (inter 12sp, olive, clickable, bold)
        tvResend = new TextView(context);
        LayoutParams resendParams = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvResend.setLayoutParams(resendParams);
        tvResend.setText(R.string.verify_banner_resend);
        tvResend.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvResend.setTextColor(ContextCompat.getColor(context, R.color.olive));
        tvResend.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvResend.setClickable(true);
        tvResend.setFocusable(true);
        tvResend.setOnClickListener(v -> {
            if (onResendClickListener != null) {
                onResendClickListener.run();
            }
        });
        addView(tvResend);
    }

    public void setOnResendClickListener(Runnable listener) {
        this.onResendClickListener = listener;
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
