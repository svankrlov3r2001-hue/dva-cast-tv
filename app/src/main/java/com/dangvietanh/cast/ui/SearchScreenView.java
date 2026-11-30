package com.dangvietanh.cast.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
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
import java.util.Arrays;
import java.util.List;

public class SearchScreenView extends FrameLayout {

    public interface Listener {
        void onOpenMovieDetail(Models.MovieItem item);
    }

    private final ApiClient apiClient;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final EditText searchInput;
    private final TextView searchBtn;
    private final LinearLayout quickChipsRow;
    private final TextView resultHeadingTv;
    private final RecyclerView gridRv;
    private final UiHelper.SpinnerView spinner;

    private final List<Models.MovieItem> items = new ArrayList<>();
    private final GridAdapter adapter = new GridAdapter();
    private Runnable suggestRunnable;
    private int searchSeq = 0;

    private static final List<String> TRENDING_TAGS = Arrays.asList(
            "Hành động", "Kinh dị", "Anime", "Hàn Quốc", "Trung Quốc", "Khoa học viễn tưởng", "Tâm lý", "4K"
    );

    public SearchScreenView(Context context, ApiClient apiClient, Listener listener) {
        super(context);
        this.apiClient = apiClient;
        this.listener = listener;

        setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiHelper.dp(context, 20), UiHelper.dp(context, 16),
                UiHelper.dp(context, 20), UiHelper.dp(context, 14));
        root.setClipChildren(true);
        root.setClipToPadding(false);
        addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Search Bar Frosted Container (compact WRAP_CONTENT height; white border toggles directly on searchBar)
        final LinearLayout searchBar = new LinearLayout(context);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setClipChildren(false);
        searchBar.setClipToPadding(false);
        searchBar.setPadding(UiHelper.dp(context, 16), UiHelper.dp(context, 7),
                UiHelper.dp(context, 10), UiHelper.dp(context, 7));
        searchBar.setBackground(createSearchBarDrawable(context, false));
        searchBar.setElevation(UiHelper.dp(context, 12));

        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sbLp.bottomMargin = UiHelper.dp(context, 10);

        searchInput = new EditText(context);
        searchInput.setId(View.generateViewId());
        searchInput.setHint("Nhập tên phim, diễn viên hoặc từ khoá...");
        searchInput.setHintTextColor(UiHelper.COLOR_TEXT_MUTED);
        searchInput.setTextColor(Color.WHITE);
        searchInput.setTextSize(14f);
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchInput.setSingleLine(true);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setOnFocusChangeListener(new OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                searchBar.setBackground(createSearchBarDrawable(getContext(), hasFocus));
            }
        });
        searchBar.addView(searchInput, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        spinner = new UiHelper.SpinnerView(context);
        spinner.setVisibility(GONE);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(UiHelper.dp(context, 22), UiHelper.dp(context, 22));
        spLp.rightMargin = UiHelper.dp(context, 10);
        searchBar.addView(spinner, spLp);

        TextView clearBtn = makeBtn(context, "Xoá", false);
        clearBtn.setId(View.generateViewId());
        clearBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (suggestRunnable != null) handler.removeCallbacks(suggestRunnable);
                searchInput.setText("");
                performSearch("");
            }
        });
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cbLp.rightMargin = UiHelper.dp(context, 10);
        searchBar.addView(clearBtn, cbLp);

        searchBtn = makeBtn(context, "Tìm kiếm", true);
        searchBtn.setId(View.generateViewId());
        searchBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                hideKeyboard();
                Editable ed = searchInput.getText();
                performSearch(ed != null ? ed.toString().trim() : "");
            }
        });
        searchBar.addView(searchBtn);
        root.addView(searchBar, sbLp);

        searchInput.setNextFocusRightId(clearBtn.getId());
        clearBtn.setNextFocusLeftId(searchInput.getId());
        clearBtn.setNextFocusRightId(searchBtn.getId());
        searchBtn.setNextFocusLeftId(clearBtn.getId());

        // Quick Keyword Chips
        HorizontalScrollView chipScroll = new HorizontalScrollView(context);
        UiHelper.makeNonFocusable(chipScroll);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setClipChildren(false);
        chipScroll.setClipToPadding(false);
        quickChipsRow = new LinearLayout(context);
        quickChipsRow.setOrientation(LinearLayout.HORIZONTAL);
        quickChipsRow.setClipChildren(false);
        quickChipsRow.setClipToPadding(false);
        quickChipsRow.setPadding(UiHelper.dp(context, 6), UiHelper.dp(context, 5),
                UiHelper.dp(context, 6), UiHelper.dp(context, 5));
        chipScroll.addView(quickChipsRow);
        int firstChipId = View.NO_ID;
        for (int i = 0; i < TRENDING_TAGS.size(); i++) {
            final String tag = TRENDING_TAGS.get(i);
            TextView chip = makeBtn(context, tag, false);
            chip.setId(View.generateViewId());
            if (firstChipId == View.NO_ID) firstChipId = chip.getId();
            chip.setNextFocusUpId(searchInput.getId());
            chip.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    searchInput.setText(tag);
                    performSearch(tag);
                }
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = UiHelper.dp(context, 10);
            quickChipsRow.addView(chip, clp);
        }
        if (firstChipId != View.NO_ID) {
            searchInput.setNextFocusDownId(firstChipId);
            clearBtn.setNextFocusDownId(firstChipId);
            searchBtn.setNextFocusDownId(firstChipId);
        }
        LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        csLp.bottomMargin = UiHelper.dp(context, 12);
        root.addView(chipScroll, csLp);

        resultHeadingTv = new TextView(context);
        resultHeadingTv.setText("Phim đề xuất phổ biến");
        resultHeadingTv.setTextColor(UiHelper.COLOR_TEXT_PRIMARY);
        resultHeadingTv.setTextSize(18f);
        resultHeadingTv.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams rhLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rhLp.bottomMargin = UiHelper.dp(context, 10);
        root.addView(resultHeadingTv, rhLp);

        gridRv = new RecyclerView(context);
        UiHelper.makeNonFocusable(gridRv);
        GridLayoutManager searchLm = new GridLayoutManager(context, 5);
        searchLm.setItemPrefetchEnabled(false);
        gridRv.setLayoutManager(searchLm);
        gridRv.setItemAnimator(null);
        gridRv.setItemViewCacheSize(0);
        gridRv.setHasFixedSize(true);
        gridRv.setVerticalScrollBarEnabled(false);
        gridRv.setHorizontalScrollBarEnabled(false);
        gridRv.setClipChildren(true);
        gridRv.setClipToPadding(false);
        gridRv.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        gridRv.setClipToOutline(true);
        gridRv.setPadding(UiHelper.dp(context, 8), UiHelper.dp(context, 10), UiHelper.dp(context, 8), UiHelper.dp(context, 20));
        gridRv.setAdapter(adapter);
        UiHelper.attachLazyScrollLoader(gridRv);
        root.addView(gridRv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        searchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                boolean isEnterKey = event != null
                        && (event.getKeyCode() == KeyEvent.KEYCODE_ENTER || event.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER)
                        && event.getAction() == KeyEvent.ACTION_DOWN;
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE || isEnterKey) {
                    hideKeyboard();
                    Editable ed = searchInput.getText();
                    performSearch(ed != null ? ed.toString().trim() : "");
                    return true;
                }
                return false;
            }
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (suggestRunnable != null) handler.removeCallbacks(suggestRunnable);
                final String q = s.toString().trim();
                suggestRunnable = new Runnable() {
                    @Override
                    public void run() {
                        performSearch(q);
                    }
                };
                handler.postDelayed(suggestRunnable, 480L);
            }
        });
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

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        handler.removeCallbacksAndMessages(null);
    }

    public void onOpened() {
        if (items.isEmpty()) {
            performSearch("");
        }
        UiHelper.postTvFocus(searchInput);
    }

    public boolean hasValidFocus() {
        return UiHelper.isValidInteractiveFocus(findFocus(), this);
    }

    public boolean ensureValidFocus() {
        if (getVisibility() != VISIBLE) return false;
        return UiHelper.requestTvFocus(searchInput);
    }

    @Override
    public boolean requestFocus(int direction, Rect previouslyFocusedRect) {
        if (searchInput != null) {
            return UiHelper.requestTvFocus(searchInput);
        }
        return super.requestFocus(direction, previouslyFocusedRect);
    }

    private void performSearch(final String rawQuery) {
        if (suggestRunnable != null) {
            handler.removeCallbacks(suggestRunnable);
            suggestRunnable = null;
        }
        final String query = rawQuery != null ? rawQuery.trim() : "";
        final int seq = ++searchSeq;
        spinner.setVisibility(VISIBLE);
        spinner.setSpinning(true);

        if (query.isEmpty()) {
            resultHeadingTv.setText("Phim nổi bật được tìm kiếm nhiều");
            apiClient.fetchMoviesCatalog(1, 25, "all", "", "", "", "popular", new ApiClient.Callback<Models.CatalogResponse>() {
                @Override
                public void onSuccess(Models.CatalogResponse data) {
                    if (seq != searchSeq) return;
                    spinner.setVisibility(GONE);
                    spinner.setSpinning(false);
                    final boolean gridHadFocus = gridRv.hasFocus();
                    items.clear();
                    if (data != null && data.data != null) items.addAll(data.data);
                    adapter.notifyDataSetChanged();
                    gridRv.scrollToPosition(0);
                    if (gridHadFocus) {
                        gridRv.post(new Runnable() {
                            @Override
                            public void run() {
                                if (!UiHelper.isValidInteractiveFocus(findFocus(), SearchScreenView.this)) {
                                    if (gridRv.getChildCount() > 0) {
                                        UiHelper.requestTvFocus(gridRv.getChildAt(0));
                                    } else {
                                        UiHelper.requestTvFocus(searchInput);
                                    }
                                }
                            }
                        });
                    }
                }

                @Override
                public void onError(String message, int httpCode) {
                    if (seq != searchSeq) return;
                    spinner.setVisibility(GONE);
                    spinner.setSpinning(false);
                }
            });
            return;
        }

        resultHeadingTv.setText("Kết quả cho \"" + query + "\"");
        apiClient.fetchMoviesCatalog(1, 30, "all", "", "", query, "popular", new ApiClient.Callback<Models.CatalogResponse>() {
            @Override
            public void onSuccess(Models.CatalogResponse data) {
                if (seq != searchSeq) return;
                spinner.setVisibility(GONE);
                spinner.setSpinning(false);
                final boolean gridHadFocus = gridRv.hasFocus();
                items.clear();
                if (data != null && data.data != null) items.addAll(data.data);
                if (items.isEmpty()) {
                    resultHeadingTv.setText("Không tìm thấy phim phù hợp cho \"" + query + "\"");
                }
                adapter.notifyDataSetChanged();
                gridRv.scrollToPosition(0);
                if (gridHadFocus) {
                    gridRv.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!UiHelper.isValidInteractiveFocus(findFocus(), SearchScreenView.this)) {
                                if (gridRv.getChildCount() > 0) {
                                    UiHelper.requestTvFocus(gridRv.getChildAt(0));
                                } else {
                                    UiHelper.requestTvFocus(searchInput);
                                }
                            }
                        }
                    });
                }
            }

            @Override
            public void onError(String message, int httpCode) {
                if (seq != searchSeq) return;
                spinner.setVisibility(GONE);
                spinner.setSpinning(false);
                resultHeadingTv.setText("Không thể tải kết quả tìm kiếm. Vui lòng thử lại.");
            }
        });
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && searchInput != null && searchInput.getWindowToken() != null) {
                imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
            }
        } catch (Throwable ignored) {
        }
    }

    private static android.graphics.drawable.Drawable createSearchBarDrawable(Context ctx, boolean focused) {
        int fill = focused ? UiHelper.getGlassFocusedBackgroundColor() : UiHelper.getGlassBackgroundColor();
        int stroke = focused ? UiHelper.COLOR_FOCUS_BORDER : Color.argb(36, 255, 255, 255);
        float strokeDp = focused ? UiHelper.FOCUS_BORDER_DP : 1f;
        return UiHelper.createPillDrawable(ctx, 24, fill, stroke, strokeDp);
    }

    private TextView makeBtn(Context ctx, String text, boolean accent) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(13f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 9), UiHelper.dp(ctx, 16), UiHelper.dp(ctx, 9));
        UiHelper.applyFocusableGlassButton(tv, ctx, 22, accent);
        return tv;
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
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
