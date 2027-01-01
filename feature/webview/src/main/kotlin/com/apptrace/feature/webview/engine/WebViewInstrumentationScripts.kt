package com.apptrace.feature.webview.engine

import com.apptrace.core.common.constants.AppTraceConstants

/**
 * Bounded, opt-in JavaScript snippets for WebView DOM, storage, performance, and
 * fetch/XHR observation. Never injected automatically into untrusted origins unless
 * the developer explicitly attaches inspection.
 */
object WebViewInstrumentationScripts {

    /** Returns a safe snippet capturing DOM outline nodes up to [maxNodes]. */
    fun domSnapshotScript(maxNodes: Int = 120): String = """
        (function() {
          try {
            var out = [];
            function walk(node, depth) {
              if (!node || out.length >= $maxNodes || depth > 8) return;
              if (node.nodeType === 1) {
                var text = '';
                if (node.childNodes.length === 1 && node.firstChild.nodeType === 3) {
                  text = (node.firstChild.textContent || '').trim().slice(0, 80);
                }
                out.push({
                  tag: (node.tagName || '').toLowerCase(),
                  depth: depth,
                  domId: node.id || '',
                  className: (typeof node.className === 'string' ? node.className : '').slice(0, 80),
                  text: text
                });
                var children = node.children || [];
                for (var i = 0; i < children.length && out.length < $maxNodes; i++) {
                  walk(children[i], depth + 1);
                }
              }
            }
            walk(document.documentElement, 0);
            return JSON.stringify(out);
          } catch (e) {
            return JSON.stringify([{ tag: 'error', depth: 0, domId: '', className: '', text: String(e) }]);
          }
        })();
    """.trimIndent()

    /** Reads localStorage and sessionStorage keys/values (bounded) without executing mutations. */
    fun storageSnapshotScript(maxEntries: Int = 80): String = """
        (function() {
          var result = { origin: location.origin || '', local: [], session: [] };
          try {
            for (var i = 0; i < window.localStorage.length && result.local.length < $maxEntries; i++) {
              var k = window.localStorage.key(i);
              result.local.push({ key: k, value: String(window.localStorage.getItem(k) || '').slice(0, 240) });
            }
          } catch (_err) {
            /* localStorage unavailable on opaque or sandboxed origins. */
          }
          try {
            for (var j = 0; j < window.sessionStorage.length && result.session.length < $maxEntries; j++) {
              var sk = window.sessionStorage.key(j);
              result.session.push({ key: sk, value: String(window.sessionStorage.getItem(sk) || '').slice(0, 240) });
            }
          } catch (_err) {
            /* sessionStorage unavailable on opaque or sandboxed origins. */
          }
          return JSON.stringify(result);
        })();
    """.trimIndent()

    /** Samples Navigation Timing API metrics (if available in the current WebView engine). */
    fun performanceTimingScript(): String = """
        (function() {
          try {
            var nav = (performance.getEntriesByType && performance.getEntriesByType('navigation')[0]) || null;
            var resources = (performance.getEntriesByType && performance.getEntriesByType('resource')) || [];
            if (nav) {
              return JSON.stringify({
                ttfbMs: Math.round(nav.responseStart - nav.requestStart),
                domContentLoadedMs: Math.round(nav.domContentLoadedEventEnd - nav.startTime),
                pageLoadMs: Math.round(nav.loadEventEnd - nav.startTime),
                resourceCount: resources.length
              });
            }
            var t = performance.timing;
            if (t && t.navigationStart) {
              return JSON.stringify({
                ttfbMs: Math.max(0, t.responseStart - t.requestStart),
                domContentLoadedMs: Math.max(0, t.domContentLoadedEventEnd - t.navigationStart),
                pageLoadMs: Math.max(0, (t.loadEventEnd || Date.now()) - t.navigationStart),
                resourceCount: resources.length
              });
            }
            return JSON.stringify({});
          } catch (e) {
            return JSON.stringify({});
          }
        })();
    """.trimIndent()

    /**
     * Opt-in fetch/XHR observer that emits bounded events via `console.info` with a
     * structured prefix so no privileged `@JavascriptInterface` is required on untrusted pages.
     */
    fun networkObserverScript(): String = """
        (function() {
          if (window.__apptraceNetHooked) return 'already-hooked';
          window.__apptraceNetHooked = true;
          var PREFIX = '${NETWORK_LOG_PREFIX}';
          function emit(payload) {
            try {
              console.info(PREFIX + JSON.stringify(payload).slice(0, ${AppTraceConstants.WEBVIEW_MAX_PAYLOAD_CHARS}));
            } catch (_err) {
              /* Ignore non-serializable payloads so host page networking stays unaffected. */
            }
          }
          var origFetch = window.fetch;
          if (typeof origFetch === 'function') {
            window.fetch = function(input, init) {
              var start = Date.now();
              var url = (typeof input === 'string') ? input : (input && input.url) || '';
              var method = (init && init.method) || (input && input.method) || 'GET';
              return origFetch.apply(this, arguments).then(function(resp) {
                emit({ source: 'fetch', method: method, url: url, status: resp.status, durationMs: Date.now() - start });
                return resp;
              }).catch(function(err) {
                emit({ source: 'fetch', method: method, url: url, status: 0, durationMs: Date.now() - start, error: String(err) });
                throw err;
              });
            };
          }
          var origOpen = XMLHttpRequest.prototype.open;
          var origSend = XMLHttpRequest.prototype.send;
          XMLHttpRequest.prototype.open = function(method, url) {
            this.__atMethod = method || 'GET';
            this.__atUrl = url || '';
            return origOpen.apply(this, arguments);
          };
          XMLHttpRequest.prototype.send = function() {
            var xhr = this;
            var start = Date.now();
            xhr.addEventListener('loadend', function() {
              emit({ source: 'xhr', method: xhr.__atMethod || 'GET', url: xhr.__atUrl || '', status: xhr.status || 0, durationMs: Date.now() - start });
            });
            return origSend.apply(this, arguments);
          };
          return 'hooked';
        })();
    """.trimIndent()

    const val NETWORK_LOG_PREFIX = "__APPTRACE_WV_NET__:"
}
