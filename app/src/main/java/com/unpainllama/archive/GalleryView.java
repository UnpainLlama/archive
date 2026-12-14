package com.unpainllama.archive;

import android.content.Context;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.List;

import coil.Coil;
import coil.request.ImageRequest;

public class GalleryView extends FrameLayout {
    public interface Listener {
        void onViewerChanged(boolean open);
    }

    private final List<?> photos;
    private final Listener listener;
    private final ImageView viewer;
    private int current;

    public GalleryView(Context context, List<?> photos, Listener listener) {
        super(context);
        this.photos = photos;
        this.listener = listener;
        int gap = Math.round(4 * getResources().getDisplayMetrics().density);
        GridView grid = new GridView(context);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(gap);
        grid.setVerticalSpacing(gap);
        grid.setAdapter(new Adapter());
        grid.setOnItemClickListener((parent, view, position, id) -> open(position));
        addView(grid);

        TextView empty = new TextView(context);
        empty.setText("No photos");
        empty.setTextColor(0xFF8E96A8);
        empty.setGravity(Gravity.CENTER);
        addView(empty);
        grid.setEmptyView(empty);

        viewer = new ImageView(context);
        viewer.setBackgroundColor(0xFF0E1420);
        viewer.setVisibility(GONE);
        GestureDetector gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                closeViewer();
                return true;
            }
            @Override public boolean onFling(MotionEvent start, MotionEvent end, float vx, float vy) {
                if (Math.abs(vx) <= Math.abs(vy)) return false;
                int next = current + (vx < 0 ? 1 : -1);
                if (next >= 0 && next < GalleryView.this.photos.size()) open(next);
                return true;
            }
        });
        viewer.setOnTouchListener((view, event) -> gestures.onTouchEvent(event));
        addView(viewer);
    }

    public void closeViewer() {
        viewer.setVisibility(GONE);
        listener.onViewerChanged(false);
    }

    private void open(int position) {
        current = position;
        viewer.setVisibility(VISIBLE);
        load(viewer, photos.get(position));
        listener.onViewerChanged(true);
    }

    private void load(ImageView target, Object data) {
        Coil.imageLoader(getContext()).enqueue(
            new ImageRequest.Builder(getContext()).data(data).target(target).build());
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return photos.size(); }
        @Override public Object getItem(int position) { return photos.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public View getView(int position, View recycled, ViewGroup parent) {
            ImageView cell = recycled != null ? (ImageView) recycled : new SquareImageView(getContext());
            load(cell, photos.get(position));
            return cell;
        }
    }

    private static class SquareImageView extends ImageView {
        SquareImageView(Context context) {
            super(context);
            setScaleType(ScaleType.CENTER_CROP);
        }
        @Override protected void onMeasure(int width, int height) {
            super.onMeasure(width, width);
        }
    }
}
