package com.dangvietanh.cast.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dangvietanh.cast.UiHelper;
import com.dangvietanh.cast.data.ApiClient;
import com.dangvietanh.cast.data.Models;

import java.util.ArrayList;
import java.util.List;

public class ExploreScreenView extends FrameLayout {

    public interface Listener {
        void onOpenMovieDetail(Models.MovieItem item);
    }

    private final ApiClient apiClient;
    private final Listener listener;

    private final LinearLayout typeRow;
    private final LinearLayout sortRow;
    private final LinearLayout genreRow;
    private final LinearLayout countryRow;
    private final RecyclerView gridRv;
    private final TextView btnLoadMore;
    private final UiHelper.SpinnerView spinner;

    private final List<Models.MovieItem> items = new ArrayList<>();
    private final List<Models.FilterOption> genres = new ArrayList<>();
    private final List<Models.FilterOption> countries = new ArrayList<>();
    private final GridAdapter adapter = new GridAdapter();

    private String selectedType = "all";
    private String selectedSort = "latest";
    private String selectedGenre = "";
    private String selectedCountry = "";
    private int currentPage = 1;
    private int totalPages = 1;
    private int reqSeq = 0;

    public ExploreScreenView(Context context, ApiClient apiClient, Listener listener) {
        super(context);
        this.apiClient = apiClient;
        this.listener = listener;

        setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiHelper.dp(context, 20), UiHelper.dp(context, 14),
                UiHelper.dp(context, 20), UiHelper.dp(context, 12));
        root.setClipChildren(true);
        root.setClipToPadding(true);
        addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout hdrRow = new LinearLayout(context);
        hdrRow.setOrientation(LinearLayout.HORIZONTAL);
        hdrRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView hdr = new TextView(context);
        hdr.setText("Khám phá kho phim");
        hdr.setTextColor(Color.WHITE);
        hdr.setTextSize(17.5f);
        hdr.setTypeface(null, Typeface.BOLD);
        hdrRow.addView(hdr, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        spinner = new UiHelper.SpinnerView(context);
        spinner.setVisibility(GONE);
        hdrRow.addView(spinner, new LinearLayout.LayoutParams(UiHelper.dp(context, 20), UiHelper.dp(context, 20)));
        LinearLayout.LayoutParams hrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hrLp.bottomMargin = UiHelper.dp(context, 8);
        root.addView(hdrRow, hrLp);

        // Filter Panel (Compact Frosted Surface with solid contrast and row labels)
        LinearLayout filterCard = new LinearLayout(context);
        filterCard.setOrientation(LinearLayout.VERTICAL);
        filterCard.setClipChildren(true);
        filterCard.setClipToPadding(false);
        filterCard.setPadding(UiHelper.dp(context, 12), UiHelper.dp(context, 7),
                UiHelper.dp(context, 12), UiHelper.dp(context, 5));
        filterCard.setBackground(UiHelper.createPillDrawable(
                context, 16, Color.argb(232, 16, 19, 29), Color.argb(26, 255, 255, 255), 1f));
        filterCard.setElevation(UiHelper.dp(context, 8));
        filterCard.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                UiHelper.setClampedRoundRectOutline(outline, v, UiHelper.dpF(v.getContext(), 16));
            }
        });
        filterCard.setClipToOutline(true);
        LinearLayout.LayoutParams fcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fcLp.bottomMargin = UiHelper.dp(context, 6);

        typeRow = createFilterStrip(context, filterCard, "Loại", false);
        sortRow = createFilterStrip(context, filterCard, "Sắp xếp", false);
        genreRow = createFilterStrip(context, filterCard, "Thể loại", false);
        countryRow = createFilterStrip(context, filterCard, "Quốc gia", true);
        root.addView(filterCard, fcLp);

        gridRv = new RecyclerView(context);
        gridRv.setId(View.generateViewId());
        UiHelper.makeNonFocusable(gridRv);
        GridLayoutManager exploreLm = new GridLayoutManager(context, 5);
        exploreLm.setItemPrefetchEnabled(false);
        gridRv.setLayoutManager(exploreLm);
        gridRv.setItemAnimator(null);
        gridRv.setItemViewCacheSize(0);
        gridRv.setHasFixedSize(true);
        gridRv.setVerticalScrollBarEnabled(false);
        gridRv.setHorizontalScrollBarEnabled(false);
        gridRv.setClipChildren(true);
        gridRv.setClipToPadding(false);
        gridRv.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        gridRv.setClipToOutline(true);
        gridRv.setPadding(UiHelper.dp(context, 4), UiHelper.dp(context, 10),
                UiHelper.dp(context, 4), UiHelper.dp(context, 14));
        gridRv.setAdapter(adapter);
        UiHelper.attachLazyScrollLoader(gridRv);
        root.addView(gridRv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        btnLoadMore = new TextView(context);
        btnLoadMore.setId(View.generateViewId());
        btnLoadMore.setText("Tải thêm phim");
        btnLoadMore.setTextColor(Color.WHITE);
        btnLoadMore.setTextSize(13.5f);
        btnLoadMore.setTypeface(null, Typeface.BOLD);
        btnLoadMore.setGravity(Gravity.CENTER);
        btnLoadMore.setPadding(UiHelper.dp(context, 24), UiHelper.dp(context, 10),
                UiHelper.dp(context, 24), UiHelper.dp(context, 10));
        UiHelper.applyFocusableGlassButton(btnLoadMore, context, 24, false);
        btnLoadMore.setVisibility(GONE);
        btnLoadMore.setOnKeyListener(new OnKeyListener() {
            @Override
            public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    int cc = gridRv.getChildCount();
                    if (cc > 0) {
                        UiHelper.requestTvFocus(gridRv.getChildAt(cc - 1));
                        return true;
                    }
                    if (typeRow.getChildCount() > 0) {
                        UiHelper.requestTvFocus(typeRow.getChildAt(0));
                        return true;
                    }
                }
                return false;
            }
        });
        btnLoadMore.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentPage < totalPages) {
                    fetchCatalog(currentPage + 1, true);
                }
            }
        });
        LinearLayout.LayoutParams lmLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lmLp.gravity = Gravity.CENTER_HORIZONTAL;
        lmLp.topMargin = UiHelper.dp(context, 8);
        root.addView(btnLoadMore, lmLp);

        renderStaticFilters();
    }

    private LinearLayout createFilterStrip(Context ctx, LinearLayout parent, String label, boolean isLastRow) {
        LinearLayout strip = new LinearLayout(ctx);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setClipChildren(false);
        strip.setClipToPadding(false);

        TextView lblTv = new TextView(ctx);
        lblTv.setText(label);
        lblTv.setTextColor(UiHelper.COLOR_TEXT_MUTED);
        lblTv.setTextSize(10.5f);
        lblTv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                UiHelper.dp(ctx, 56), LinearLayout.LayoutParams.WRAP_CONTENT);
        lblLp.rightMargin = UiHelper.dp(ctx, 4);
        strip.addView(lblTv, lblLp);

        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        UiHelper.makeNonFocusable(hsv);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setClipChildren(true);
        hsv.setClipToPadding(false);
        hsv.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        hsv.setClipToOutline(true);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.setPadding(UiHelper.dp(ctx, 3), UiHelper.dp(ctx, 3), UiHelper.dp(ctx, 3), UiHelper.dp(ctx, 3));
        hsv.addView(row);
        strip.addView(hsv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = isLastRow ? 0 : UiHelper.dp(ctx, 2);
        parent.addView(strip, lp);
        return row;
    }

    @Override
    public void setVisibility(int visibility) {
        super.setVisibility(visibility);
        if (visibility == VISIBLE && gridRv != null) {
            gridRv.post(new Runnable() {
                @Override
                public void run() {
                    UiHelper.triggerVisibleLazyLoads(gridRv);
                }
            });
        }
    }

    public void onOpened() {
        if (items.isEmpty()) {
            fetchCatalog(1, false);
        }
        requestInitialFocus();
    }

    public void requestInitialFocus() {
        post(new Runnable() {
            @Override
            public void run() {
                if (typeRow.getChildCount() > 0) {
                    UiHelper.requestTvFocus(typeRow.getChildAt(0));
                } else if (gridRv.getChildCount() > 0) {
                    UiHelper.requestTvFocus(gridRv.getChildAt(0));
                }
            }
        });
    }

    @Override
    public boolean requestFocus(int direction, Rect previouslyFocusedRect) {
        if (typeRow.getChildCount() > 0) {
            return UiHelper.requestTvFocus(typeRow.getChildAt(0));
        }
        if (gridRv.getChildCount() > 0) {
            return UiHelper.requestTvFocus(gridRv.getChildAt(0));
        }
        return super.requestFocus(direction, previouslyFocusedRect);
    }

    public boolean hasValidFocus() {
        return UiHelper.isValidInteractiveFocus(findFocus(), this);
    }

    public boolean ensureValidFocus() {
        if (getVisibility() != VISIBLE) return false;
        if (typeRow.getChildCount() > 0) {
            return UiHelper.requestTvFocus(typeRow.getChildAt(0));
        }
        if (gridRv.getChildCount() > 0) {
            return UiHelper.requestTvFocus(gridRv.getChildAt(0));
        }
        return false;
    }

    private void renderStaticFilters() {
        typeRow.removeAllViews();
        addTypeChip("all", "Tất cả");
        addTypeChip("movie", "Phim Lẻ");
        addTypeChip("series", "Phim Bộ");
        addTypeChip("anime", "Anime");
        addTypeChip("tvshow", "TV Show");

        sortRow.removeAllViews();
        addSortChip("latest", "Mới cập nhật");
        addSortChip("year", "Mới phát hành");
        addSortChip("popular", "Xem nhiều");
        addSortChip("rating", "IMDb cao");
    }

    private void renderDynamicFilters() {
        genreRow.removeAllViews();
        addGenreChip("", "Mọi thể loại");
        for (Models.FilterOption g : genres) {
            addGenreChip(String.valueOf(g.id), g.name);
        }

        countryRow.removeAllViews();
        addCountryChip("", "Mọi quốc gia");
        for (Models.FilterOption c : countries) {
            addCountryChip(String.valueOf(c.id), c.name);
        }
    }

    private void addTypeChip(final String key, String label) {
        final TextView tv = makeChip(label, key.equals(selectedType));
        tv.setTag(key);
        tv.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedType = key;
                updateRowSelectionVisuals(typeRow, selectedType);
                fetchCatalog(1, false);
            }
        });
        typeRow.addView(tv, chipLp());
    }

    private void addSortChip(final String key, String label) {
        final TextView tv = makeChip(label, key.equals(selectedSort));
        tv.setTag(key);
        tv.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedSort = key;
                updateRowSelectionVisuals(sortRow, selectedSort);
                fetchCatalog(1, false);
            }
        });
        sortRow.addView(tv, chipLp());
    }

    private void addGenreChip(final String key, String label) {
        final TextView tv = makeChip(label, key.equals(selectedGenre));
        tv.setTag(key);
        tv.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedGenre = key;
                updateRowSelectionVisuals(genreRow, selectedGenre);
                fetchCatalog(1, false);
            }
        });
        genreRow.addView(tv, chipLp());
    }

    private void addCountryChip(final String key, String label) {
        final TextView tv = makeChip(label, key.equals(selectedCountry));
        tv.setTag(key);
        tv.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedCountry = key;
                updateRowSelectionVisuals(countryRow, selectedCountry);
                fetchCatalog(1, false);
            }
        });
        countryRow.addView(tv, chipLp());
    }

    private void updateRowSelectionVisuals(LinearLayout row, String activeKey) {
        Context ctx = getContext();
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            boolean sel = activeKey != null && activeKey.equals(child.getTag());
            boolean hadFocus = child.hasFocus();
            UiHelper.setButtonSelectedVisual(child, ctx, 20, sel);
            if (hadFocus) {
                UiHelper.applyTvFocusEffect(child, ctx, true, 1.06f, 16);
                UiHelper.requestTvFocus(child);
            }
        }
    }

    private TextView makeChip(String label, boolean selected) {
        Context ctx = getContext();
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(11.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 4.5f), UiHelper.dp(ctx, 12), UiHelper.dp(ctx, 4.5f));
        UiHelper.applyFocusableGlassButton(tv, ctx, 16, selected);
        return tv;
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = UiHelper.dp(getContext(), 6);
        return lp;
    }

    private void fetchCatalog(final int page, final boolean append) {
        final int seq = ++reqSeq;
        spinner.setVisibility(VISIBLE);
        spinner.setSpinning(true);

        apiClient.fetchMoviesCatalog(page, 25, selectedType, selectedGenre, selectedCountry, "", selectedSort,
                new ApiClient.Callback<Models.CatalogResponse>() {
                    @Override
                    public void onSuccess(Models.CatalogResponse data) {
                        if (seq != reqSeq) return;
                        spinner.setVisibility(GONE);
                        spinner.setSpinning(false);
                        if (data == null) return;

                        final boolean hadFocusInside = hasFocus();
                        final boolean loadMoreHadFocus = btnLoadMore.hasFocus();

                        currentPage = data.page;
                        totalPages = Math.max(1, data.totalPages);
                        if (genres.isEmpty() && !data.genres.isEmpty()) {
                            genres.addAll(data.genres);
                            countries.addAll(data.countries);
                            renderDynamicFilters();
                        }
                        if (!append) {
                            items.clear();
                            gridRv.scrollToPosition(0);
                        }
                        items.addAll(data.data);
                        adapter.notifyDataSetChanged();

                        if (currentPage < totalPages) {
                            btnLoadMore.setVisibility(VISIBLE);
                            btnLoadMore.setText("Tải thêm phim (" + currentPage + "/" + totalPages + ")");
                        } else {
                            btnLoadMore.setVisibility(GONE);
                        }

                        if (hadFocusInside || loadMoreHadFocus) {
                            post(new Runnable() {
                                @Override
                                public void run() {
                                    if (!UiHelper.isValidInteractiveFocus(findFocus(), ExploreScreenView.this)) {
                                        int cc = gridRv.getChildCount();
                                        if (loadMoreHadFocus && cc > 0) {
                                            UiHelper.requestTvFocus(gridRv.getChildAt(cc - 1));
                                        } else if (cc > 0) {
                                            UiHelper.requestTvFocus(gridRv.getChildAt(0));
                                        } else if (typeRow.getChildCount() > 0) {
                                            UiHelper.requestTvFocus(typeRow.getChildAt(0));
                                        }
                                    }
                                }
                            });
                        }
                    }

                    @Override
                    public void onError(String message, int httpCode) {
                        if (seq != reqSeq) return;
                        spinner.setVisibility(GONE);
                        spinner.setSpinning(false);
                    }
                });
    }

    private class GridAdapter extends MovieCardView.LazyAdapter {
        @NonNull
        @Override
        public MovieCardView.Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return MovieCardView.createHolder(parent.getContext(), MovieCardView.TYPE_VERTICAL, true,
                    new MovieCardView.OnMovieClickListener() {
                        @Override
                        public void onMovieClick(Models.MovieItem item) {
                            if (listener != null) listener.onOpenMovieDetail(item);
                        }
                    }, null);
        }

        @Override
        public void onBindViewHolder(@NonNull MovieCardView.Holder holder, int position) {
            MovieCardView.bind(holder, items.get(position), MovieCardView.TYPE_VERTICAL, position);
            final int pos = position;
            holder.itemView.setOnKeyListener(new OnKeyListener() {
                @Override
                public boolean onKey(View v, int keyCode, KeyEvent event) {
                    if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
                    if (keyCode == KeyEvent.KEYCODE_DPAD_UP && pos < 5 && countryRow.getChildCount() > 0) {
                        UiHelper.requestTvFocus(countryRow.getChildAt(0));
                        return true;
                    }
                    if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                        int total = items.size();
                        int lastRow = (total - 1) / 5;
                        int curRow = pos / 5;
                        if (curRow == lastRow && btnLoadMore.getVisibility() == VISIBLE) {
                            UiHelper.requestTvFocus(btnLoadMore);
                            return true;
                        }
                    }
                    return false;
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
