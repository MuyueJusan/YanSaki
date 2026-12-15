package top.yansaki.shed.cardm3;

import android.content.Context;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;

import top.yansaki.shed.AiProxy;

/**
 * Single source of truth for resolving card-editor API configuration and executing
 * non-streaming persona generation over OpenAI / Anthropic / Gemini / Vertex AI.
 *
 * Provider metadata (`__ys_providers`) is pushed from the WebView page (never duplicated in Java).
 */
public final class CardAiClient {

    public static final class Config {
        public String sourceLabel;
        public String provider;
        public String proto;
        public String baseUrl;
        public String apiKey;
        public String model;
        public double temperature;
        public int maxTokens;
        public String firstSeg;
        public String authMode;
        public String project;
        public String location;
        public String saJson;
    }

    private CardAiClient() { }

    public static Config resolveConfig(Context ctx) {
        Config cfg = new Config();
        cfg.sourceLabel = "API 全局配置";
        cfg.provider = "openai";
        cfg.proto = "openai";
        cfg.baseUrl = "https://api.openai.com/v1";
        cfg.apiKey = "";
        cfg.model = "";
        cfg.temperature = 0.8;
        cfg.maxTokens = 2048;
        cfg.firstSeg = "";
        cfg.authMode = "key";
        cfg.project = "";
        cfg.location = "global";
        cfg.saJson = "";

        JSONObject globalObj = parseObj(CardStore.get(ctx, "apiGlobalCfg"));
        JSONObject stAiObj = parseObj(CardStore.get(ctx, "stAiCfg"));
        JSONObject chatObj = parseObj(CardStore.get(ctx, "aiChatConfig"));

        boolean ownMode = stAiObj != null && "own".equals(stAiObj.optString("mode", "follow"));
        JSONObject src = ownMode ? stAiObj : (globalObj != null ? globalObj : chatObj);
        cfg.sourceLabel = ownMode ? "编写器独立配置" : "API 全局配置";

        if (src != null) {
            cfg.provider = src.optString("provider", "openai");
            cfg.baseUrl = trimSlash(src.optString("baseUrl", ""));
            cfg.apiKey = src.optString("apiKey", "").trim();
            cfg.model = src.optString("model", "").trim();
            cfg.temperature = src.optDouble("temperature", 0.8);
            cfg.maxTokens = Math.max(2048, src.optInt("maxTokens", 2048));
            cfg.firstSeg = src.optString("firstSeg", "");
            cfg.authMode = "sa".equals(src.optString("authMode", "key")) ? "sa" : "key";
            cfg.project = src.optString("project", "").trim();
            cfg.location = src.optString("location", "global").trim();
            if (cfg.location.isEmpty()) cfg.location = "global";
            cfg.saJson = src.optString("saJson", "").trim();
            if (ownMode) {
                cfg.proto = src.optString("proto", "");
            }
        }

        // Fill default baseUrl & proto from __ys_providers pushed by page
        JSONArray providers = parseArr(CardStore.get(ctx, "__ys_providers"));
        if (providers != null) {
            for (int i = 0; i < providers.length(); i++) {
                JSONArray row = providers.optJSONArray(i);
                if (row != null && row.length() >= 4 && cfg.provider.equals(row.optString(0, ""))) {
                    if (cfg.baseUrl.isEmpty()) cfg.baseUrl = trimSlash(row.optString(2, ""));
                    if (cfg.proto == null || cfg.proto.isEmpty()) cfg.proto = row.optString(3, "openai");
                    break;
                }
            }
        }
        if (cfg.proto == null || cfg.proto.isEmpty()) {
            if ("anthropic".equals(cfg.provider)) cfg.proto = "anthropic";
            else if ("gemini".equals(cfg.provider) || "vertex".equals(cfg.provider)) cfg.proto = "gemini";
            else cfg.proto = "openai";
        }
        return cfg;
    }

    public static boolean isLocalOrLanConfig(Config cfg) {
        if (cfg == null) return false;
        if ("ollama".equals(cfg.provider) || "lmstudio".equals(cfg.provider) || "vllm".equals(cfg.provider)) {
            return true;
        }
        return AiProxy.isPrivateOrLocalUrl(cfg.baseUrl);
    }

    public static String checkReady(Config cfg) {
        if (cfg.model == null || cfg.model.isEmpty()) {
            return "未配置模型名称（请先在网页端「API 全局配置」或「AI 助手」中填写模型）";
        }
        if ("vertex".equals(cfg.provider) && "sa".equals(cfg.authMode)) {
            if (cfg.saJson == null || cfg.saJson.isEmpty()) {
                return "Vertex 完整模式未填写 Service Account JSON";
            }
            return null;
        }
        if (cfg.baseUrl == null || cfg.baseUrl.isEmpty()) {
            return "未填写接口地址 Base URL";
        }
        if ((cfg.apiKey == null || cfg.apiKey.isEmpty()) && !isLocalOrLanConfig(cfg)) {
            return "未填写 API Key（请在网页端「API 全局配置」中填写）";
        }
        return null;
    }

    public static String generatePersona(Context ctx, String sysPrompt, String userPrompt) throws Exception {
        return cleanPersonaOutput(chatRaw(ctx, sysPrompt, userPrompt, 2048));
    }

    public static String chatRaw(Context ctx, String sysPrompt, String userPrompt, int minMaxTokens) throws Exception {
        Config cfg = resolveConfig(ctx);
        String err = checkReady(cfg);
        if (err != null) throw new IOException(err);
        if (minMaxTokens > cfg.maxTokens) cfg.maxTokens = minMaxTokens;

        String finalSys = sysPrompt == null ? "" : sysPrompt;
        if (cfg.firstSeg != null && !cfg.firstSeg.trim().isEmpty()) {
            finalSys = cfg.firstSeg.trim() + "\n\n" + finalSys;
        }

        if ("anthropic".equals(cfg.proto)) {
            return callAnthropic(cfg, finalSys, userPrompt);
        }
        if ("gemini".equals(cfg.proto)) {
            return callGemini(cfg, finalSys, userPrompt);
        }
        return callOpenAi(cfg, finalSys, userPrompt);
    }

    private static String callOpenAi(Config cfg, String sys, String user) throws Exception {
        String base = trimSlash(cfg.baseUrl);
        String url = base.endsWith("/chat/completions") ? base : (base + "/chat/completions");
        JSONObject body = new JSONObject();
        body.put("model", cfg.model);
        body.put("temperature", cfg.temperature);
        body.put("max_tokens", cfg.maxTokens);
        body.put("stream", false);
        JSONArray msgs = new JSONArray();
        if (!sys.isEmpty()) {
            JSONObject sm = new JSONObject();
            sm.put("role", "system");
            sm.put("content", sys);
            msgs.put(sm);
        }
        JSONObject um = new JSONObject();
        um.put("role", "user");
        um.put("content", user);
        msgs.put(um);
        body.put("messages", msgs);

        HttpURLConnection conn = openPost(url);
        if (cfg.apiKey != null && !cfg.apiKey.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + cfg.apiKey);
        }
        String respText = sendAndRead(conn, body.toString());
        JSONObject resp = new JSONObject(respText);
        JSONArray choices = resp.optJSONArray("choices");
        if (choices == null || choices.length() == 0) {
            throw new IOException("模型返回空 choices");
        }
        JSONObject msg = choices.getJSONObject(0).optJSONObject("message");
        return msg != null ? msg.optString("content", "") : "";
    }

    private static String callAnthropic(Config cfg, String sys, String user) throws Exception {
        String url = trimSlash(cfg.baseUrl) + "/messages";
        JSONObject body = new JSONObject();
        body.put("model", cfg.model);
        body.put("max_tokens", cfg.maxTokens);
        body.put("temperature", cfg.temperature);
        body.put("stream", false);
        if (!sys.isEmpty()) body.put("system", sys);
        JSONArray msgs = new JSONArray();
        JSONObject um = new JSONObject();
        um.put("role", "user");
        um.put("content", user);
        msgs.put(um);
        body.put("messages", msgs);

        HttpURLConnection conn = openPost(url);
        if (cfg.apiKey != null && !cfg.apiKey.isEmpty()) {
            conn.setRequestProperty("x-api-key", cfg.apiKey);
        }
        conn.setRequestProperty("anthropic-version", "2023-06-01");
        String respText = sendAndRead(conn, body.toString());
        JSONObject resp = new JSONObject(respText);
        JSONArray content = resp.optJSONArray("content");
        StringBuilder sb = new StringBuilder();
        if (content != null) {
            for (int i = 0; i < content.length(); i++) {
                JSONObject block = content.optJSONObject(i);
                if (block != null && "text".equals(block.optString("type", ""))) {
                    sb.append(block.optString("text", ""));
                }
            }
        }
        return sb.toString();
    }

    private static String callGemini(Config cfg, String sys, String user) throws Exception {
        String model = cfg.model;
        if (model.startsWith("models/")) model = model.substring(7);
        String encModel = URLEncoder.encode(model, "UTF-8").replace("+", "%20");

        String url;
        String bearer = null;
        if ("vertex".equals(cfg.provider)) {
            String loc = (cfg.location == null || cfg.location.isEmpty()) ? "global" : cfg.location;
            String host = "global".equals(loc)
                    ? "https://aiplatform.googleapis.com"
                    : ("https://" + loc + "-aiplatform.googleapis.com");
            if ("sa".equals(cfg.authMode)) {
                JSONObject sa = new JSONObject(cfg.saJson);
                String proj = cfg.project.isEmpty() ? sa.optString("project_id", "") : cfg.project;
                if (proj.isEmpty()) throw new IOException("Vertex 完整模式缺少 project_id");
                bearer = fetchVertexAccessToken(sa);
                url = host + "/v1/projects/" + URLEncoder.encode(proj, "UTF-8")
                        + "/locations/" + URLEncoder.encode(loc, "UTF-8")
                        + "/publishers/google/models/" + encModel + ":generateContent";
            } else {
                url = host + "/v1/publishers/google/models/" + encModel
                        + ":generateContent?key=" + URLEncoder.encode(cfg.apiKey, "UTF-8");
            }
        } else {
            String base = cfg.baseUrl.isEmpty() ? "https://generativelanguage.googleapis.com" : trimSlash(cfg.baseUrl);
            String path = base.contains("/v1beta") || base.contains("/v1")
                    ? ("/models/" + encModel + ":generateContent")
                    : ("/v1beta/models/" + encModel + ":generateContent");
            url = base + path + (cfg.apiKey != null && !cfg.apiKey.isEmpty()
                    ? ("?key=" + URLEncoder.encode(cfg.apiKey, "UTF-8")) : "");
        }

        JSONObject body = new JSONObject();
        if (!sys.isEmpty()) {
            JSONObject sysPart = new JSONObject();
            sysPart.put("text", sys);
            JSONArray sp = new JSONArray();
            sp.put(sysPart);
            JSONObject sysInst = new JSONObject();
            sysInst.put("parts", sp);
            body.put("systemInstruction", sysInst);
        }
        JSONObject uPart = new JSONObject();
        uPart.put("text", user);
        JSONArray up = new JSONArray();
        up.put(uPart);
        JSONObject uMsg = new JSONObject();
        uMsg.put("role", "user");
        uMsg.put("parts", up);
        JSONArray contents = new JSONArray();
        contents.put(uMsg);
        body.put("contents", contents);

        JSONObject genCfg = new JSONObject();
        genCfg.put("temperature", cfg.temperature);
        genCfg.put("maxOutputTokens", cfg.maxTokens);
        body.put("generationConfig", genCfg);

        HttpURLConnection conn = openPost(url);
        if (bearer != null) {
            conn.setRequestProperty("Authorization", "Bearer " + bearer);
        }
        String respText = sendAndRead(conn, body.toString());
        JSONObject resp = new JSONObject(respText);
        JSONArray cands = resp.optJSONArray("candidates");
        if (cands == null || cands.length() == 0) {
            throw new IOException("Gemini 返回空 candidates");
        }
        JSONObject content = cands.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content != null ? content.optJSONArray("parts") : null;
        StringBuilder sb = new StringBuilder();
        if (parts != null) {
            for (int i = 0; i < parts.length(); i++) {
                JSONObject p = parts.optJSONObject(i);
                // Filter Gemini 2.5 thinking parts
                if (p != null && !p.optBoolean("thought", false)) {
                    sb.append(p.optString("text", ""));
                }
            }
        }
        return sb.toString();
    }

    private static String fetchVertexAccessToken(JSONObject sa) throws Exception {
        String email = sa.optString("client_email", "");
        String pem = sa.optString("private_key", "");
        String tokenUri = sa.optString("token_uri", "https://oauth2.googleapis.com/token");
        if (email.isEmpty() || pem.isEmpty()) {
            throw new IOException("Service Account JSON 缺少 client_email 或 private_key");
        }
        long now = System.currentTimeMillis() / 1000L;
        JSONObject header = new JSONObject();
        header.put("alg", "RS256");
        header.put("typ", "JWT");
        JSONObject claim = new JSONObject();
        claim.put("iss", email);
        claim.put("scope", "https://www.googleapis.com/auth/cloud-platform");
        claim.put("aud", tokenUri);
        claim.put("iat", now);
        claim.put("exp", now + 3600);

        String signingInput = b64Url(header.toString().getBytes(StandardCharsets.UTF_8))
                + "." + b64Url(claim.toString().getBytes(StandardCharsets.UTF_8));
        String cleaned = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");
        byte[] keyBytes = Base64.decode(cleaned, Base64.DEFAULT);
        PrivateKey pk = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(pk);
        sig.update(signingInput.getBytes(StandardCharsets.US_ASCII));
        String jwt = signingInput + "." + b64Url(sig.sign());

        String form = "grant_type=" + URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", "UTF-8")
                + "&assertion=" + URLEncoder.encode(jwt, "UTF-8");
        HttpURLConnection conn = (HttpURLConnection) new URL(tokenUri).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(30000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        String resp = sendAndRead(conn, form);
        String tok = new JSONObject(resp).optString("access_token", "");
        if (tok.isEmpty()) throw new IOException("未获取到 Vertex access_token");
        return tok;
    }

    private static HttpURLConnection openPost(String url) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(25000);
        conn.setReadTimeout(120000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        conn.setRequestProperty("Accept", "application/json");
        return conn;
    }

    private static String sendAndRead(HttpURLConnection conn, String body) throws IOException {
        try {
            OutputStream os = conn.getOutputStream();
            try {
                os.write(body.getBytes(StandardCharsets.UTF_8));
                os.flush();
            } finally {
                os.close();
            }
            int code = conn.getResponseCode();
            InputStream in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String text = readStream(in);
            if (code < 200 || code >= 300) {
                String snippet = text.length() > 240 ? text.substring(0, 240) + "…" : text;
                throw new IOException("HTTP " + code + ": " + snippet);
            }
            return text;
        } finally {
            conn.disconnect();
        }
    }

    private static String readStream(InputStream in) throws IOException {
        if (in == null) return "";
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            try { in.close(); } catch (IOException ignored) { }
        }
    }

    /**
     * Exact single-step cleaning matching web stPersonaText(): strip optional ``` fence only.
     */
    public static String cleanPersonaOutput(String raw) {
        if (raw == null) return "";
        String s = raw.replace("\r\n", "\n").replace('\r', '\n').trim();
        if (s.startsWith("```") && s.endsWith("```") && s.length() >= 6) {
            int nl = s.indexOf('\n');
            if (nl > 0 && nl < s.length() - 3) {
                s = s.substring(nl + 1, s.length() - 3).trim();
            }
        }
        return s;
    }

    private static String b64Url(byte[] b) {
        return Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
    }

    private static String trimSlash(String s) {
        if (s == null) return "";
        String out = s.trim();
        while (out.endsWith("/")) out = out.substring(0, out.length() - 1);
        return out;
    }

    private static JSONObject parseObj(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try { return new JSONObject(raw); } catch (Exception e) { return null; }
    }

    private static JSONArray parseArr(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try { return new JSONArray(raw); } catch (Exception e) { return null; }
    }
}
