package util;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 二维码登录 token 管理器。
 * token 只保存在内存中，60 秒过期，并且扫码成功后只能使用一次。
 */
public class QRTokenManager {

    private static final long EXPIRE_TIME = 60 * 1000L;
    private static final Map<String, TokenInfo> tokenMap = Collections.synchronizedMap(new HashMap<String, TokenInfo>());

    public static String createToken() {
        String token = UUID.randomUUID().toString();
        long expireAt = System.currentTimeMillis() + EXPIRE_TIME;
        tokenMap.put(token, new TokenInfo(expireAt));
        return token;
    }

    public static VerifyResult markVerifiedByPhone(String token) {
        TokenInfo tokenInfo = getValidTokenInfo(token);
        if (tokenInfo == null) {
            return new VerifyResult(false, "二维码不存在或已过期");
        }
        if (tokenInfo.isUsed()) {
            return new VerifyResult(false, "二维码已经使用过");
        }

        tokenInfo.setVerified(true);
        return new VerifyResult(true, "扫码验证成功，请回到电脑端继续登录");
    }

    public static VerifyResult checkVerifiedForComputer(String token) {
        TokenInfo tokenInfo = getValidTokenInfo(token);
        if (tokenInfo == null) {
            return new VerifyResult(false, "二维码已过期，请重新登录");
        }
        if (tokenInfo.isUsed()) {
            return new VerifyResult(false, "二维码已经使用过");
        }
        if (!tokenInfo.isVerified()) {
            return new VerifyResult(false, "等待手机扫码确认");
        }

        tokenInfo.setUsed(true);
        tokenMap.remove(token);
        return new VerifyResult(true, "验证成功");
    }

    public static boolean isExpired(String token) {
        TokenInfo tokenInfo = tokenMap.get(token);
        if (tokenInfo == null) {
            return true;
        }
        boolean expired = System.currentTimeMillis() > tokenInfo.getExpireAt();
        if (expired) {
            tokenMap.remove(token);
        }
        return expired;
    }

    private static TokenInfo getValidTokenInfo(String token) {
        if (token == null || token.trim().length() == 0) {
            return null;
        }

        TokenInfo tokenInfo = tokenMap.get(token);
        if (tokenInfo == null) {
            return null;
        }

        if (System.currentTimeMillis() > tokenInfo.getExpireAt()) {
            tokenMap.remove(token);
            return null;
        }
        return tokenInfo;
    }

    private static class TokenInfo {
        private long expireAt;
        private boolean verified;
        private boolean used;

        public TokenInfo(long expireAt) {
            this.expireAt = expireAt;
            this.verified = false;
            this.used = false;
        }

        public long getExpireAt() {
            return expireAt;
        }

        public boolean isVerified() {
            return verified;
        }

        public void setVerified(boolean verified) {
            this.verified = verified;
        }

        public boolean isUsed() {
            return used;
        }

        public void setUsed(boolean used) {
            this.used = used;
        }
    }

    public static class VerifyResult {
        private boolean success;
        private String message;

        public VerifyResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }
    }
}
