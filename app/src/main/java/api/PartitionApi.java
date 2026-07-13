package tv.biliclassic.api;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import tv.biliclassic.model.VideoCard;
import tv.biliclassic.util.NetWorkUtil;
import tv.biliclassic.util.SharedPreferencesUtil;
import tv.biliclassic.util.StringUtil;

public class PartitionApi {

    private static ArrayList<String> buildHeaders(String cookies) {
        ArrayList<String> headers = new ArrayList<String>();
        headers.add("User-Agent");
        headers.add("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
        headers.add("Accept");
        headers.add("application/json, text/plain, */*");
        headers.add("Accept-Language");
        headers.add("zh-CN,zh;q=0.9,en;q=0.8");
        headers.add("Referer");
        headers.add("https://www.bilibili.com/");
        headers.add("Origin");
        headers.add("https://www.bilibili.com");
        headers.add("Cookie");
        headers.add(cookies);
        return headers;
    }

    public static void getRegionVideos(List<VideoCard> videoCardList, int rid, int page) throws IOException, JSONException {
        String url = "https://api.bilibili.com/x/web-interface/dynamic/region";
        url += new NetWorkUtil.FormData().setUrlParam(true)
                .put("rid", rid)
                .put("pn", page)
                .put("ps", 20);

        String cookies = SharedPreferencesUtil.getString("cookies", "");
        ArrayList<String> headers = buildHeaders(cookies);

        JSONObject result = NetWorkUtil.getJson(url, headers);

        if (result.has("data") && !result.isNull("data")) {
            JSONObject data = result.getJSONObject("data");
            if (data.has("archives")) {
                JSONArray archives = data.getJSONArray("archives");
                for (int i = 0; i < archives.length(); i++) {
                    JSONObject card = archives.getJSONObject(i);

                    String bvid = card.getString("bvid");
                    if (bvid == null || bvid.length() == 0) {
                        continue;
                    }

                    String cover = card.getString("pic");
                    String title = card.getString("title");
                    String upName = card.getJSONObject("owner").getString("name");
                    String view = StringUtil.toWan(card.getJSONObject("stat").getInt("view"));
                    int danmaku = card.getJSONObject("stat").getInt("danmaku");
                    long aid = card.optLong("aid", 0);

                    videoCardList.add(new VideoCard(title, upName, view, cover, aid, bvid, danmaku));
                }
            }
        }
    }
}
