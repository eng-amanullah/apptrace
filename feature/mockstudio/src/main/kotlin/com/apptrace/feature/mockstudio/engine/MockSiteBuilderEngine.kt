package com.apptrace.feature.mockstudio.engine

import com.apptrace.feature.mockstudio.model.MockSiteComponent
import com.apptrace.feature.mockstudio.model.MockSiteComponentType
import com.apptrace.feature.mockstudio.model.MockSitePage
import com.apptrace.feature.mockstudio.model.MockSiteProject
import java.util.UUID

/**
 * Pure Kotlin engine for manipulating mobile builder pages/components, undo/redo stacks,
 * and rendering responsive, XSS-escaped static HTML for local preview or export.
 */
object MockSiteBuilderEngine {

    fun defaultComponent(type: MockSiteComponentType): MockSiteComponent = when (type) {
        MockSiteComponentType.HEADER -> MockSiteComponent(id = newId(), type = type, title = "App Trace Demo Site", body = "Mocked local environment")
        MockSiteComponentType.HERO_SECTION -> MockSiteComponent(id = newId(), type = type, title = "Welcome to Mock Studio", body = "Build, inspect, and test WebView flows offline.", actionLabel = "Get Started")
        MockSiteComponentType.TEXT -> MockSiteComponent(id = newId(), type = type, title = "Section Copy", body = "Tap edit to customize this block.")
        MockSiteComponentType.BUTTON -> MockSiteComponent(id = newId(), type = type, title = "Continue", actionLabel = "Continue", actionTarget = "/next")
        MockSiteComponentType.IMAGE -> MockSiteComponent(id = newId(), type = type, title = "Banner Placeholder", body = "16:9 media slot")
        MockSiteComponentType.INPUT -> MockSiteComponent(id = newId(), type = type, title = "Email Address", body = "you@example.com")
        MockSiteComponentType.FORM -> MockSiteComponent(id = newId(), type = type, title = "Sign In Form", body = "email, password", actionLabel = "Submit")
        MockSiteComponentType.CARD -> MockSiteComponent(id = newId(), type = type, title = "Featured Plan", body = "Includes real WebView debugging & API mocking.")
        MockSiteComponentType.LIST -> MockSiteComponent(id = newId(), type = type, title = "Recent Items", body = "Item One\nItem Two\nItem Three")
        MockSiteComponentType.NAVIGATION_BAR -> MockSiteComponent(id = newId(), type = type, title = "Home | Docs | Account")
        MockSiteComponentType.MODAL -> MockSiteComponent(id = newId(), type = type, title = "Confirm Action", body = "This dialog is simulated in the mock page.", actionLabel = "OK")
        MockSiteComponentType.ALERT -> MockSiteComponent(id = newId(), type = type, title = "Sandbox Notice", body = "Running against virtual HTTPS local assets.")
        MockSiteComponentType.API_BLOCK -> MockSiteComponent(id = newId(), type = type, title = "Fetch Profile", apiMethod = "GET", apiEndpoint = "/api/v1/profile", actionLabel = "Call Mock API")
    }

    fun addComponent(page: MockSitePage, component: MockSiteComponent): MockSitePage =
        page.copy(components = page.components + component)

    fun removeComponent(page: MockSitePage, componentId: String): MockSitePage =
        page.copy(components = page.components.filterNot { it.id == componentId })

    fun moveComponent(page: MockSitePage, componentId: String, direction: Int): MockSitePage {
        val list = page.components.toMutableList()
        val index = list.indexOfFirst { it.id == componentId }
        if (index < 0) return page
        val target = (index + direction).coerceIn(0, list.lastIndex)
        if (target == index) return page
        val item = list.removeAt(index)
        list.add(target, item)
        return page.copy(components = list)
    }

    fun duplicateComponent(page: MockSitePage, componentId: String): MockSitePage {
        val index = page.components.indexOfFirst { it.id == componentId }
        if (index < 0) return page
        val copy = page.components[index].copy(id = newId(), title = "${page.components[index].title} (Copy)")
        val mutable = page.components.toMutableList()
        mutable.add(index + 1, copy)
        return page.copy(components = mutable)
    }

    /** Renders a complete standalone HTML5 document for [page] with safe HTML escaping. */
    fun renderPageHtml(project: MockSiteProject, page: MockSitePage): String {
        val blocksHtml = page.components.joinToString(separator = "\n") { comp ->
            renderComponentHtml(comp)
        }
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>${escapeHtml(project.name)} — ${escapeHtml(page.title)}</title>
              <style>
                body { font-family: -apple-system, Roboto, sans-serif; margin: 0; background: #F7F8FC; color: #191B24; }
                .wrap { max-width: 640px; margin: 0 auto; padding: 16px; display: flex; flex-direction: column; gap: 12px; }
                header, .nav { background: #004CCD; color: #fff; padding: 14px 16px; border-radius: 12px; }
                .card { background: #fff; border: 1px solid #C3C6D8; border-radius: 12px; padding: 14px; }
                .hero { background: #EFF4FF; border: 1px solid #B4C5FF; border-radius: 12px; padding: 20px; }
                .alert { background: #FFFBEB; border: 1px solid #FBBF24; border-radius: 10px; padding: 12px; color: #92400E; }
                button { background: #0F62FE; color: #fff; border: none; border-radius: 8px; padding: 10px 14px; font-weight: 600; }
                input { width: 100%; box-sizing: border-box; padding: 10px; border-radius: 8px; border: 1px solid #C3C6D8; margin-top: 6px; }
                pre { background: #191B24; color: #E1E1EE; padding: 10px; border-radius: 8px; overflow-x: auto; font-size: 12px; }
              </style>
            </head>
            <body>
              <div class="wrap">
                $blocksHtml
              </div>
              <script>
                function callMockApi(method, url, outId) {
                  var out = document.getElementById(outId);
                  if (out) out.textContent = 'Requesting ' + method + ' ' + url + '...';
                  fetch(url, { method: method })
                    .then(function(r) { return r.text().then(function(t) { return r.status + ' ' + t; }); })
                    .then(function(txt) { if (out) out.textContent = txt; console.log('MockAPI', txt); })
                    .catch(function(err) { if (out) out.textContent = 'Error: ' + err; console.error('MockAPI', err); });
                }
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    private fun renderComponentHtml(comp: MockSiteComponent): String {
        val t = escapeHtml(comp.title)
        val b = escapeHtml(comp.body)
        val a = escapeHtml(comp.actionLabel.ifBlank { "Action" })
        return when (comp.type) {
            MockSiteComponentType.HEADER -> "<header><h2 style='margin:0'>$t</h2><small>$b</small></header>"
            MockSiteComponentType.HERO_SECTION -> "<section class='hero'><h1 style='margin:0 0 6px'>$t</h1><p style='margin:0 0 12px'>$b</p><button>$a</button></section>"
            MockSiteComponentType.TEXT -> "<div class='card'><strong>$t</strong><p style='margin:6px 0 0'>$b</p></div>"
            MockSiteComponentType.BUTTON -> "<button onclick=\"console.log('Button clicked: $t')\">$a</button>"
            MockSiteComponentType.IMAGE -> "<div class='card' style='text-align:center;color:#424656'>[$t — $b]</div>"
            MockSiteComponentType.INPUT -> "<div class='card'><label>$t</label><input placeholder='$b' /></div>"
            MockSiteComponentType.FORM -> "<form class='card' onsubmit=\"event.preventDefault();console.log('Form submitted: $t');\"><strong>$t</strong><input placeholder='Field value' /><div style='margin-top:8px'><button type='submit'>$a</button></div></form>"
            MockSiteComponentType.CARD -> "<div class='card'><h3 style='margin:0 0 6px'>$t</h3><p style='margin:0'>$b</p></div>"
            MockSiteComponentType.LIST -> "<div class='card'><strong>$t</strong><ul>${comp.body.lines().filter { it.isNotBlank() }.joinToString("") { "<li>${escapeHtml(it)}</li>" }}</ul></div>"
            MockSiteComponentType.NAVIGATION_BAR -> "<nav class='nav'>$t</nav>"
            MockSiteComponentType.MODAL -> "<div class='card' style='border-color:#0F62FE'><strong>Modal: $t</strong><p>$b</p><button onclick=\"console.log('Modal confirmed')\">$a</button></div>"
            MockSiteComponentType.ALERT -> "<div class='alert'><strong>$t:</strong> $b</div>"
            MockSiteComponentType.API_BLOCK -> {
                val outId = "api_out_${comp.id.take(8)}"
                val ep = escapeHtml(comp.apiEndpoint.ifBlank { "/api/v1/profile" })
                val method = escapeHtml(comp.apiMethod.ifBlank { "GET" })
                "<div class='card'><strong>$t ($method $ep)</strong><div style='margin:8px 0'><button onclick=\"callMockApi('$method','$ep','$outId')\">$a</button></div><pre id='$outId'>Idle</pre></div>"
            }
        }
    }

    fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private fun newId(): String = UUID.randomUUID().toString().take(8)
}

/** Simple immutable undo/redo history stack for the visual builder. */
class BuilderUndoRedoStack<T>(initial: T, private val maxDepth: Int = 30) {
    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()
    var current: T = initial
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun push(next: T) {
        if (next == current) return
        undoStack.addLast(current)
        if (undoStack.size > maxDepth) undoStack.removeFirst()
        redoStack.clear()
        current = next
    }

    fun undo(): T {
        if (undoStack.isEmpty()) return current
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): T {
        if (redoStack.isEmpty()) return current
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }
}
