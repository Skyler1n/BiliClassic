package tv.biliclassic;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.Toast;
import android.support.v4.app.Fragment;

import java.util.List;
import java.util.ArrayList;

import tv.biliclassic.api.PartitionApi;
import tv.biliclassic.model.VideoCard;

public class HomeFragment extends Fragment {

    private LinearLayout partitionsContainer;
    private int[] mainCategories;
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.content_home, container, false);
        partitionsContainer = (LinearLayout) view.findViewById(R.id.partitions_container);

        mainCategories = TidData.getMainCategories();

        for (int i = 0; i < mainCategories.length; i++) {
            final int tid = mainCategories[i];
            final String name = TidData.getNameByTid(tid);
            addPartitionSection(name, tid, i);
        }
        return view;
    }

    private void addPartitionSection(final String partitionName, final int tid, final int index) {
        LayoutInflater inflater = LayoutInflater.from(getActivity());
        View section = inflater.inflate(R.layout.item_partition_section, partitionsContainer, false);

        TextView partitionNameView = (TextView) section.findViewById(R.id.partition_name);
        partitionNameView.setText(partitionName);

        LinearLayout partitionCard = (LinearLayout) section.findViewById(R.id.partition_card);
        partitionCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (getActivity() == null) return;
                Intent intent = PartitionDetailActivity.createIntent(getActivity(), tid);
                startActivity(intent);
            }
        });

        final ImageView video1 = (ImageView) section.findViewById(R.id.video1_cover);
        video1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(getActivity(), "加载中…", Toast.LENGTH_SHORT).show();
            }
        });

        final ImageView video2 = (ImageView) section.findViewById(R.id.video2_cover);
        video2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(getActivity(), "加载中…", Toast.LENGTH_SHORT).show();
            }
        });

        loadThumbnails(tid, video1, video2);

        partitionsContainer.addView(section);
    }

    private void loadThumbnails(final int tid, final ImageView video1, final ImageView video2) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final List<VideoCard> cards = new ArrayList<VideoCard>();
                    PartitionApi.getRegionVideos(cards, tid, 1);

                    if (getActivity() == null) return;

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (getActivity() == null) return;
                            if (cards.size() > 0) {
                                loadCover(video1, cards.get(0));
                            }
                            if (cards.size() > 1) {
                                loadCover(video2, cards.get(1));
                            }
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private void loadCover(final ImageView imageView, VideoCard card) {
        if (card.cover == null || card.cover.length() == 0) return;
        String url = card.cover;
        if (url.startsWith("https://")) {
            url = "http://" + url.substring(8);
        }
        final String finalUrl = url;
        final long aid = card.aid;
        final String bvid = card.bvid;

        imageView.setTag(finalUrl);

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    java.net.URL url = new java.net.URL(finalUrl);
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                    conn.connect();

                    java.io.InputStream is = conn.getInputStream();

                    android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
                    options.inJustDecodeBounds = true;
                    android.graphics.BitmapFactory.decodeStream(is, null, options);
                    is.close();
                    conn.disconnect();

                    int targetWidth = 160;
                    int targetHeight = 90;
                    int outWidth = options.outWidth;
                    int outHeight = options.outHeight;
                    int scale = 1;
                    if (outWidth > targetWidth || outHeight > targetHeight) {
                        scale = Math.max(outWidth / targetWidth, outHeight / targetHeight);
                        if (scale < 1) scale = 1;
                        if (scale > 8) scale = 8;
                    }

                    conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(8000);
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                    conn.connect();
                    is = conn.getInputStream();

                    options = new android.graphics.BitmapFactory.Options();
                    options.inSampleSize = scale;
                    options.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
                    final android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(is, null, options);
                    is.close();
                    conn.disconnect();

                    if (bitmap != null && getActivity() != null) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (getActivity() != null && imageView.getTag() != null
                                        && imageView.getTag().equals(finalUrl)) {
                                    imageView.setImageBitmap(bitmap);
                                    imageView.setTag(bitmap);

                                    imageView.setOnClickListener(new View.OnClickListener() {
                                        @Override
                                        public void onClick(View v) {
                                            if (getActivity() == null) return;
                                            Intent intent = new Intent(getActivity(), VideoDetailActivity.class);
                                            if (aid != 0) {
                                                intent.putExtra("aid", aid);
                                            } else if (bvid != null && bvid.length() > 0) {
                                                intent.putExtra("bvid", bvid);
                                            } else {
                                                return;
                                            }
                                            startActivity(intent);
                                        }
                                    });
                                }
                            }
                        });
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }
}
