package com.cmbchina.backend.runiu.domain.support;
import com.auth0.jwt.JWT;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.cmb.oa.one.account.oauth.client.model.OAuthToken;
import com.cmb.oa.one.account.oauth.client.token.TokenHelper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import java.util.Date;
/**
 * 模板代码：AccessToken 获取客户端
 * 基于 com.cmbchina.xcode.common.auth.AccessTokenClient 复制生成，
 * TokenHelper 仍引用外部包 com.cmb.oa.one.account.oauth.client.token.TokenHelper
 *
 * @author 80306488
 * @date 2026-12-03 16:33:00
 */
@Slf4j
@Data
@Component
public class AccessTokenClient {
    private static final long TEN_MINUTE = 600000L;
    private final TokenHelper tokenHelper;
    private String accessToken;
    private long expiresIn;
    public AccessTokenClient(final TokenHelper tokenHelper) {
        this.tokenHelper = tokenHelper;
    }
    public String getAccessToken() {
        long margin = expiresIn - System.currentTimeMillis();
        if (StringUtils.isBlank(accessToken) || expiresIn == 0 || margin < TEN_MINUTE) {
            log.info("当前AccessToken无效，重新生成AccessToken");
            generateAccessToken();
        }
        return accessToken;
    }
    public void generateAccessToken() {
        OAuthToken oAuthToken = tokenHelper.getClientToken();
        // 获取access_token
        accessToken = oAuthToken.getAccessToken();
        // 解析过期时间
        DecodedJWT accessTokenJwt = JWT.decode(accessToken);
        Date expiresAt = accessTokenJwt.getExpiresAt();
        expiresIn = expiresAt.getTime();
        log.info("AccessTokenClient生成accessToken成功，过期时间：{}", expiresAt);
    }
}

