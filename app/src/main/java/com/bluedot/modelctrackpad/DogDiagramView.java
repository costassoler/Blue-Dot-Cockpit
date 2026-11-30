package com.bluedot.modelctrackpad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Top-down diagram of the robot dog for the SETUP page, with the FL/FR end at the top
 * (the dog's left is on the left). Each leg is drawn from its shoulder on the body to
 * its elbow and foot, at the corner where that leg's fields sit on the page.
 */
public class DogDiagramView extends View {

    private static final String[] LEG_NAMES = {"FL", "FR", "RL", "RR"};

    private final Paint bodyFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint limb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shoulderDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint elbowDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint endLabel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF body = new RectF();

    public DogDiagramView(Context context, AttributeSet attrs) {
        super(context, attrs);
        float dp = getResources().getDisplayMetrics().density;

        bodyFill.setColor(Color.rgb(70, 70, 70));
        outline.setColor(Color.rgb(170, 170, 170));
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(2 * dp);

        limb.setColor(Color.rgb(170, 170, 170));
        limb.setStrokeWidth(5 * dp);
        limb.setStrokeCap(Paint.Cap.ROUND);

        // Shoulder and elbow colors match the field labels on the page.
        shoulderDot.setColor(Color.rgb(0x4F, 0xC3, 0xF7));
        elbowDot.setColor(Color.rgb(0xFF, 0xB7, 0x4D));

        label.setColor(Color.WHITE);
        label.setTextAlign(Paint.Align.CENTER);
        label.setTextSize(14 * dp);
        label.setFakeBoldText(true);

        endLabel.setColor(Color.rgb(170, 170, 170));
        endLabel.setTextAlign(Paint.Align.CENTER);
        endLabel.setTextSize(11 * dp);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float dp = getResources().getDisplayMetrics().density;
        float w = getWidth(), h = getHeight();
        float cx = w / 2;

        // Body: a rounded rectangle, longer than it is wide, leaving room for labels and legs.
        float bodyHalfW = Math.min(w * 0.18f, 45 * dp);
        float bodyTop = 28 * dp, bodyBottom = h - 28 * dp;
        body.set(cx - bodyHalfW, bodyTop, cx + bodyHalfW, bodyBottom);
        canvas.drawRoundRect(body, 12 * dp, 12 * dp, bodyFill);
        canvas.drawRoundRect(body, 12 * dp, 12 * dp, outline);

        canvas.drawText("FL / FR end", cx, bodyTop - 10 * dp, endLabel);
        canvas.drawText("RL / RR end", cx, bodyBottom + 20 * dp, endLabel);

        float legInset = (bodyBottom - bodyTop) * 0.14f;
        float reach = Math.min(w / 2 - bodyHalfW - 12 * dp, 70 * dp);
        for (int i = 0; i < 4; i++) {
            boolean left = (i % 2 == 0);
            boolean front = (i < 2);
            float side = left ? -1 : 1;
            float sx = cx + side * bodyHalfW;
            float sy = front ? bodyTop + legInset : bodyBottom - legInset;
            float ex = sx + side * reach * 0.55f;
            float fx = sx + side * reach;

            canvas.drawLine(sx, sy, fx, sy, limb);
            canvas.drawCircle(sx, sy, 7 * dp, shoulderDot);
            canvas.drawCircle(ex, sy, 6 * dp, elbowDot);
            canvas.drawCircle(fx, sy, 4 * dp, outline);
            canvas.drawText(LEG_NAMES[i], cx + side * bodyHalfW * 0.5f, sy + 5 * dp, label);
        }
    }
}
