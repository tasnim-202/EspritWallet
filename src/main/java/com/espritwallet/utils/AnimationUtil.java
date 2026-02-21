package com.espritwallet.utils;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.util.Duration;

/**
 * AnimationUtil – Reusable JavaFX animation helpers.
 */
public class AnimationUtil {

    /** Simple fade-in from 0 to 1. */
    public static void fadeIn(Node node, double ms) {
        FadeTransition ft = new FadeTransition(Duration.millis(ms), node);
        ft.setFromValue(0); ft.setToValue(1);
        ft.play();
    }

    /** Slide-in from the right with fade. */
    public static void fadeSlideIn(Node node, double ms, double delayMs) {
        node.setOpacity(0);
        node.setTranslateX(40);

        FadeTransition ft = new FadeTransition(Duration.millis(ms), node);
        ft.setFromValue(0); ft.setToValue(1);
        ft.setDelay(Duration.millis(delayMs));

        TranslateTransition tt = new TranslateTransition(Duration.millis(ms), node);
        tt.setFromX(40); tt.setToX(0);
        tt.setDelay(Duration.millis(delayMs));
        tt.setInterpolator(Interpolator.EASE_OUT);

        ft.play(); tt.play();
    }

    /** Scale pop effect – brief scale-up then back. */
    public static void scalePop(Node node) {
        ScaleTransition st = new ScaleTransition(Duration.millis(150), node);
        st.setFromX(1); st.setFromY(1);
        st.setToX(1.08); st.setToY(1.08);
        st.setAutoReverse(true);
        st.setCycleCount(2);
        st.play();
    }
}
