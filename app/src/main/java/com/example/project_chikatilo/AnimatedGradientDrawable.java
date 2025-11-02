package com.example.project_chikatilo;

import android.animation.ValueAnimator;
import android.graphics.drawable.GradientDrawable;
import android.view.animation.AccelerateDecelerateInterpolator;

public class AnimatedGradientDrawable extends GradientDrawable {

    private ValueAnimator colorAnimator;

    public void animateColors(int startColor, int endColor, int duration) {
        if (colorAnimator != null && colorAnimator.isRunning()) {
            colorAnimator.cancel();
        }

        colorAnimator = ValueAnimator.ofArgb(startColor, endColor);
        colorAnimator.setDuration(duration);
        colorAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        colorAnimator.addUpdateListener(animation -> {
            setColor((Integer) animation.getAnimatedValue());
        });
        colorAnimator.start();
    }
}