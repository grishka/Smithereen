package smithereen.http;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.InetAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;

import smithereen.BuildInfo;
import smithereen.Config;

public class ExtendedHttpClient extends HttpClient{
	private final HttpClient realClient;
	private static final Logger LOG=LoggerFactory.getLogger(ExtendedHttpClient.class);
	private final boolean allowLocalNetworks;
	private final Redirect redirectPolicy;

	ExtendedHttpClient(HttpClient realClient, boolean allowLocalNetworks, Redirect redirectPolicy){
		this.realClient=realClient;
		this.allowLocalNetworks=allowLocalNetworks;
		this.redirectPolicy=redirectPolicy;
	}

	public static ExtendedHttpClientBuilder newBuilder(){
		return new ExtendedHttpClientBuilder(HttpClient.newBuilder());
	}

	@Override
	public Optional<CookieHandler> cookieHandler(){
		return realClient.cookieHandler();
	}

	@Override
	public Optional<Duration> connectTimeout(){
		return realClient.connectTimeout();
	}

	@Override
	public Redirect followRedirects(){
		return realClient.followRedirects();
	}

	@Override
	public Optional<ProxySelector> proxy(){
		return realClient.proxy();
	}

	@Override
	public SSLContext sslContext(){
		return realClient.sslContext();
	}

	@Override
	public SSLParameters sslParameters(){
		return realClient.sslParameters();
	}

	@Override
	public Optional<Authenticator> authenticator(){
		return realClient.authenticator();
	}

	@Override
	public Version version(){
		return realClient.version();
	}

	@Override
	public Optional<Executor> executor(){
		return realClient.executor();
	}

	@Override
	public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler) throws IOException, InterruptedException{
		if(!allowLocalNetworks)
			checkNotLocalIP(request);
		request=maybeAddUserAgent(request);
		if(redirectPolicy==Redirect.NEVER || !request.method().equals("GET")){
			return realClient.send(request, responseBodyHandler);
		}else{
			HttpResponse<T> resp=null;
			for(int i=0;i<5;i++){
				resp=realClient.send(request, responseBodyHandler);
				switch(resp.statusCode()){
					case 301, 302, 303, 307, 308 -> {
						String locationHeader=resp.headers().firstValue("location").orElse(null);
						if(locationHeader==null){
							LOG.trace("Not following {} redirect for {} because there's no Location header in the response", resp.statusCode(), request);
							return resp;
						}
						URI nextUri=request.uri().resolve(locationHeader);
						if(!"https".equals(nextUri.getScheme()) && !"http".equals(nextUri.getScheme())){
							LOG.trace("Not following {} redirect {} -> {} because of invalid destination protocol", resp.statusCode(), request.uri(), nextUri);
							return resp;
						}
						if(redirectPolicy!=Redirect.ALWAYS && "https".equals(request.uri().getScheme()) && "http".equals(nextUri.getScheme())){
							LOG.trace("Not following {} redirect {} -> {} because NORMAL policy doesn't permit redirects from HTTPS to HTTP", resp.statusCode(), request.uri(), nextUri);
							return resp;
						}
						HttpRequest nextReq=HttpRequest.newBuilder(request, (k, v)->true).uri(nextUri).build();
						LOG.trace("Following {} redirect {} -> {}", resp.statusCode(), request.uri(), nextUri);
						checkNotLocalIP(nextReq);
						request=nextReq;
					}
					default -> {
						return resp;
					}
				}
			}
			LOG.trace("Too many redirects for {}, giving up", request);
			return resp;
		}
	}

	@Override
	public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler){
		throw new UnsupportedOperationException("Async operations are not supported");
	}

	@Override
	public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler, HttpResponse.PushPromiseHandler<T> pushPromiseHandler){
		throw new UnsupportedOperationException("Async operations are not supported");
	}

	@Override
	public WebSocket.Builder newWebSocketBuilder(){
		return realClient.newWebSocketBuilder();
	}

	@Override
	public void shutdown(){
		realClient.shutdown();
	}

	@Override
	public boolean awaitTermination(Duration duration) throws InterruptedException{
		return realClient.awaitTermination(duration);
	}

	@Override
	public boolean isTerminated(){
		return realClient.isTerminated();
	}

	@Override
	public void shutdownNow(){
		realClient.shutdownNow();
	}

	@Override
	public void close(){
		realClient.close();
	}

	private void checkNotLocalIP(HttpRequest req) throws IOException{
		try{
			InetAddress[] ips=InetAddress.getAllByName(req.uri().getHost());
			for(InetAddress ip:ips){
				if(ip.isLoopbackAddress() || ip.isSiteLocalAddress() || ip.isLinkLocalAddress()){
					LOG.trace("Failing request {} because the domain {} resolves to a local IP {}", req, req.uri().getHost(), ip);
					throw new IOException("Can't make a request to this address");
				}
			}
		}catch(UnknownHostException ignored){}
	}

	private HttpRequest maybeAddUserAgent(HttpRequest req){
		if(req.headers().firstValue("user-agent").isPresent())
			return req;
		return HttpRequest.newBuilder(req, (k, v)->true)
				.header("User-Agent", "Smithereen/"+BuildInfo.VERSION+" (+https://"+Config.domain+"/)")
				.build();
	}
}
