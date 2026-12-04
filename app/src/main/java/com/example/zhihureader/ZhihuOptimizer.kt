package com.example.zhihureader

object ZhihuOptimizer {

    // 标准桌面端 Chrome User-Agent
    const val PC_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    const val ZHIHU_HOME_URL = "https://www.zhihu.com/"

    /**
     * 注入移动端自适应 Viewport 与 CSS 排版优化脚本，
     * 同时监听 DOM 变化以适配知乎单页应用（SPA）动态加载内容。
     */
    fun getInjectionScript(enableOptimization: Boolean): String {
        if (!enableOptimization) {
            return """
                (function() {
                    var style = document.getElementById('zhihu-mobile-opt-style');
                    if (style) style.remove();
                    var vp = document.getElementById('zhihu-mobile-opt-viewport');
                    if (vp) vp.remove();
                })();
            """.trimIndent()
        }

        val css = """
            html, body {
                max-width: 100vw !important;
                overflow-x: hidden !important;
                -webkit-text-size-adjust: 100% !important;
            }
            .GlobalSideBar,
            .Question-sideColumn,
            .SearchSideBar,
            .Pc-feedAd-container,
            .Pc-word-card,
            .Banner-link,
            .AdblockBanner,
            .CornerButtons,
            .AppHeader-profileEntry + div,
            .Footer,
            .Topstory-ads {
                display: none !important;
            }
            .AppHeader {
                min-width: 0 !important;
                width: 100% !important;
                overflow-x: auto !important;
            }
            .AppHeader-inner {
                width: 100% !important;
                min-width: 0 !important;
                padding: 0 10px !important;
                box-sizing: border-box !important;
            }
            .AppHeader-SearchBar,
            .SearchBar-input {
                max-width: 180px !important;
                min-width: 100px !important;
            }
            .Topstory-container,
            .Question-main,
            .Search-container,
            .Profile-main,
            .Collections-main,
            .Post-Main,
            .Post-content {
                width: 100% !important;
                max-width: 100vw !important;
                min-width: 0 !important;
                padding: 0 !important;
                margin: 0 auto !important;
                box-sizing: border-box !important;
                display: block !important;
            }
            .Topstory-mainColumn,
            .Question-mainColumn,
            .SearchMain,
            .Profile-mainColumn,
            .QuestionHeader-main,
            .QuestionHeader-content,
            .QuestionHeader-footer-inner,
            .Post-Header,
            .Post-RichTextContainer {
                width: 100% !important;
                max-width: 100% !important;
                min-width: 0 !important;
                padding-left: 12px !important;
                padding-right: 12px !important;
                box-sizing: border-box !important;
                margin-right: 0 !important;
            }
            .QuestionHeader-side {
                display: none !important;
            }
            .QuestionHeader-title,
            .Post-Title {
                font-size: 20px !important;
                line-height: 1.4 !important;
                word-break: break-word !important;
            }
            .RichText,
            .RichContent-inner {
                font-size: 16px !important;
                line-height: 1.7 !important;
                word-break: break-word !important;
                overflow-wrap: break-word !important;
            }
            .RichText img,
            .RichText figure,
            .RichText video,
            .RichContent img {
                max-width: 100% !important;
                height: auto !important;
            }
            .RichText pre,
            .RichText code,
            .highlight {
                max-width: 100% !important;
                overflow-x: auto !important;
                font-size: 13px !important;
            }
            .RichText table {
                display: block !important;
                max-width: 100% !important;
                overflow-x: auto !important;
            }
            .ContentItem-actions {
                flex-wrap: wrap !important;
                gap: 6px !important;
                padding: 8px 0 !important;
            }
            .Modal-inner {
                width: 94vw !important;
                max-width: 94vw !important;
                max-height: 85vh !important;
            }
        """.trimIndent().replace("\n", " ").replace("'", "\\'")

        return """
            (function() {
                var vp = document.getElementById('zhihu-mobile-opt-viewport');
                if (!vp) {
                    var existingVp = document.querySelector('meta[name="viewport"]');
                    if (existingVp) {
                        existingVp.setAttribute('content', 'width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes');
                    } else {
                        vp = document.createElement('meta');
                        vp.id = 'zhihu-mobile-opt-viewport';
                        vp.name = 'viewport';
                        vp.content = 'width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes';
                        document.head.appendChild(vp);
                    }
                }

                var style = document.getElementById('zhihu-mobile-opt-style');
                if (!style) {
                    style = document.createElement('style');
                    style.id = 'zhihu-mobile-opt-style';
                    style.textContent = '$css';
                    document.head.appendChild(style);
                }

                function dismissAutoLoginModal() {
                    if (window.__zhihuAutoLoginDismissed) return;
                    var closeBtn = document.querySelector('.Modal-wrapper .Modal-closeButton');
                    var signFlow = document.querySelector('.Modal-wrapper .SignFlow');
                    if (closeBtn && signFlow) {
                        closeBtn.click();
                        window.__zhihuAutoLoginDismissed = true;
                    }
                }
                dismissAutoLoginModal();

                if (!window.__zhihuObserverInstalled) {
                    window.__zhihuObserverInstalled = true;
                    var observer = new MutationObserver(function() {
                        dismissAutoLoginModal();
                    });
                    observer.observe(document.body, { childList: true, subtree: true });
                }
            })();
        """.trimIndent()
    }
}
