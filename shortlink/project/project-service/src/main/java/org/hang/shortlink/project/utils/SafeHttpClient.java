package org.hang.shortlink.project.utils;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;

/**
 * 带 SSRF 防护的出站 HTTP 客户端。
 *
 * <p>每一跳重定向都会重新校验目标地址，避免公网 URL 302 到内网或云元数据地址。</p>
 */
public final class SafeHttpClient {

    private static final int MAX_REDIRECTS = 5;

    public static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36";

    private SafeHttpClient() {
    }

    public static HttpURLConnection openConnection(String rawUrl,
                                                   String method,
                                                   int connectTimeoutMs,
                                                   int readTimeoutMs) throws IOException {
        URI uri = SsrfGuard.validateHttpUrl(rawUrl);
        for (int redirectCount = 0; redirectCount <= MAX_REDIRECTS; redirectCount++) {
            HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(connectTimeoutMs);
            connection.setReadTimeout(readTimeoutMs);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", USER_AGENT);

            int status = connection.getResponseCode();
            String location = connection.getHeaderField("Location");
            if (SsrfGuard.isRedirectStatus(status) && location != null && !location.isBlank()) {
                connection.disconnect();
                if (redirectCount == MAX_REDIRECTS) {
                    throw new IOException("重定向次数过多");
                }
                uri = SsrfGuard.resolveRedirect(uri, location);
                continue;
            }
            return connection;
        }
        throw new IOException("重定向次数过多");
    }

    public static Document fetchDocument(String rawUrl,
                                         int timeoutMs,
                                         int maxBodySize,
                                         String referrer) throws IOException {
        URI uri = SsrfGuard.validateHttpUrl(rawUrl);
        for (int redirectCount = 0; redirectCount <= MAX_REDIRECTS; redirectCount++) {
            Connection connection = Jsoup.connect(uri.toString())
                    .timeout(timeoutMs)
                    .maxBodySize(maxBodySize)
                    .userAgent(USER_AGENT)
                    .ignoreHttpErrors(true)
                    .ignoreContentType(true)
                    .followRedirects(false);
            if (referrer != null && !referrer.isBlank()) {
                connection.referrer(referrer);
            }
            Connection.Response response = connection.execute();

            int status = response.statusCode();
            String location = response.header("Location");
            if (SsrfGuard.isRedirectStatus(status) && location != null && !location.isBlank()) {
                if (redirectCount == MAX_REDIRECTS) {
                    throw new IOException("重定向次数过多");
                }
                uri = SsrfGuard.resolveRedirect(uri, location);
                continue;
            }
            return response.parse();
        }
        throw new IOException("重定向次数过多");
    }
}
