package com.example.zhihureader

object ZhihuOptimizer {

    // 标准桌面端 Chrome User-Agent
    const val PC_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    const val ZHIHU_HOME_URL = "https://www.zhihu.com/"

    /**
     * 注入移动端自适应 Viewport 与 CSS 排版优化脚本。
     *
     * 知乎是单页应用（SPA）：从首页点进问题详情、打开评论区都是前端路由
     * 跳转，不会触发整页加载，WebView 的 onPageFinished 也不会再回调。
     * 因此脚本内部要自保：
     * 1. hook history.pushState/replaceState + popstate，路由变化后重新
     *    确保 viewport 与样式都在；
     * 2. MutationObserver 发现样式节点被 React 重渲染清掉时立即补回；
     * 3. CSS 除已知类名外大量使用 [class*="..."] 子串选择器，
     *    知乎改类名后缀时仍能匹配详情页与评论区。
     */
    fun getInjectionScript(enableOptimization: Boolean): String {
        if (!enableOptimization) {
            return """
                (function() {
                    window.__zhihuOptEnabled = false;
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
            img, video, iframe {
                max-width: 100% !important;
                height: auto !important;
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
            .Topstory-ads,
            [class*="sideColumn"],
            [class*="SideBar"] {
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
            .Post-content,
            [class*="Question-main"],
            [class*="Topstory-container"] {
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
            .Post-RichTextContainer,
            [class*="mainColumn"],
            [class*="QuestionHeader-content"],
            [class*="QuestionHeader-main"] {
                width: 100% !important;
                max-width: 100% !important;
                min-width: 0 !important;
                padding-left: 12px !important;
                padding-right: 12px !important;
                box-sizing: border-box !important;
                margin-right: 0 !important;
            }
            .QuestionHeader-side,
            [class*="QuestionHeader-side"] {
                display: none !important;
            }
            .QuestionHeader-title,
            .Post-Title,
            [class*="QuestionHeader-title"] {
                font-size: 20px !important;
                line-height: 1.4 !important;
                word-break: break-word !important;
            }
            .QuestionAnswers-answers,
            .List,
            .List-item,
            .AnswerItem,
            .ContentItem,
            .Card,
            [class*="AnswerItem"],
            [class*="List-item"],
            [class*="ContentItem"] {
                width: 100% !important;
                max-width: 100% !important;
                min-width: 0 !important;
                box-sizing: border-box !important;
                margin-left: 0 !important;
                margin-right: 0 !important;
            }
            .Card {
                border-radius: 0 !important;
                margin-bottom: 8px !important;
            }
            .RichText,
            .RichContent-inner,
            .AnswerItem .RichText,
            [class*="RichContent-inner"] {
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
            .AuthorInfo {
                flex-wrap: wrap !important;
            }
            .ContentItem-actions {
                flex-wrap: wrap !important;
                gap: 6px !important;
                padding: 8px 0 !important;
            }
            .Comments-container,
            .Comments,
            .CommentListV2,
            [class*="Comments-container"],
            [class*="CommentList"] {
                width: 100% !important;
                max-width: 100vw !important;
                min-width: 0 !important;
                box-sizing: border-box !important;
                margin-left: 0 !important;
                margin-right: 0 !important;
                padding-left: 0 !important;
                padding-right: 0 !important;
            }
            .CommentItem,
            .CommentItemV2,
            [class*="CommentItem"] {
                width: 100% !important;
                max-width: 100% !important;
                min-width: 0 !important;
                box-sizing: border-box !important;
                padding-left: 12px !important;
                padding-right: 12px !important;
            }
            .CommentItem .RichText,
            [class*="CommentItem"] .RichText {
                font-size: 15px !important;
                line-height: 1.65 !important;
                word-break: break-word !important;
                overflow-wrap: break-word !important;
            }
            .Comments-footer,
            .CommentEditor,
            [class*="Comments-footer"],
            [class*="CommentEditor"] {
                width: 100% !important;
                max-width: 100% !important;
                box-sizing: border-box !important;
                left: 0 !important;
                right: 0 !important;
            }
            .Comments-footer textarea,
            .CommentEditor textarea,
            [class*="CommentEditor"] textarea {
                width: 100% !important;
                max-width: 100% !important;
                box-sizing: border-box !important;
                font-size: 16px !important;
            }
            .Modal-wrapper,
            .Modal {
                width: 100vw !important;
                max-width: 100vw !important;
                box-sizing: border-box !important;
            }
            .Modal-inner {
                width: 94vw !important;
                max-width: 94vw !important;
                max-height: 85vh !important;
                box-sizing: border-box !important;
            }
            /* ---- 详情页溢出修复（真机截图定位）----
               知乎桌面版大量容器写死 min-width / 固定宽度（如主栏 694px），
               只改已知类名压不住未命名的外层容器，正文被顶出屏幕右侧。
               通用规则：所有元素 min-width 清零、块级容器不许超过父宽。 */
            body * {
                min-width: 0 !important;
                box-sizing: border-box !important;
            }
            div, section, article, main, header, footer, nav, ul, ol, li, figure {
                max-width: 100% !important;
            }
            .QuestionHeader,
            [class*="QuestionHeader"] {
                width: 100% !important;
                max-width: 100vw !important;
                margin-left: 0 !important;
                margin-right: 0 !important;
            }
            .Question-mainColumn,
            .Topstory-mainColumn,
            [class*="mainColumn"] {
                flex: 1 1 auto !important;
                flex-basis: auto !important;
                margin-left: 0 !important;
            }
            .QuestionHeader-title,
            [class*="QuestionHeader-title"] {
                white-space: normal !important;
                overflow: visible !important;
                text-overflow: clip !important;
                font-size: 20px !important;
            }
            .QuestionHeader-detail,
            .QuestionRichText,
            [class*="QuestionRichText"],
            [class*="QuestionHeader-detail"] {
                width: 100% !important;
                max-width: 100% !important;
                word-break: break-word !important;
                overflow-wrap: break-word !important;
            }
            .QuestionHeader-detail figure,
            .QuestionRichText figure,
            [class*="VideoPlayer"],
            [class*="video"] {
                float: none !important;
                width: 100% !important;
                max-width: 100% !important;
                margin-left: 0 !important;
                margin-right: 0 !important;
            }
            .AppHeader-SearchBar,
            .SearchBar {
                display: none !important;
            }
            .AppHeader-Tabs,
            [class*="AppHeader-Tabs"] {
                flex: 1 1 auto !important;
                overflow-x: auto !important;
            }
            .ContentItem-actions,
            [class*="ContentItem-actions"] {
                display: flex !important;
                flex-wrap: wrap !important;
                justify-content: flex-start !important;
                align-items: center !important;
                width: 100% !important;
            }
            .ContentItem-actions > *,
            [class*="ContentItem-actions"] > * {
                margin-left: 0 !important;
                margin-right: 12px !important;
                flex: 0 0 auto !important;
            }
            .CommentEditor,
            [class*="CommentEditor"] {
                display: flex !important;
                flex-wrap: wrap !important;
                align-items: flex-start !important;
                gap: 8px !important;
            }
            .CommentEditor img,
            [class*="CommentEditor"] img,
            .Comments-footer img,
            [class*="Comments-footer"] img {
                width: 36px !important;
                height: 36px !important;
                max-width: 36px !important;
                max-height: 36px !important;
                object-fit: cover !important;
                flex: 0 0 auto !important;
            }
            .Avatar,
            img[class*="Avatar"] {
                object-fit: cover !important;
            }
            /* ---- v1.2：顶栏标签被压成竖排、操作栏仍竖排 ----
               通用 min-width 清零后，顶栏 flex 子项被挤压到逐字换行；
               操作栏的按钮不是容器的直接子元素，上一版的 > * 规则没命中，
               桌面版的 auto 外边距把每个按钮顶到单独一行。 */
            .AppHeader-inner {
                display: flex !important;
                flex-wrap: nowrap !important;
                overflow-x: auto !important;
                align-items: center !important;
            }
            .AppHeader-inner > * {
                flex: 0 0 auto !important;
            }
            .AppHeader-Tabs,
            [class*="AppHeader-Tabs"] {
                display: flex !important;
                flex-wrap: nowrap !important;
                overflow-x: visible !important;
            }
            .AppHeader-Tabs a,
            .AppHeader-Tabs li,
            [class*="Tabs-item"],
            [class*="AppHeader"] a {
                white-space: nowrap !important;
                flex: 0 0 auto !important;
                word-break: keep-all !important;
            }
            [class*="ContentItem-actions"],
            [class*="RichContent-actions"],
            [class*="AnswerItem-actions"] {
                display: flex !important;
                flex-wrap: wrap !important;
                justify-content: flex-start !important;
                align-items: center !important;
                width: 100% !important;
                max-width: 100vw !important;
                left: 0 !important;
                right: 0 !important;
            }
            [class*="ContentItem-actions"] *,
            [class*="RichContent-actions"] *,
            [class*="AnswerItem-actions"] * {
                margin-left: 0 !important;
                float: none !important;
            }
            [class*="ContentItem-action"],
            [class*="VoteButton"] {
                position: static !important;
                flex: 0 0 auto !important;
                margin-right: 10px !important;
                white-space: nowrap !important;
            }
            .Question-mainColumn,
            [class*="mainColumn"] {
                padding-left: 0 !important;
                padding-right: 0 !important;
            }
            .AnswerItem,
            [class*="AnswerItem"] {
                padding-left: 12px !important;
                padding-right: 12px !important;
            }
        """.trimIndent().replace("\n", " ").replace("'", "\\'")

        return """
            (function() {
                window.__zhihuOptEnabled = true;

                function ensureOptimization() {
                    if (!window.__zhihuOptEnabled) return;
                    if (!document.head) return;

                    var vp = document.getElementById('zhihu-mobile-opt-viewport');
                    if (!vp) {
                        var existingVp = document.querySelector('meta[name="viewport"]');
                        if (existingVp) {
                            existingVp.id = 'zhihu-mobile-opt-viewport';
                            vp = existingVp;
                        } else {
                            vp = document.createElement('meta');
                            vp.id = 'zhihu-mobile-opt-viewport';
                            vp.name = 'viewport';
                            document.head.appendChild(vp);
                        }
                    }
                    var want = 'width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes';
                    if (vp.getAttribute('content') !== want) {
                        vp.setAttribute('content', want);
                    }

                    var style = document.getElementById('zhihu-mobile-opt-style');
                    if (!style) {
                        style = document.createElement('style');
                        style.id = 'zhihu-mobile-opt-style';
                        document.head.appendChild(style);
                    }
                    if (style.textContent !== '$css') {
                        style.textContent = '$css';
                    }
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

                ensureOptimization();
                dismissAutoLoginModal();

                if (!window.__zhihuObserverInstalled) {
                    window.__zhihuObserverInstalled = true;

                    var scheduled = false;
                    function scheduleEnsure() {
                        if (scheduled) return;
                        scheduled = true;
                        setTimeout(function() {
                            scheduled = false;
                            ensureOptimization();
                            dismissAutoLoginModal();
                        }, 200);
                    }

                    var observer = new MutationObserver(function() {
                        if (!window.__zhihuOptEnabled) return;
                        if (!document.getElementById('zhihu-mobile-opt-style') ||
                            !document.getElementById('zhihu-mobile-opt-viewport')) {
                            scheduleEnsure();
                        } else {
                            dismissAutoLoginModal();
                        }
                    });
                    observer.observe(document.documentElement, { childList: true, subtree: true });

                    ['pushState', 'replaceState'].forEach(function(name) {
                        var original = history[name];
                        history[name] = function() {
                            var result = original.apply(this, arguments);
                            scheduleEnsure();
                            setTimeout(scheduleEnsure, 600);
                            return result;
                        };
                    });
                    window.addEventListener('popstate', scheduleEnsure);
                    window.addEventListener('hashchange', scheduleEnsure);
                }
            })();
        """.trimIndent()
    }
}
