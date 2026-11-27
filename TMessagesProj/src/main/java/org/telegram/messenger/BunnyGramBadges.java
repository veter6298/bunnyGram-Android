package org.telegram.messenger;

import android.os.SystemClock;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.tgnet.TLRPC;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;

public class BunnyGramBadges {
    private static final String ENDPOINT = "https://144-31-34-156.sslip.io:8090/v1/badges";
    private static final HashMap<Long, Long> EMOJIS = new HashMap<>();
    private static final HashMap<Long, String> TEXTS = new HashMap<>();
    private static final HashSet<Long> BLUE = new HashSet<>();
    private static final HashSet<Long> BANNED = new HashSet<>();
    private static volatile boolean fetching = false;
    private static long lastRequest = 0;

    public static void apply(TLRPC.User user) {
        if (user == null) {
            return;
        }
        long id = user.id;
        if (BLUE.contains(id)) {
            user.verified = true;
        }
        Long emoji = EMOJIS.get(id);
        if (emoji != null && user.emoji_status == null) {
            TLRPC.TL_emojiStatus status = new TLRPC.TL_emojiStatus();
            status.flags = 0;
            status.document_id = emoji;
            user.emoji_status = status;
        }
    }

    public static void fetch(final int account) {
        long now = SystemClock.elapsedRealtime();
        if (fetching || now - lastRequest < 30000) {
            return;
        }
        fetching = true;
        lastRequest = now;
        new Thread(() -> {
            HashMap<Long, Long> emojis = new HashMap<>();
            HashMap<Long, String> texts = new HashMap<>();
            HashSet<Long> blue = new HashSet<>();
            HashSet<Long> banned = new HashSet<>();
            final String[] error = new String[1];
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(ENDPOINT).openConnection();
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestProperty("Accept", "application/json");
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder builder = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    builder.append(line);
                }
                reader.close();
                JSONObject doc = new JSONObject(builder.toString());
                JSONArray blueIds = doc.optJSONArray("blueUserIds");
                if (blueIds != null) {
                    for (int i = 0; i < blueIds.length(); i++) {
                        blue.add(blueIds.optLong(i));
                    }
                }
                JSONArray bannedIds = doc.optJSONArray("bannedUserIds");
                if (bannedIds != null) {
                    for (int i = 0; i < bannedIds.length(); i++) {
                        banned.add(bannedIds.optLong(i));
                    }
                }
                JSONArray badges = doc.optJSONArray("badges");
                if (badges != null) {
                    for (int i = 0; i < badges.length(); i++) {
                        JSONObject row = badges.optJSONObject(i);
                        if (row == null) {
                            continue;
                        }
                        long uid = row.optLong("userId");
                        if (uid == 0) {
                            continue;
                        }
                        String emoji = row.optString("emojiId", null);
                        if (emoji != null && !emoji.isEmpty() && !"null".equals(emoji)) {
                            try {
                                emojis.put(uid, Long.parseLong(emoji));
                            } catch (Exception ignored) {
                            }
                        }
                        String caption = row.optString("signature", null);
                        if (caption != null && !caption.isEmpty() && !"null".equals(caption)) {
                            texts.put(uid, caption);
                        }
                    }
                }
            } catch (Exception e) {
                error[0] = String.valueOf(e.getMessage());
                FileLog.e("bunnygram badges fetch: " + e.getMessage());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
            final HashMap<Long, Long> finalEmojis = emojis;
            final HashMap<Long, String> finalTexts = texts;
            final HashSet<Long> finalBlue = blue;
            final HashSet<Long> finalBanned = banned;
            AndroidUtilities.runOnUIThread(() -> {
                EMOJIS.clear();
                EMOJIS.putAll(finalEmojis);
                TEXTS.clear();
                TEXTS.putAll(finalTexts);
                BLUE.clear();
                BLUE.addAll(finalBlue);
                BANNED.clear();
                BANNED.addAll(finalBanned);
                fetching = false;
                MessagesController controller = MessagesController.getInstance(account);
                if (controller != null) {
                    controller.applyBunnyBadges();
                }
                if (ApplicationLoader.applicationContext != null) {
                    String message = error[0] != null
                            ? "bunnyGram: ошибка бейджей " + error[0]
                            : "bunnyGram: бейджей " + EMOJIS.size() + ", синих " + BLUE.size();
                    Toast.makeText(ApplicationLoader.applicationContext, message, Toast.LENGTH_SHORT).show();
                }
            });
        }, "bunnygram-badges").start();
    }
}
