package tv.biliclassic;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import tv.biliclassic.api.PartitionApi;
import tv.biliclassic.model.VideoCard;

public class PartitionDetailActivity extends BaseActivity {

    private HorizontalScrollView subTabsScroll;
    private LinearLayout subTabsContainer;
    private ScrollView scrollView;
    private ExpandableGridView gridView;
    private ProgressBar progressBar;
    private TextView emptyView;
    private LinearLayout footerContainer;
    private ProgressBar footerProgressBar;

    private RecommendGridAdapter adapter;
    private List<VideoCard> videoList = new ArrayList<VideoCard>();
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    private int currentRid;
    private String partitionName;
    private int currentPage = 1;
    private boolean isLoading = false;
    private boolean isEnd = false;

    private Map<String, Integer> subPartitions;
    private List<TextView> tabViews = new ArrayList<TextView>();
    private int selectedTabIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_partition_detail);

        int mainRid = getIntent().getIntExtra("rid", 1);
        partitionName = getIntent().getStringExtra("name");
        if (partitionName == null) {
            partitionName = "分区";
        }

        subPartitions = getSubPartitions(mainRid);
        if (subPartitions.isEmpty()) {
            subPartitions = new LinkedHashMap<String, Integer>();
            subPartitions.put("综合", mainRid);
        }
        currentRid = subPartitions.values().iterator().next();

        TextView titleText = (TextView) findViewById(R.id.title_text);
        if (titleText != null) {
            titleText.setText(partitionName + "分区");
        }

        ImageView btnBack = (ImageView) findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
        }

        subTabsScroll = (HorizontalScrollView) findViewById(R.id.sub_tabs_scroll);
        subTabsContainer = (LinearLayout) findViewById(R.id.sub_tabs_container);
        scrollView = (ScrollView) findViewById(R.id.scroll_view);
        gridView = (ExpandableGridView) findViewById(R.id.partition_grid);
        progressBar = (ProgressBar) findViewById(R.id.progress_bar);
        emptyView = (TextView) findViewById(R.id.empty_view);
        footerContainer = (LinearLayout) findViewById(R.id.footer_container);
        footerProgressBar = (ProgressBar) findViewById(R.id.footer_progress);

        footerContainer.setVisibility(View.GONE);

        gridView.setNumColumns(2);
        gridView.setVerticalSpacing(dpToPx(8));
        gridView.setHorizontalSpacing(dpToPx(8));
        gridView.setPadding(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4));

        adapter = new RecommendGridAdapter(this, videoList);
        gridView.setAdapter(adapter);

        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                VideoCard item = videoList.get(position);
                if (item == null) {
                    return;
                }
                Intent intent = new Intent(PartitionDetailActivity.this, VideoDetailActivity.class);
                if (item.aid != 0) {
                    intent.putExtra("aid", item.aid);
                } else if (item.bvid != null && item.bvid.length() > 0) {
                    intent.putExtra("bvid", item.bvid);
                } else {
                    Toast.makeText(PartitionDetailActivity.this, "无法获取视频信息", Toast.LENGTH_SHORT).show();
                    return;
                }
                startActivity(intent);
            }
        });

        gridView.setFocusable(false);

        scrollView.setFocusable(true);
        scrollView.setFocusableInTouchMode(true);
        scrollView.requestFocus();

        scrollView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    checkScrollToBottom();
                }
                return false;
            }
        });

        scrollView.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                            keyCode == KeyEvent.KEYCODE_PAGE_DOWN) {
                        new Handler().postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                checkScrollToBottom();
                            }
                        }, 150);
                    }
                }
                return false;
            }
        });

        buildSubTabs();
        loadVideos();
    }

    private void buildSubTabs() {
        subTabsContainer.removeAllViews();
        tabViews.clear();

        int index = 0;
        for (Map.Entry<String, Integer> entry : subPartitions.entrySet()) {
            final String name = entry.getKey();
            final int subRid = entry.getValue();
            final int tabIndex = index;

            TextView tab = new TextView(this);
            tab.setText(name);
            tab.setTextSize(14);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dpToPx(10), dpToPx(6), dpToPx(10), dpToPx(6));

            if (tabIndex == selectedTabIndex) {
                tab.setTextColor(Color.WHITE);
                tab.setBackgroundColor(0xFF9F3E6A);
            } else {
                tab.setTextColor(0xFFEEC0D5);
                tab.setBackgroundColor(0x00000000);
            }

            tab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (currentRid == subRid) {
                        return;
                    }
                    selectedTabIndex = tabIndex;
                    updateTabStyles();
                    currentRid = subRid;
                    currentPage = 1;
                    isEnd = false;
                    videoList.clear();
                    adapter.notifyDataSetChanged();
                    loadVideos();
                }
            });

            subTabsContainer.addView(tab);
            tabViews.add(tab);

            if (index < subPartitions.size() - 1) {
                View divider = new View(this);
                divider.setLayoutParams(new LinearLayout.LayoutParams(dpToPx(4), dpToPx(1)));
                subTabsContainer.addView(divider);
            }

            index++;
        }
    }

    private void updateTabStyles() {
        for (int i = 0; i < tabViews.size(); i++) {
            TextView tab = tabViews.get(i);
            if (i == selectedTabIndex) {
                tab.setTextColor(Color.WHITE);
                tab.setBackgroundColor(0xFF9F3E6A);
            } else {
                tab.setTextColor(0xFFEEC0D5);
                tab.setBackgroundColor(0x00000000);
            }
        }
    }

    private static Map<String, Integer> getSubPartitions(int rid) {
        LinkedHashMap<String, Integer> map = new LinkedHashMap<String, Integer>();
        switch (rid) {
            case 1: // 动画
                map.put("MAD·AMV", 24);
                map.put("MMD·3D", 25);
                map.put("短片·手书·配音", 47);
                map.put("手办·模玩", 210);
                map.put("特摄", 86);
                map.put("综合", 160);
                break;
            case 3: // 音乐
                map.put("原创音乐", 28);
                map.put("翻唱", 31);
                map.put("VOCALOID·UTAU", 30);
                map.put("演奏", 59);
                map.put("MV", 193);
                map.put("音乐现场", 29);
                map.put("综合", 130);
                break;
            case 4: // 游戏
                map.put("单机游戏", 17);
                map.put("电子竞技", 171);
                map.put("手机游戏", 172);
                map.put("网络游戏", 65);
                map.put("桌游棋牌", 173);
                map.put("GMV", 121);
                map.put("音游", 136);
                map.put("Mugen", 19);
                break;
            case 5: // 娱乐
                map.put("综艺", 71);
                map.put("明星", 137);
                map.put("Korea相关", 131);
                map.put("综合", 135);
                break;
            case 23: // 电影
                map.put("华语电影", 147);
                map.put("欧美电影", 145);
                map.put("日本电影", 146);
                map.put("综合", 83);
                break;
            case 11: // 电视剧
                map.put("连载剧集", 185);
                map.put("完结剧集", 184);
                map.put("特摄", 73);
                map.put("综合", 98);
                break;
            default:
                break;
        }
        return map;
    }

    private void checkScrollToBottom() {
        if (scrollView == null) return;
        View child = scrollView.getChildAt(0);
        if (child != null) {
            int scrollY = scrollView.getScrollY();
            int height = child.getHeight();
            int scrollViewHeight = scrollView.getHeight();
            if (scrollY + scrollViewHeight >= height - 30) {
                loadMoreVideos();
            }
        }
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }

    private void showFooter() {
        footerContainer.setVisibility(View.VISIBLE);
        if (footerProgressBar != null) {
            footerProgressBar.setVisibility(View.VISIBLE);
        }
    }

    private void hideFooter() {
        footerContainer.setVisibility(View.GONE);
    }

    private void loadVideos() {
        progressBar.setVisibility(View.VISIBLE);
        emptyView.setVisibility(View.GONE);
        gridView.setVisibility(View.GONE);
        hideFooter();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<VideoCard> items = new ArrayList<VideoCard>();
                    PartitionApi.getRegionVideos(items, currentRid, 1);

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            progressBar.setVisibility(View.GONE);
                            if (items == null || items.size() == 0) {
                                emptyView.setVisibility(View.VISIBLE);
                                gridView.setVisibility(View.GONE);
                                hideFooter();
                                return;
                            }
                            videoList.clear();
                            videoList.addAll(items);
                            adapter.notifyDataSetChanged();
                            gridView.setVisibility(View.VISIBLE);
                            currentPage = 2;
                            hideFooter();

                            if (items.size() < 20) {
                                isEnd = true;
                            }

                            scrollView.smoothScrollTo(0, 0);
                            scrollView.requestFocus();
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            progressBar.setVisibility(View.GONE);
                            emptyView.setText("加载失败: " + e.getMessage());
                            emptyView.setVisibility(View.VISIBLE);
                            Toast.makeText(PartitionDetailActivity.this, "加载失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void loadMoreVideos() {
        if (isLoading) {
            return;
        }
        if (isEnd) {
            return;
        }
        if (videoList.size() == 0) {
            return;
        }

        isLoading = true;
        showFooter();

        final int page = currentPage;

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<VideoCard> newItems = new ArrayList<VideoCard>();
                    PartitionApi.getRegionVideos(newItems, currentRid, page);

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            hideFooter();
                            isLoading = false;

                            if (newItems == null || newItems.size() == 0) {
                                isEnd = true;
                                return;
                            }

                            videoList.addAll(newItems);
                            adapter.notifyDataSetChanged();
                            currentPage = page + 1;

                            if (newItems.size() < 20) {
                                isEnd = true;
                            }

                            hideFooter();
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            hideFooter();
                            isLoading = false;
                            Toast.makeText(PartitionDetailActivity.this, "加载更多失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                    e.printStackTrace();
                }
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (adapter != null) {
            adapter.clearCache();
        }
    }
}
