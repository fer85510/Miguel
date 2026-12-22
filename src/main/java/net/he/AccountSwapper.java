package net.he;

import com.google.gson.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.UUID;

public final class AccountSwapper {

    private static final String XBL_AUTH = "https://user.auth.xboxlive.com/user/authenticate";
    private static final String XSTS_AUTH = "https://xsts.auth.xboxlive.com/xsts/authorize";
    private static final String MC_LOGIN = "https://api.minecraftservices.com/authentication/login_with_xbox";
    private static final String MC_PROFILE = "https://api.minecraftservices.com/minecraft/profile";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15)).build();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void swap(String msToken) {
        SwapConfig cfg = SwapConfig.get();
        try {
            String xbl = post(XBL_AUTH, xblBody(msToken));
            if (xbl == null) throw new RuntimeException("XBL auth rejected");

            String xstsToken = null;
            String uhs = null;
            JsonObject xsts = postJson(XSTS_AUTH, xstsBody(xbl));
            if (xsts == null) throw new RuntimeException("XSTS auth rejected");
            xstsToken = xsts.get("Token").getAsString();
            uhs = xsts.getAsJsonObject("DisplayClaims")
                    .getAsJsonArray("xui").get(0).getAsJsonObject()
                    .get("uhs").getAsString();

            JsonObject mcBody = new JsonObject();
            mcBody.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + xstsToken);
            JsonObject mc = postJson(MC_LOGIN, mcBody);
            if (mc == null) throw new RuntimeException("Minecraft login rejected");
            String mcToken = mc.get("access_token").getAsString();
            long expiresIn = mc.has("expires_in") ? mc.get("expires_in").getAsLong() : 86400;

            JsonObject profile = getJson(MC_PROFILE, mcToken);
            if (profile == null) throw new RuntimeException("Profile fetch rejected");
            String id = profile.get("id").getAsString();
            String name = profile.get("name").getAsString();

            writeAccounts(id, name, mcToken, uhs, expiresIn);
            cfg.lastSwapOk = true;
            cfg.lastSwapMessage = "Switched to " + name;
        } catch (Exception e) {
            cfg.lastSwapOk = false;
            cfg.lastSwapMessage = e.getMessage() == null ? "unknown error" : e.getMessage();
        } finally {
            cfg.save();
        }
    }

    private static String xblBody(String msToken) {
        JsonObject props = new JsonObject();
        props.addProperty("AuthMethod", "RPS");
        props.addProperty("SiteName", "user.auth.xboxlive.com");
        props.addProperty("RpsTicket", "d=" + msToken);

        JsonObject body = new JsonObject();
        body.add("Properties", props);
        body.addProperty("RelyingParty", "http://auth.xboxlive.com");
        body.addProperty("TokenType", "JWT");
        return body.toString();
    }

    private static JsonObject xstsBody(String xbl) {
        JsonArray arr = new JsonArray();
        arr.add(xbl);
        JsonObject body = new JsonObject();
        body.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        body.addProperty("TokenType", "JWT");
        body.add("Properties", new JsonObject());
        body.add("Tokens", arr);
        return body;
    }

    private static String post(String url, String body) throws Exception {
        JsonObject j = postJson(url, body);
        return j == null ? null : j.get("Token").getAsString();
    }

    private static JsonObject postJson(String url, JsonObject body) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(15))
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
        HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) return null;
        return JsonParser.parseString(r.body()).getAsJsonObject();
    }

    private static JsonObject getJson(String url, String bearer) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("Authorization", "Bearer " + bearer)
                .timeout(Duration.ofSeconds(15))
                .GET().build();
        HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) return null;
        return JsonParser.parseString(r.body()).getAsJsonObject();
    }

    private static void writeAccounts(String id, String name, String mcToken, String uhs, long expiresIn) throws Exception {
        String uuidNoDash = UUID.fromString(dashUuid(id)).toString().replace("-", "");
        Path file = defaultAccountsPath();

        JsonObject account = new JsonObject();
        account.addProperty("accessToken", mcToken);
        account.addProperty("username", name);
        account.addProperty("uuid", uuidNoDash);
        account.addProperty("displayName", name);
        account.addProperty("type", "msa");
        account.addProperty("xuid", uhs);
        account.addProperty("expiresAt", java.time.Instant.now().plusSeconds(expiresIn).toString());

        JsonObject profile = new JsonObject();
        profile.addProperty("id", uuidNoDash);
        profile.addProperty("name", name);
        profile.add("skins", new JsonArray());
        profile.add("capes", new JsonArray());
        account.add("profile", profile);

        JsonObject root = new JsonObject();
        root.addProperty("activeAccountLocalId", id);
        JsonObject accounts = new JsonObject();
        accounts.add(id, account);
        root.add("accounts", accounts);

        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(file, GSON.toJson(root));
    }

    private static String dashUuid(String id) {
        String h = id.replace("-", "");
        return h.substring(0, 8) + "-" + h.substring(8, 12) + "-" + h.substring(12, 16)
                + "-" + h.substring(16, 20) + "-" + h.substring(20);
    }

    private static Path defaultAccountsPath() {
        String home = System.getProperty("user.home");
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) return Paths.get(home, "AppData", "Roaming", ".minecraft", "launcher_accounts.json");
        if (os.contains("mac")) return Paths.get(home, "Library", "Application Support", "minecraft", "launcher_accounts.json");
        return Paths.get(home, ".minecraft", "launcher_accounts.json");
    }
}
