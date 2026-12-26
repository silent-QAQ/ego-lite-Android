package dev.quietweb;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.content.Intent;

import org.json.JSONObject;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class MainActivity extends Activity {
    private WebView webView;
    private LocalApi localApi;
    private static final String ACTIONS =
            "(function(command,target,value){try{" +
            "const visible=e=>e&&e.getClientRects().length&&getComputedStyle(e).visibility==='visible';" +
            "const text=()=>document.body?document.body.innerText.slice(0,12000):'';" +
            "const key=Symbol.for('quietweb.current');" +
            "if(command==='snapshot'){const refs=new Map();window[key]=refs;const items=[];" +
            "for(const el of document.querySelectorAll('a[href],button,input,textarea,select,[role=\"button\"]')){" +
            "if(!visible(el))continue;const ref='e'+(refs.size+1);refs.set(ref,el);" +
            "const name=el.getAttribute('aria-label')||el.innerText||el.placeholder||el.name||'';" +
            "items.push({ref,role:el.getAttribute('role')||el.localName,name:name.trim().slice(0,100)});" +
            "if(items.length===150)break;}return {title:document.title,url:location.href,items,text:text()};}" +
            "if(command==='text')return {text:text()};" +
            "if(command==='navigate'){const url=new URL(value);if(!['http:','https:'].includes(url.protocol))throw Error('仅允许 HTTP(S) 页面');location.href=url.href;return {ok:true,url:url.href};}" +
            "const el=/^@?e\\d+$/.test(target)?window[key]&&window[key].get(target.replace('@','')):document.querySelector(target);" +
            "if(command==='wait')return {ready:!!(el&&visible(el))};" +
            "if(!el||!el.isConnected||!visible(el))throw Error('元素失效或不可见，请重新获取快照');" +
            "if(el.matches(':disabled'))throw Error('控件不可用');" +
            "if(command==='click')el.click();else if(command==='fill'){" +
            "if(!(el instanceof HTMLTextAreaElement||(el instanceof HTMLInputElement&&/^(text|search|url|email|tel|number)$/.test(el.type)))||el.readOnly)throw Error('需要可编辑的文本框');" +
            "const setter=Object.getOwnPropertyDescriptor(Object.getPrototypeOf(el),'value').set;setter.call(el,value);" +
            "for(const type of ['input','change'])el.dispatchEvent(new Event(type,{bubbles:true}));" +
            "}else throw Error('未知操作');return {ok:true};" +
            "}catch(err){return {error:String(err)}}})";

    @SuppressLint("SetJavaScriptEnabled")
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setUserAgentString("QuietWeb/0.1 Android");
        webView.setWebViewClient(new WebViewClient());
        setContentView(webView);
        localApi = new LocalApi(this);
        localApi.start();
        String initialUrl = getIntent().getDataString();
        webView.loadUrl(initialUrl == null ? "file:///android_asset/demo.html" : initialUrl);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.getDataString() != null && webView != null) webView.loadUrl(intent.getDataString());
    }

    public JSONObject command(String command, String target, String value) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        final String[] result = new String[1];
        String script = ACTIONS + "(" + JSONObject.quote(command) + "," +
                JSONObject.quote(target == null ? "" : target) + "," +
                JSONObject.quote(value == null ? "" : value) + ")";
        runOnUiThread(() -> webView.evaluateJavascript(script, value1 -> {
            result[0] = value1;
            latch.countDown();
        }));
        if (!latch.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("页面执行超时");
        return new JSONObject(result[0]);
    }

    @Override protected void onDestroy() {
        if (localApi != null) localApi.stop();
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
