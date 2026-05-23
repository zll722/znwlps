package com.logistics.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class AmapUtil {

    @Value("${amap.web.key}")
    private String webKey;

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();

    /**
     * 地理编码：地址 → 经纬度
     * @return [lng, lat] 或 null
     */
    public double[] geocode(String address) {
        try {
            String url = "https://restapi.amap.com/v3/geocode/geo?key=" + webKey
                    + "&address=" + URLEncoder.encode(address, StandardCharsets.UTF_8);
            String body = get(url);
            JSONObject obj = JSON.parseObject(body);
            if ("1".equals(obj.getString("status"))) {
                JSONArray geocodes = obj.getJSONArray("geocodes");
                if (!geocodes.isEmpty()) {
                    String location = geocodes.getJSONObject(0).getString("location");
                    String[] parts = location.split(",");
                    return new double[]{Double.parseDouble(parts[0]), Double.parseDouble(parts[1])};
                }
            }
        } catch (Exception e) {
            log.warn("地理编码失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 计算驾车距离（米）
     */
    public int calcDrivingDistance(BigDecimal fromLng, BigDecimal fromLat,
                                    BigDecimal toLng, BigDecimal toLat) {
        try {
            String url = "https://restapi.amap.com/v3/distance?key=" + webKey
                    + "&origins=" + fromLng + "," + fromLat
                    + "&destination=" + toLng + "," + toLat
                    + "&type=1";
            String body = get(url);
            JSONObject obj = JSON.parseObject(body);
            if ("1".equals(obj.getString("status"))) {
                JSONArray results = obj.getJSONArray("results");
                if (!results.isEmpty()) {
                    return results.getJSONObject(0).getIntValue("distance");
                }
            }
        } catch (Exception e) {
            log.warn("距离计算失败: {}", e.getMessage());
        }
        return -1;
    }

    /**
     * 两点间直线距离（km）Haversine公式
     */
    public static double calcDistance(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private String get(String url) throws Exception {
        Request request = new Request.Builder().url(url).get().build();
        try (Response response = client.newCall(request).execute()) {
            return response.body() != null ? response.body().string() : "{}";
        }
    }
}
