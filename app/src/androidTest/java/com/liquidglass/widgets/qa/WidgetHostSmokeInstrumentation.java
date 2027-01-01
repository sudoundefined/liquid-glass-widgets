package com.liquidglass.widgets.qa;

import android.app.Activity;
import android.app.Instrumentation;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.util.SizeF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.RemoteViews;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Test-APK-only, real AppWidget service/host integration check. No production
 * components, permission changes, launcher simulation, or synthetic IDs.
 * Run on a disposable emulator after granting this test target binding access.
 */
public final class WidgetHostSmokeInstrumentation extends Instrumentation {
    private static final int HOST_ID = 0x47514D33;
    private static final int EXPECTED_PROVIDERS = 35;
    private static final long UPDATE_TIMEOUT_MS = 20_000L;
    private static final String TAG = "GlasoraHostSmoke";
    private int rendered = 0;
    private int previews = 0;
    private int resized = 0;
    private int duplicate = 0;
    private boolean capturePairs;
    private int pairs;
    private final List<Integer> allocated = new ArrayList<>();

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        capturePairs = arguments != null && "1".equals(arguments.getString("gallery_pairs"));
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        int resultCode = Activity.RESULT_CANCELED;
        SmokeHost host = null;
        try {
            Context context = getTargetContext();
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            List<AppWidgetProviderInfo> providers = new ArrayList<>();
            for (AppWidgetProviderInfo info : manager.getInstalledProviders()) {
                if (context.getPackageName().equals(info.provider.getPackageName())) {
                    providers.add(info);
                }
            }
            providers.sort(Comparator.comparing(info -> info.provider.flattenToString()));
            require(providers.size() == EXPECTED_PROVIDERS,
                    "Expected 35 installed Glasora providers, got " + providers.size());

            AtomicReference<SmokeHost> hostRef = new AtomicReference<>();
            runOnMainSync(() -> {
                SmokeHost local = new SmokeHost(context);
                hostRef.set(local);
                local.startListening();
            });
            host = hostRef.get();

            for (AppWidgetProviderInfo info : providers) {
                float density = context.getResources().getDisplayMetrics().density;
                int width = Math.max(110, Math.round(info.minWidth / density));
                int height = Math.max(56, Math.round(info.minHeight / density));
                int previewLayout = com.liquidglass.widgets.core.data.WidgetPickerPreview.layout(
                        Class.forName(info.provider.getClassName(), false, context.getClassLoader()));
                require(info.previewImage != 0 && previewLayout != 0, "Missing preview " + info.provider);
                runOnMainSync(() -> {
                    View view = new RemoteViews(context.getPackageName(), previewLayout)
                            .apply(context, new android.widget.FrameLayout(context));
                    require(view instanceof android.widget.ImageView
                            && ((android.widget.ImageView) view).getDrawable() != null,
                            "Empty pin preview for " + info.provider);
                    require(info.loadPreviewImage(context, 0) != null, "Missing gallery image " + info.provider);
                });
                previews++;
                long started = SystemClock.elapsedRealtime();
                Bound first = bind(host, manager, context, info, width, height);
                try {
                    awaitUpdate(first, 0, width, height);
                    recordMetrics(result, info, first.view, "initial", started);
                    if (capturePairs) capturePair(context, info, first.view, "initial");
                    rendered++;
                    started = SystemClock.elapsedRealtime();
                    int oldGeneration = first.view.updates.get();
                    List<SizeF> previousSizes = manager.getAppWidgetOptions(first.id)
                            .getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF.class);
                    int newWidth = width + 80;
                    int newHeight = height + 48;
                    runOnMainSync(() -> first.view.updateAppWidgetSize(
                            new Bundle(), Collections.singletonList(new SizeF(newWidth, newHeight))));
                    List<SizeF> newSizes = manager.getAppWidgetOptions(first.id)
                            .getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF.class);
                    require(newSizes != null && !newSizes.isEmpty() && !newSizes.equals(previousSizes),
                            "Widget options did not change for " + first.provider);
                    awaitUpdate(first, oldGeneration, newWidth, newHeight);
                    recordMetrics(result, info, first.view, "resized", started);
                    if (capturePairs) capturePair(context, info, first.view, "resized");
                    resized++;

                    // Keep two instances alive at once for the representative clock.
                    if (info.provider.getClassName().endsWith(".DigitalPillClockWidget")) {
                        Bound second = bind(host, manager, context, info, width, height);
                        try {
                            require(first.id != second.id, "Duplicate host ID");
                            awaitUpdate(second, 0, width, height);
                            require(manager.getAppWidgetInfo(first.id) != null,
                                    "First instance disappeared after second bind");
                            duplicate++;
                        } finally {
                            remove(host, second.id);
                        }
                    }
                    Log.i(TAG, "PASS " + info.provider.getClassName() + " id=" + first.id);
                } finally {
                    remove(host, first.id);
                }
            }
            require(duplicate == 1, "Representative duplicate widget not tested");
            resultCode = Activity.RESULT_OK;
        } catch (Throwable error) {
            Log.e(TAG, "Host test failed", error);
            result.putString("widget_host_error", Log.getStackTraceString(error));
        } finally {
            if (host != null) {
                try {
                    SmokeHost cleanup = host;
                    for (int id : new ArrayList<>(allocated)) {
                        remove(cleanup, id);
                    }
                    runOnMainSync(() -> {
                        cleanup.stopListening();
                        cleanup.deleteHost(); // Only the reserved test host, never all hosts.
                    });
                } catch (Throwable error) {
                    resultCode = Activity.RESULT_CANCELED;
                    result.putString("widget_host_cleanup_error", Log.getStackTraceString(error));
                }
            }
            result.putFloat("widget_host_font_scale", getTargetContext().getResources().getConfiguration().fontScale);
            result.putInt("widget_host_previews", previews);
            result.putInt("widget_host_rendered", rendered);
            result.putInt("widget_host_resized", resized);
            result.putInt("widget_host_duplicate", duplicate);
            if (capturePairs) result.putInt("widget_host_pairs", pairs);
            finish(resultCode, result);
        }
    }

    private Bound bind(SmokeHost host, AppWidgetManager manager, Context context,
                       AppWidgetProviderInfo info, int width, int height) {
        int id = host.allocateAppWidgetId();
        allocated.add(id);
        Bundle options = new Bundle();
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,
                AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, width);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height);
        ArrayList<SizeF> sizes = new ArrayList<>();
        sizes.add(new SizeF(width, height));
        options.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, sizes);
        require(manager.bindAppWidgetIdIfAllowed(id, info.provider, options),
                "Widget binding denied for " + info.provider.flattenToString());
        AppWidgetProviderInfo boundInfo = manager.getAppWidgetInfo(id);
        require(boundInfo != null && boundInfo.provider.equals(info.provider), "Binding mismatch");
        AtomicReference<SmokeView> view = new AtomicReference<>();
        runOnMainSync(() -> view.set((SmokeView) host.createView(context, id, boundInfo)));
        return new Bound(id, info.provider.flattenToString(), view.get());
    }

    private void awaitUpdate(Bound bound, int after, int widthDp, int heightDp) {
        long deadline = SystemClock.elapsedRealtime() + UPDATE_TIMEOUT_MS;
        while (SystemClock.elapsedRealtime() < deadline) {
            waitForIdleSync();
            require(bound.view.errors.get() == 0, "RemoteViews error for " + bound.provider);
            if (bound.view.updates.get() > after) {
                // Offscreen layout exercises responsive RemoteViews selection/inflation.
                runOnMainSync(() -> {
                    float density = bound.view.getResources().getDisplayMetrics().density;
                    int w = View.MeasureSpec.makeMeasureSpec(Math.round(widthDp * density),
                            View.MeasureSpec.EXACTLY);
                    int h = View.MeasureSpec.makeMeasureSpec(Math.round(heightDp * density),
                            View.MeasureSpec.EXACTLY);
                    bound.view.measure(w, h);
                    bound.view.layout(0, 0, bound.view.getMeasuredWidth(), bound.view.getMeasuredHeight());
                    require(bound.view.getChildCount() > 0, "Empty host view for " + bound.provider);
                });
                require(bound.view.errors.get() == 0, "RemoteViews layout error for " + bound.provider);
                return;
            }
            SystemClock.sleep(150);
        }
        throw new AssertionError("No real RemoteViews update for " + bound.provider
                + " id=" + bound.id + " after generation " + after);
    }

    // Never emit labels or app content. Ellipses can be intentional, so report them for review.
    private void recordMetrics(Bundle result, AppWidgetProviderInfo info, SmokeView host,
                               String phase, long started) {
        long latency = SystemClock.elapsedRealtime() - started;
        int[] counts = new int[3]; // measured labels, ellipsized labels, vertical overflow
        runOnMainSync(() -> inspectLabels(host, counts));
        String key = "widget_metrics_" + info.provider.getClassName() + "_" + phase;
        result.putString(key, latency + "," + counts[0] + "," + counts[1] + "," + counts[2]);
    }

    private static void inspectLabels(View view, int[] counts) {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() == 0f) return;
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            android.text.Layout layout = text.getLayout();
            if (layout == null || text.length() == 0) return;
            counts[0]++;
            for (int line = 0; line < layout.getLineCount(); line++) {
                if (layout.getEllipsisCount(line) > 0) {
                    counts[1]++;
                    break;
                }
            }
            if (layout.getHeight() > text.getHeight() - text.getCompoundPaddingTop()
                    - text.getCompoundPaddingBottom()) counts[2]++;
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) inspectLabels(group.getChildAt(i), counts);
        }
    }

    /** Opt-in, local disposable emulator only. Never export these in the regular QA evidence. */
    private void capturePair(Context context, AppWidgetProviderInfo info, SmokeView host,
                             String phase) throws IOException {
        int width = host.getWidth();
        int height = host.getHeight();
        require(width > 0 && height > 0, "Unmeasured host " + info.provider);
        float scale = Math.min(1f, 768f / Math.max(width, height));
        int w = Math.max(1, Math.round(width * scale));
        int h = Math.max(1, Math.round(height * scale));
        Bitmap pair = Bitmap.createBitmap(w * 2 + 12, h, Bitmap.Config.ARGB_8888);
        Bitmap art = BitmapFactory.decodeResource(context.getResources(), info.previewImage);
        try {
            require(art != null, "Undecodable gallery art " + info.provider);
            Canvas canvas = new Canvas(pair);
            canvas.drawColor(0xff111722);
            float fit = Math.min((float) w / art.getWidth(), (float) h / art.getHeight());
            float dx = (w - art.getWidth() * fit) / 2f;
            float dy = (h - art.getHeight() * fit) / 2f;
            canvas.drawBitmap(art, null, new RectF(dx, dy, w - dx, h - dy),
                    new Paint(Paint.FILTER_BITMAP_FLAG));
            canvas.translate(w + 12f, 0f);
            canvas.scale(scale, scale);
            runOnMainSync(() -> host.draw(canvas));
            File dir = new File(context.getCacheDir(), "gallery-pairs");
            require(dir.isDirectory() || dir.mkdirs(), "Cannot create comparison folder");
            String name = info.provider.getShortClassName().replace('.', '_') + "-" + phase + ".png";
            try (FileOutputStream out = new FileOutputStream(new File(dir, name))) {
                require(pair.compress(Bitmap.CompressFormat.PNG, 100, out), "PNG write failed");
            }
            pairs++;
        } finally {
            if (art != null) art.recycle();
            pair.recycle();
        }
    }

    private void remove(SmokeHost host, int id) {
        runOnMainSync(() -> host.deleteAppWidgetId(id));
        allocated.remove(Integer.valueOf(id));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Bound {
        final int id;
        final String provider;
        final SmokeView view;
        Bound(int id, String provider, SmokeView view) {
            this.id = id;
            this.provider = provider;
            this.view = view;
        }
    }

    private static final class SmokeHost extends AppWidgetHost {
        SmokeHost(Context context) { super(context, HOST_ID); }
        @Override protected AppWidgetHostView onCreateView(Context context, int id,
                                                           AppWidgetProviderInfo info) {
            return new SmokeView(context);
        }
    }

    private static final class SmokeView extends AppWidgetHostView {
        final AtomicInteger updates = new AtomicInteger();
        final AtomicInteger errors = new AtomicInteger();
        SmokeView(Context context) { super(context); }
        @Override public void updateAppWidget(RemoteViews views) {
            super.updateAppWidget(views);
            if (views != null) updates.incrementAndGet();
        }
        @Override protected View getErrorView() {
            errors.incrementAndGet();
            return super.getErrorView();
        }
    }
}
