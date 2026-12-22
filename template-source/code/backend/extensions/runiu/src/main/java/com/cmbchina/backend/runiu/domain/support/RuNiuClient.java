package com.cmbchina.backend.runiu.domain.support;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.cmb.bee.commons.exceptions.BizException;
import com.cmbchina.backend.runiu.infrastructure.config.RuNiuConfig;
import com.cmbchina.backend.runiu.application.assembler.RuNiuAssembler;
import com.cmbchina.backend.runiu.application.dto.CreateRuNiuTicketResp;
import com.cmbchina.backend.runiu.application.dto.QueryRuNiuUserResp;
import com.cmbchina.backend.runiu.application.dto.RuNiuUserDTO;
import com.cmbchina.backend.runiu.application.dto.ReleaseConfirmItem;
import com.cmbchina.backend.runiu.application.dto.RuNiuTicketDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import com.cmb.oa.one.account.oauth.client.login.context.TokenContextHolder;
import com.cmb.oa.one.account.oauth.client.login.model.LocalToken;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.cmbchina.backend.runiu.domain.errorcode.BasicErrorCode.REMOTE_CALL_ERROR;
import static com.cmbchina.backend.runiu.domain.errorcode.BasicErrorCode.RUNIU_TICKET_CREATE_ERROR;
/**
 * 模板代码：封装对接流程系统创建并提交工单的接口
 * 基于 RuNiuClient#createSubmitTicket 及其依赖链裁剪生成，仅保留创建提交工单所需能力
 *
 * @author 80306488
 * @date 2026-12-03 16:11:00
 */
@Slf4j
@Component
public class RuNiuClient {
    @Resource(name = "restTemplateClientForOuterRouting")
    private RestTemplate restTemplate;
    @Resource
    private RuNiuConfig runNiuConfig;
    @Resource
    private RuNiuAssembler ruNiuAssembler;
    @Resource
    private AccessTokenClient accessTokenClient;

    /**
     * 创建流程系统工单并提交
     */
    public RuNiuTicketDTO createSubmitTicket(List<ReleaseConfirmItem> fields, String relatedKey) {
        MultiValueMap<String, Object> params = new LinkedMultiValueMap<>(16);
        // 这里暂时写死为80306488 后续需要依赖统一的interceptor来达到目的
        params.add("username", TokenContextHolder.get().getYstId());
        params.add("fields", fields);
        params.add("related_key", relatedKey);
        HttpHeaders headers = new HttpHeaders();
        List<MediaType> mediaType = Collections.singletonList(MediaType.APPLICATION_JSON);
        headers.setAccept(mediaType);
        headers.add("access-token", accessTokenClient.getAccessToken());
        headers.add("Content-Type", "multipart/form-data");
        headers.add("Accept-Charset", "UTF-8");
        HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(params, headers);
        RuNiuTicketDTO ticketDTO = null;
        try {
            ResponseEntity<JSONObject> responseEntity = restTemplate.exchange(runNiuConfig.getCreateRuNiuTicketUrl(),
                    HttpMethod.POST, entity, JSONObject.class);
            if (!HttpStatus.OK.equals(responseEntity.getStatusCode())) {
                log.error("创建和提交流程系统工单失败");
                throw new BizException(REMOTE_CALL_ERROR, "流程系统", "创建和提交工单失败");
            }
            if (responseEntity.getBody() != null) {
                String body = JSON.toJSONString(responseEntity.getBody());
                CreateRuNiuTicketResp resp = JSON.parseObject(body, CreateRuNiuTicketResp.class);
                if (Boolean.FALSE.equals(resp.getResult())) {
                    log.error(resp.getMessage());
                    throw new BizException(RUNIU_TICKET_CREATE_ERROR, resp.getMessage());
                }
                ticketDTO = ruNiuAssembler.convertCreateRuNiuTicketResp2RuNiuTicketDTO(resp);
            }
        } catch (Exception e) {
            log.error("调用流程系统创建工单失败，{}", e.getMessage());
            throw new BizException(REMOTE_CALL_ERROR, "流程系统", "创建和提交工单失败");
        }
        return ticketDTO;
    }

    private String getYhtId(String sapId) {
        RuNiuUserDTO userDTO = getUser(Collections.singletonList(sapId)).get(0);
        if (userDTO == null) {
            return StringUtils.EMPTY;
        }
        return userDTO.getYstId();
    }

    public List<RuNiuUserDTO> getUser(List<String> sapIdList) {
        Map<String, List<String>> paramMap = new HashMap<>(1);
        paramMap.put("sap_id", sapIdList);
        MultiValueMap<String, Object> params = new LinkedMultiValueMap<>(1);
        params.add("condition", paramMap);
        JSONObject user = new JSONObject();
        JSONObject condition = new JSONObject();
        user.put("sap_id", sapIdList);
        condition.put("condition", user);
        HttpHeaders headers = new HttpHeaders();
        List<MediaType> mediaType = Collections.singletonList(MediaType.APPLICATION_JSON);
        headers.setAccept(mediaType);
        headers.add("access-token", accessTokenClient.getAccessToken());
        headers.add("Accept-Charset", "UTF-8");
        headers.add("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        HttpEntity<JSONObject> entity = new HttpEntity<>(condition, headers);
        List<RuNiuUserDTO> ruNiuUserDTOList = new ArrayList<>();
        try {
            ResponseEntity<JSONObject> responseEntity = restTemplate.exchange(runNiuConfig.getQueryUserUrl(),
                    HttpMethod.POST, entity, JSONObject.class);
            if (!HttpStatus.OK.equals(responseEntity.getStatusCode())) {
                log.error("查询用户信息失败，sapIdList: {}", sapIdList);
                throw new BizException(REMOTE_CALL_ERROR, "流程系统", "查询流程系统用户信息失败");
            }
            if (responseEntity.getBody() != null) {
                String body = JSON.toJSONString(responseEntity.getBody());
                QueryRuNiuUserResp resp = JSON.parseObject(body, QueryRuNiuUserResp.class);
                ruNiuUserDTOList = resp.getData().getItems();
            }
        } catch (Exception e) {
            log.error("查询流程系统用户信息失败，sapIdList: {}", sapIdList);
            throw new BizException(REMOTE_CALL_ERROR, "流程系统", "查询流程系统用户信息失败");
        }
        return ruNiuUserDTOList;
    }
}

