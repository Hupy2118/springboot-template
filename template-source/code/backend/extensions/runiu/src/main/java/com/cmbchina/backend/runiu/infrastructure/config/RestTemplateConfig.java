package com.cmbchina.backend.runiu.infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.HttpClient;
import org.apache.http.impl.client.DefaultHttpRequestRetryHandler;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
@Slf4j
public class RestTemplateConfig {
    @Value("${spring.restTemplate.readTimeout:30000}")
    private int readTimeout;
    @Value("${spring.restTemplate.connectTimeout:5000}")
    private int connectTimeout;
    @Value("${spring.restTemplate.connectionRequestTimeout:2000}")
    private int connectionRequestTimeout;
    @Value("${spring.restTemplate.httpclient.maxTotal:100}")
    private int maxTotal;
    @Value("${spring.restTemplate.httpclient.maxConnectPerRoute:2}")
    private int maxConnectPerRoute;
    @Value("${spring.restTemplate.httpclient.enableRetry:true}")
    private boolean enableRetry;
    @Value("${spring.restTemplate.httpclient.retryTimes:3}")
    private int retryTimes;
    @Value("${spring.restTemplate.httpclient.evictIdleConnections:-1}")
    private long evictIdleConnections;
    @Value("${spring.restTemplate.httpclient.timeToAlive:30000}")
    private long timeToAlive;

    public static byte[] input2byte(InputStream inStream)
            throws IOException {
        ByteArrayOutputStream swapStream = new ByteArrayOutputStream();
        byte[] buff = new byte[100];
        int rc = 0;
        while ((rc = inStream.read(buff, 0, 100)) > 0) {
            swapStream.write(buff, 0, rc);
        }
        return swapStream.toByteArray();
    }

    @Bean(name = "restTemplateClientForOuterRouting")
    public RestTemplate restTemplateOuter(ClientHttpRequestFactory clientHttpRequestFactory) {
        RestTemplate restTemplate = new RestTemplate(clientHttpRequestFactory);
        //默认使用ISO-8859-1编码，此处修改为UTF-8
        List<HttpMessageConverter<?>> messageConverters = restTemplate.getMessageConverters();
        for (HttpMessageConverter<?> converter : messageConverters) {
            if (converter instanceof StringHttpMessageConverter) {
                ((StringHttpMessageConverter) converter).setDefaultCharset(StandardCharsets.UTF_8);
            }
        }
        //设置自定义异常处理
        restTemplate.setErrorHandler(new MyErrorHandler());
        //设置日志拦截器
        restTemplate.getInterceptors().add(new LoggingInterceptor());
        return restTemplate;
    }

    @Bean(name = "restTemplateClient")
    @LoadBalanced
    public RestTemplate restTemplate(ClientHttpRequestFactory clientHttpRequestFactory) {
        RestTemplate restTemplate = new RestTemplate(clientHttpRequestFactory);
        //默认使用ISO-8859-1编码，此处修改为UTF-8
        List<HttpMessageConverter<?>> messageConverters = restTemplate.getMessageConverters();
        for (HttpMessageConverter<?> converter : messageConverters) {
            if (converter instanceof StringHttpMessageConverter) {
                ((StringHttpMessageConverter) converter).setDefaultCharset(StandardCharsets.UTF_8);
            }
        }
        //设置自定义异常处理
        restTemplate.setErrorHandler(new MyErrorHandler());
        //设置日志拦截器
        restTemplate.getInterceptors().add(new LoggingInterceptor());
        return restTemplate;
    }

    @Bean
    public ClientHttpRequestFactory clientHttpRequestFactory(@Qualifier("devopsHttpClient") HttpClient httpClient) {
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory();
        factory.setHttpClient(httpClient);
        //客户端和服务端建立连接的超时时间,这里最大只能是20s,因为linux操作系统的tcp进行三次握手的默认超时时间是20s,,即便设置100s也是在20s后报错
        factory.setConnectTimeout(connectTimeout); //毫秒
        //即socketTime,数据响应读取超时时间，指的是两个相邻的数据包的间隔超时时间
        factory.setReadTimeout(readTimeout); //毫秒
        //连接不够用时从连接池获取连接的等待时间，必须设置。不宜过长，连接不够用时，等待时间过长将是灾难性的
        factory.setConnectionRequestTimeout(connectionRequestTimeout); //毫秒
        //必须使用BufferingClientHttpRequestFactory这个包装类，否则默认实现只允许读取一次响应流，日志输出那里读取之后，请求调用处再读取时会报错
        return new BufferingClientHttpRequestFactory(factory);
    }

    @Bean("devopsHttpClient")
    public HttpClient httpClient() {
        HttpClientBuilder httpClientBuilder = HttpClientBuilder.create();
        //使用Httpclient连接池的方式配置，同时支持netty，okHttp以及其他http框架，不推荐单独使用此配置设置Httpclient连接池连接保活机制,默认值-1
        //若要使用此配置，必须配置httpClientBuilder.evictIdleConnections(-1,TimeUnit.MILLISECONDS),
        // 第一次请求后timeToAlive时间，客户端会主动给服务端返回fin包断开连接
        PoolingHttpClientConnectionManager poolingHttpClientConnectionManager =
                new PoolingHttpClientConnectionManager(timeToAlive, TimeUnit.MILLISECONDS);
        //PoolingHttpClientConnectionManager poolingHttpClientConnectionManager = new
        // PoolingHttpClientConnectionManager();
        // 最大tcp连接数
        poolingHttpClientConnectionManager.setMaxTotal(maxTotal);
        // 同路由最大tcp连接数
        poolingHttpClientConnectionManager.setDefaultMaxPerRoute(maxConnectPerRoute);
        //配置连接池
        httpClientBuilder.setConnectionManager(poolingHttpClientConnectionManager);
        // 是否允许重试和重试次数
        httpClientBuilder.setRetryHandler(new DefaultHttpRequestRetryHandler(retryTimes, enableRetry));
        //周期时间驱逐超时连接，行内网络环境此时间不建议超过30s，推荐使用此配置设置Httpclient连接池连接保活机制
        httpClientBuilder.evictIdleConnections(evictIdleConnections, TimeUnit.MILLISECONDS);
        //设置默认请求头
        //List<Header> headers = getDefaultHeaders();
        //httpClientBuilder.setDefaultHeaders(headers);
        return httpClientBuilder.build();
    }

    public static class MyErrorHandler implements ResponseErrorHandler {
        @Override
        public boolean hasError(ClientHttpResponse response) throws IOException {
            return !response.getStatusCode().is2xxSuccessful();
        }

        @Override
        public void handleError(ClientHttpResponse response) throws IOException {
            //响应状态码错误时不抛出异常
            throw new HttpClientErrorException(response.getStatusCode(), response.getStatusText(),
                    response.getHeaders(), input2byte(response.getBody()), StandardCharsets.UTF_8);
        }
    }

    public static class LoggingInterceptor implements ClientHttpRequestInterceptor {
        @Override
        public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
            traceRequest(request, body);
            long start = System.currentTimeMillis();
            ClientHttpResponse response = execution.execute(request, body);
            long end = System.currentTimeMillis();
            traceResponse(body, request, response, (end - start) / 1000.0f);
            return response;
        }

        private void traceRequest(HttpRequest request, byte[] body) {
            String logInfo = "\n===========================request begin===========================\n" +
                    "URI : " + request.getURI() + "\n" +
                    "Method : " + request.getMethod() + "\n" +
                    "Headers : " + request.getHeaders() + "\n" +
                    "Request body: " + new String(body, StandardCharsets.UTF_8) + "\n" +
                    "===========================request end==============================";
            log.debug(logInfo);
        }

        private void traceResponse(byte[] body, HttpRequest request, ClientHttpResponse response, float time) throws IOException {
            StringBuilder inputStringBuilder = new StringBuilder();
            try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(response.getBody(),
                    StandardCharsets.UTF_8))) {
                String line = bufferedReader.readLine();
                while (line != null) {
                    inputStringBuilder.append(line);
                    line = bufferedReader.readLine();
                }
            }
            StringBuilder logInfo = new StringBuilder();
            if (response.getStatusCode().is2xxSuccessful()) {
                logInfo.append("\n===========================response begin===========================\n")
                        .append("TIME : ").append(time).append("s").append("\n")
                        .append("URI : ").append(request.getURI()).append("\n")
                        .append("Method : ").append(request.getMethod()).append("\n")
                        .append("Status code : ").append(response.getStatusCode()).append("\n")
                        .append("Headers : ").append(response.getHeaders()).append("\n")
                        .append("Response body: ").append(inputStringBuilder.toString()).append("\n")
                        .append("===========================response end==============================");
                log.debug(logInfo.toString());
            } else {
                logInfo.append("\n===========================response begin===========================\n")
                        .append("TIME : ").append(time).append("s").append("\n")
                        .append("URI : ").append(request.getURI()).append("\n")
                        .append("Method : ").append(request.getMethod()).append("\n")
                        .append("Headers : ").append(request.getHeaders()).append("\n")
                        .append("Request body : ").append(new String(body, StandardCharsets.UTF_8)).append("\n")
                        .append("Status code : ").append(response.getStatusCode()).append("\n")
                        .append("Headers : ").append(response.getHeaders()).append("\n")
                        .append("Response body: ").append(inputStringBuilder.toString()).append("\n")
                        .append("===========================response end==============================");
                log.error(logInfo.toString());
            }
        }
    }
}

