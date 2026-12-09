package illa4257.i4Utils.http;

import illa4257.i4Utils.annotations.Experimental;
import illa4257.i4Utils.annotations.Export;
import illa4257.i4Utils.logger.i4Logger;
import illa4257.i4Utils.nio.tasks.BuffLand;
import illa4257.i4Utils.http.nio.NIOFactory;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;

import static illa4257.i4Utils.Str.notEmpty;

@Experimental
public class WebRequest {
    public static final i4Logger L = new i4Logger("WEB").registerHandler(i4Logger.INSTANCE);

    @Export
    public static final String
                GET = "GET",
                POST = "POST";

    public static final BiFunction<WebRequest, URI, SSLEngine>
            DEFAULT_SSL_ENGINE_FACTORY = (req, uri) ->
                req.sslContext.createSSLEngine(uri.getHost(), uri.getPort() != -1 ? uri.getPort() : 443),
            DEFAULT_SSL_ENGINE_FACTORY_NULL = (req, uri) -> {
                final SSLContext context = req.sslContext;
                if (context == null)
                    return null;
                return context.createSSLEngine(uri.getHost(), uri.getPort() != -1 ? uri.getPort() : 443);
            };

    public boolean keepAlive = true;
    public int readBufferSize = BuffLand.S1;

    public long connectTimeout = 1;
    public TimeUnit connectTimeoutUnit = TimeUnit.SECONDS;

    public String method;
    public URI uri;
    public List<Header> headers;
    public List<WebFactory> factories;

    public boolean http0_9 = false, http1_0 = false, http1_1 = true;

    public SSLContext sslContext;
    public BiFunction<WebRequest, URI, SSLEngine> sslEngineFactory;

    @Export
    public WebRequest() {
        this(null);
    }

    @Export
    public WebRequest(final WebRequest request) {
        if (request == null) {
            defaultSSL();
            method = "GET";
            uri = null;
            headers = new ArrayList<>();
            factories = new ArrayList<>();
            addBaseFactories();
            return;
        }
        sslContext = request.sslContext;
        sslEngineFactory = request.sslEngineFactory;
        method = request.method;
        uri = request.uri;
        final List<Header> h = request.headers;
        if (h != null)
            headers = new ArrayList<>(request.headers);
        else
            headers = new ArrayList<>();
        final List<WebFactory> f = request.factories;
        if (f != null)
            factories = new ArrayList<>(request.factories);
        else {
            factories = new ArrayList<>();
            addBaseFactories();
        }
        connectTimeout = request.connectTimeout;
        connectTimeoutUnit = request.connectTimeoutUnit;
        readBufferSize = request.readBufferSize;
        keepAlive = request.keepAlive;
        http0_9 = request.http0_9;
        http1_0 = request.http1_0;
        http1_1 = request.http1_1;
    }

    @Export
    public WebRequest(final String method, final String url) {
        defaultSSL();
        this.method = method != null && !method.isEmpty() ? method.toUpperCase() : "GET";
        try {
            uri = new URI(url);
        } catch (final URISyntaxException ex) {
            throw new RuntimeException(ex);
        }
        headers = new ArrayList<>();
        factories = new ArrayList<>();
        addBaseFactories();
    }

    @Export
    public WebRequest(final String method, final URI uri) {
        defaultSSL();
        this.method = method != null && !method.isEmpty() ? method.toUpperCase() : "GET";
        this.uri = uri;
        headers = new ArrayList<>();
        factories = new ArrayList<>();
        addBaseFactories();
    }

    @Export
    public WebRequest(final String method, final URL url) throws URISyntaxException {
        this(method, url.toURI());
    }

    @Export
    public WebRequest connectTimeout(final long timeout, final TimeUnit timeUnit) {
        connectTimeout = timeout;
        connectTimeoutUnit = timeUnit;
        return this;
    }

    @Export
    public WebRequest readBufferSize(final int bufferSize) {
        this.readBufferSize = bufferSize;
        return this;
    }

    @Export
    public WebRequest allProtocols(final boolean enabled) {
        this.http1_1 = this.http1_0 = this.http0_9 = enabled;
        return this;
    }

    @Export
    public WebRequest http0_9(final boolean enabled) {
        http0_9 = enabled;
        return this;
    }

    @Export
    public WebRequest http1_0(final boolean enabled) {
        http1_0 = enabled;
        return this;
    }

    @Export
    public WebRequest http1_1(final boolean enabled) {
        http1_1 = enabled;
        return this;
    }

    @Export
    public WebRequest method(final String method) {
        this.method = method != null && !method.isEmpty() ? method.toUpperCase() : "GET";
        return this;
    }

    @Export
    public WebRequest uri(final String uri) {
        try {
            this.uri = new URI(uri);
        } catch (final URISyntaxException ex) {
            throw new RuntimeException(ex);
        }
        return this;
    }

    @Export
    public WebRequest uri(final URI uri) {
        this.uri = uri;
        return this;
    }

    @Export
    public WebRequest uri(final URL url) {
        try {
            this.uri = url.toURI();
        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        }
        return this;
    }

    @Export
    public WebRequest clearHeaders() {
        headers.clear();
        return this;
    }

    @Export
    public WebRequest addHeader(final String name, final String value) {
        headers.add(new Header(notEmpty(name), value));
        return this;
    }

    @Export
    public WebRequest clearFactories() {
        factories.clear();
        return this;
    }

    @Export
    public WebRequest addFactory(final WebFactory factory) {
        factories.add(factory);
        return this;
    }

    @Export
    public WebRequest addBaseFactories() {
        factories.add(new NIOFactory());
        return this;
    }

    @Export
    public WebRequest keepAlive(final boolean keepAlive) {
        this.keepAlive = keepAlive;
        return this;
    }

    @Export
    public WebRequest defaultSSL() {
        try {
            sslContext = SSLContext.getDefault();
            if (sslContext != null)
                sslEngineFactory = WebRequest.DEFAULT_SSL_ENGINE_FACTORY;
            else
                sslEngineFactory = WebRequest.DEFAULT_SSL_ENGINE_FACTORY_NULL;
        } catch (final NoSuchAlgorithmException ex) {
            L.e(ex);
            sslContext = null;
            sslEngineFactory = WebRequest.DEFAULT_SSL_ENGINE_FACTORY_NULL;
        }
        return this;
    }

    @Export
    public WebRequest sslContext(final SSLContext context) {
        sslContext = context;
        sslEngineFactory = context != null ? WebRequest.DEFAULT_SSL_ENGINE_FACTORY : WebRequest.DEFAULT_SSL_ENGINE_FACTORY_NULL;
        return this;
    }

    @Export
    public SSLContext sslContext() {
        return sslContext;
    }

    @Export
    public BiFunction<WebRequest, URI, SSLEngine> sslEngineFactory() {
        return sslEngineFactory;
    }

    @Export
    public WebRequest sslEngineFactory(final BiFunction<WebRequest, URI, SSLEngine> factory) {
        sslEngineFactory = factory;
        return this;
    }

    @Export
    public CompletableFuture<WebConnection> openAsync(final URI uri) {
        final URI u;
        if (uri == null)
            u = Objects.requireNonNull(this.uri);
        else
            u = uri;
        final CompletableFuture<WebConnection> r = new CompletableFuture<>();
        final CompletableFuture<?>[] futures = factories.stream()
                .map(f -> f.getAsync(this, u))
                .toArray(CompletableFuture[]::new);
        if (futures.length == 0) {
            final CompletableFuture<WebConnection> fail = new CompletableFuture<>();
            fail.completeExceptionally(new RuntimeException("No factories"));
            return fail;
        }
        final AtomicInteger counter = new AtomicInteger(futures.length);
        for (final CompletableFuture<?> f : futures)
            f.whenComplete((con, ex) -> {
                if (con == null) {
                    if (counter.decrementAndGet() > 0)
                        return;
                    r.completeExceptionally(new RuntimeException("Can't make connection."));
                    for (final CompletableFuture<?> f1 : futures)
                        try {
                            f1.getNow(null);
                        } catch (final Exception e) {
                            if (e instanceof CompletionException) {
                                L.e(e.getCause());
                                continue;
                            }
                            L.e(e);
                        }
                    return;
                }
                if (r.complete((WebConnection) con))
                    for (final CompletableFuture<?> other : futures)
                        if (other != f && !other.cancel(true)) {
                            final WebConnection skip = (WebConnection) other.getNow(null);
                            if (skip == null || skip == con)
                                continue;
                            try {
                                skip.close();
                            } catch (final Throwable e) {
                                L.e(e);
                            }
                        }
            });
        return r;
    }

    @Export
    public CompletableFuture<WebConnection> openAsync() { return openAsync(this.uri); }

    @Export
    public WebConnection open(final URI uri) {
        return openAsync(uri).join();
    }

    @Export
    public WebConnection open() { return open(this.uri); }
}