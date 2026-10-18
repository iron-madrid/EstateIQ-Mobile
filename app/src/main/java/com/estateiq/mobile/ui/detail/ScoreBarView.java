package com.estateiq.mobile.ui.detail;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.estateiq.mobile.R;
import java.util.Locale;

public class ScoreBarView extends LinearLayout {

    private TextView tvLabel;
    private ProgressBar progressBar;
    private TextView tvScore;

    public ScoreBarView(Context context) {
        super(context);
        init(context);
    }

    public ScoreBarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ScoreBarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(0, dpToPx(5), 0, dpToPx(5));

        // Category Label (90dp width, 12sp, stone)
        tvLabel = new TextView(context);
        LayoutParams labelParams = new LayoutParams(dpToPx(90), LayoutParams.WRAP_CONTENT);
        tvLabel.setLayoutParams(labelParams);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvLabel.setTextColor(ContextCompat.getColor(context, R.color.stone));
        tvLabel.setSingleLine(true);
        addView(tvLabel);

        // Progress bar (2dp height, stone_15 bg, olive progress)
        progressBar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        LayoutParams progressParams = new LayoutParams(0, dpToPx(2), 1f);
        progressParams.setMargins(dpToPx(8), 0, dpToPx(12), 0);
        progressBar.setLayoutParams(progressParams);
        progressBar.setMax(100);
        progressBar.setProgressDrawable(ContextCompat.getDrawable(context, R.drawable.progress_livability));
        addView(progressBar);

        // Score Text (12sp, charcoal)
        tvScore = new TextView(context);
        LayoutParams scoreParams = new LayoutParams(dpToPx(32), LayoutParams.WRAP_CONTENT);
        tvScore.setLayoutParams(scoreParams);
        tvScore.setGravity(Gravity.END);
        tvScore.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvScore.setTextColor(ContextCompat.getColor(context, R.color.charcoal));
        tvScore.setTypeface(tvScore.getTypeface(), android.graphics.Typeface.BOLD);
        addView(tvScore);
    }

    public void setCategoryAndScore(String label, double score) {
        tvLabel.setText(label);
        tvScore.setText(String.format(Locale.getDefault(), "%.1f", score));

        int targetProgress = (int) Math.round(Math.min(Math.max(score * 10, 0), 100));
        ObjectAnimator animator = ObjectAnimator.ofInt(progressBar, "progress", 0, targetProgress);
        animator.setDuration(600);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.start();
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
