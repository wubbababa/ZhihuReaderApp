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
            /* ---- v1.3：真机截图定位（首页）----
               正文整体右移约 1/4 屏、右边缘溢出，顶栏标签与消息/私信/
               创作中心重叠，操作栏仍逐个竖排。上一版只改了已知类名：
               1) 主栏的外层容器（新版三栏 grid / 左导航占位）没被压平，
                  左栏隐藏了但占位还在，主栏被顶到右边；
               2) 操作栏只设了 display:flex，没设 flex-direction，
                  知乎的 column 方向仍生效；
               3) 顶栏右侧入口区与标签区同宽叠放。
               CSS 先兜底，JS fixLayout 再按 DOM 结构逐层压平祖先容器。 */
            div:has(> [class*="mainColumn"]),
            div:has(> .Topstory-container),
            div:has(> .Question-main),
            main:has([class*="mainColumn"]) {
                display: block !important;
                width: 100% !important;
                max-width: 100vw !important;
                margin-left: 0 !important;
                margin-right: 0 !important;
                padding-left: 0 !important;
                padding-right: 0 !important;
                transform: none !important;
            }
            [class*="LeftNav"],
            [class*="leftNav"],
            [class*="AppHeader-notifications"],
            [class*="AppHeader-messages"],
            [class*="AppHeader-creatorEntry"] {
                display: none !important;
            }
            .AppHeader-inner,
            .AppHeader-Tabs,
            [class*="AppHeader-Tabs"],
            [class*="AppHeader-userInfo"] {
                flex-direction: row !important;
            }
            [class*="AppHeader-userInfo"] {
                display: flex !important;
                align-items: center !important;
                margin-left: auto !important;
                flex: 0 0 auto !important;
            }
            [class*="ContentItem-actions"],
            [class*="RichContent-actions"],
            [class*="AnswerItem-actions"] {
                flex-direction: row !important;
            }
            .Card,
            .ContentItem,
            [class*="ContentItem"] {
                padding-left: 12px !important;
                padding-right: 12px !important;
                margin-left: 0 !important;
                margin-right: 0 !important;
                transform: none !important;
                left: auto !important;
            }
            .RichContent,
            .RichText,
            [class*="RichContent"] {
                margin-left: 0 !important;
                max-width: 100% !important;
            }
            /* ---- v1.5：真机截图定位 ----
               1) 操作栏仍逐个竖排居中：类名选择器没命中新版结构，
                  JS 改按「赞同」按钮文本通用识别操作栏并强制单行横排；
                  CSS 这里先把已知类名也改成单行横滑，不再换行竖排。
               2) 封面图左浮动把正文挤成窄列：封面改整行在上、正文在下。
               3) 卡片标题/正文字号过大：补 ContentItem-title 等选择器。 */
            [class*="ContentItem-actions"],
            [class*="RichContent-actions"],
            [class*="AnswerItem-actions"] {
                flex-wrap: nowrap !important;
                overflow-x: auto !important;
                scrollbar-width: none !important;
            }
            [class*="RichContent-cover"],
            .RichContent-cover {
                float: none !important;
                width: 100% !important;
                max-width: 100% !important;
                height: auto !important;
                margin-left: 0 !important;
                margin-right: 0 !important;
                margin-bottom: 8px !important;
            }
            [class*="RichContent-cover"] img,
            .RichContent-cover img {
                width: 100% !important;
                height: auto !important;
                max-height: 240px !important;
                object-fit: cover !important;
            }
            [class*="RichContent-inner"] {
                display: block !important;
            }
            .ContentItem-title,
            [class*="ContentItem-title"],
            .TopstoryItem h2,
            .Card h2 {
                font-size: 19px !important;
                line-height: 1.45 !important;
            }
            [class*="RichContent"] {
                font-size: 16px !important;
                line-height: 1.65 !important;
            }
            /* v1.6：左侧图标栏隐藏；底部工具栏改悬浮后，
               页面底部留出工具栏高度避免末尾内容被挡 */
            [class*="SideNav"],
            [class*="sideNav"],
            [class*="LeftSide"],
            [class*="leftSide"] {
                display: none !important;
            }
            body {
                padding-bottom: 56px !important;
            }
        """.trimIndent().replace("\n", " ").replace("'", "\\'")

        return """
            (function() {
                window.__zhihuOptEnabled = true;

                function setImp(el, prop, value) {
                    if (el && el.style && el.style.getPropertyValue(prop) !== value) {
                        el.style.setProperty(prop, value, 'important');
                    }
                }

                // 按 DOM 结构压平主栏的全部祖先容器：新版首页是三栏布局，
                // 左导航隐藏后占位仍在，只改已知类名压不住未命名的外层
                // grid/flex 容器，正文会被整体顶到屏幕右侧并溢出。
                function flattenAncestors(el) {
                    var node = el;
                    while (node && node !== document.body && node.nodeType === 1) {
                        setImp(node, 'display', 'block');
                        setImp(node, 'width', '100%');
                        setImp(node, 'max-width', '100vw');
                        setImp(node, 'min-width', '0');
                        setImp(node, 'margin-left', '0');
                        setImp(node, 'margin-right', '0');
                        setImp(node, 'padding-left', '0');
                        setImp(node, 'padding-right', '0');
                        setImp(node, 'float', 'none');
                        setImp(node, 'transform', 'none');
                        setImp(node, 'left', 'auto');
                        setImp(node, 'right', 'auto');
                        node = node.parentElement;
                    }
                }

                // 全屏时隐藏知乎顶栏（知乎 logo + 关注/推荐/热榜），
                // 退出恢复。原生侧进出全屏时调用 __zhihuSetFullscreen，
                // SPA 重渲染后 fixLayout 按状态补隐藏。
                function applyHeaderVisibility() {
                    var header = document.querySelector(
                        'header, .AppHeader, [class*="AppHeader"]');
                    if (!header) return;
                    if (window.__zhihuFullscreen) {
                        header.__zhihuHiddenByFs = true;
                        setImp(header, 'display', 'none');
                    } else if (header.__zhihuHiddenByFs) {
                        header.__zhihuHiddenByFs = false;
                        header.style.removeProperty('display');
                    }
                }
                window.__zhihuSetFullscreen = function(fs) {
                    window.__zhihuFullscreen = !!fs;
                    applyHeaderVisibility();
                };

                // 左侧图标栏（真机截图）：类名未知，按形态识别——
                // 贴左边缘、窄而高的固定/绝对定位容器
                function hideLeftRail() {
                    var candidates = document.querySelectorAll('div, aside, nav');
                    for (var i = 0; i < candidates.length; i++) {
                        var el = candidates[i];
                        if (el.__zhihuRailChecked) continue;
                        var rect = el.getBoundingClientRect();
                        if (rect.width === 0) continue;
                        el.__zhihuRailChecked = true;
                        if (rect.width < 40 || rect.width > 100 ||
                            rect.height < 250 || rect.left > 2 || rect.top < 40) {
                            continue;
                        }
                        var pos = window.getComputedStyle(el).position;
                        if (pos !== 'fixed' && pos !== 'absolute' &&
                            pos !== 'sticky') {
                            continue;
                        }
                        setImp(el, 'display', 'none');
                    }
                }

                function fixLayout() {
                    if (!document.body) return;
                    setImp(document.documentElement, 'overflow-x', 'hidden');
                    setImp(document.body, 'overflow-x', 'hidden');
                    setImp(document.body, 'width', '100%');
                    setImp(document.body, 'margin-left', '0');
                    setImp(document.body, 'margin-right', '0');

                    var sidebars = document.querySelectorAll(
                        '[class*="SideBar"], [class*="sideColumn"], ' +
                        '[class*="LeftNav"], [class*="leftNav"], ' +
                        '.QuestionHeader-side, [class*="QuestionHeader-side"]');
                    for (var i = 0; i < sidebars.length; i++) {
                        setImp(sidebars[i], 'display', 'none');
                    }
                    hideLeftRail();
                    applyHeaderVisibility();

                    var mains = document.querySelectorAll(
                        '.Topstory-mainColumn, .Question-mainColumn, ' +
                        '[class*="mainColumn"], .Post-Main, .SearchMain, ' +
                        '.Profile-mainColumn, .Collections-main');
                    for (var j = 0; j < mains.length; j++) {
                        flattenAncestors(mains[j]);
                    }
                    var qHeader = document.querySelector(
                        '.QuestionHeader, [class*="QuestionHeader-content"]');
                    if (qHeader) flattenAncestors(qHeader);

                    // 操作栏：强制横排换行，清掉把按钮顶到右侧的 auto 边距
                    var actionBars = document.querySelectorAll(
                        '[class*="ContentItem-actions"], ' +
                        '[class*="RichContent-actions"], ' +
                        '[class*="AnswerItem-actions"]');
                    for (var k = 0; k < actionBars.length; k++) {
                        var bar = actionBars[k];
                        setImp(bar, 'display', 'flex');
                        setImp(bar, 'flex-direction', 'row');
                        setImp(bar, 'flex-wrap', 'nowrap');
                        setImp(bar, 'overflow-x', 'auto');
                        setImp(bar, 'justify-content', 'flex-start');
                        setImp(bar, 'align-items', 'center');
                        setImp(bar, 'width', '100%');
                        setImp(bar, 'max-width', '100%');
                        setImp(bar, 'margin-left', '0');
                        setImp(bar, 'padding-left', '0');
                        setImp(bar, 'padding-right', '0');
                        for (var m = 0; m < bar.children.length; m++) {
                            setImp(bar.children[m], 'margin-left', '0');
                            setImp(bar.children[m], 'margin-right', '12px');
                            setImp(bar.children[m], 'flex', '0 0 auto');
                            setImp(bar.children[m], 'float', 'none');
                        }
                    }

                    // 操作栏通用识别：新版知乎类名可能已变，类名选择器
                    // 命不中时操作栏会逐个竖排居中（真机截图）。
                    // 按「赞同」按钮文本找它所在的最小操作栏容器，
                    // 强制单行横排、横向可滑。
                    var allButtons = document.querySelectorAll('button');
                    for (var b = 0; b < allButtons.length; b++) {
                        var btnText = (allButtons[b].textContent || '').trim();
                        if (btnText.indexOf('赞同') !== 0) continue;
                        var node = allButtons[b].parentElement;
                        var bar2 = null;
                        for (var depth = 0; depth < 6 && node; depth++) {
                            var nodeText = node.textContent || '';
                            if (node.children.length >= 3 &&
                                nodeText.indexOf('评论') >= 0 &&
                                (nodeText.indexOf('收藏') >= 0 ||
                                 nodeText.indexOf('分享') >= 0) &&
                                node.getBoundingClientRect().height < 300) {
                                bar2 = node;
                                break;
                            }
                            node = node.parentElement;
                        }
                        if (!bar2) continue;
                        if (bar2.__zhihuBarFixed &&
                            bar2.style.getPropertyValue('flex-direction') === 'row') {
                            continue;
                        }
                        bar2.__zhihuBarFixed = true;
                        setImp(bar2, 'display', 'flex');
                        setImp(bar2, 'flex-direction', 'row');
                        setImp(bar2, 'flex-wrap', 'nowrap');
                        setImp(bar2, 'overflow-x', 'auto');
                        setImp(bar2, 'justify-content', 'flex-start');
                        setImp(bar2, 'align-items', 'center');
                        setImp(bar2, 'width', '100%');
                        setImp(bar2, 'max-width', '100%');
                        for (var c = 0; c < bar2.children.length; c++) {
                            setImp(bar2.children[c], 'flex', '0 0 auto');
                            setImp(bar2.children[c], 'margin-left', '0');
                            setImp(bar2.children[c], 'margin-right', '6px');
                            setImp(bar2.children[c], 'float', 'none');
                            setImp(bar2.children[c], 'width', 'auto');
                        }
                        var innerBtns = bar2.querySelectorAll('button');
                        for (var d = 0; d < innerBtns.length; d++) {
                            setImp(innerBtns[d], 'white-space', 'nowrap');
                            setImp(innerBtns[d], 'flex', '0 0 auto');
                        }
                    }

                    // 顶栏：只留头像，消息/私信/创作中心与标签重叠，隐藏
                    var userInfo = document.querySelector(
                        '[class*="AppHeader-userInfo"]');
                    if (userInfo && userInfo.children.length > 1) {
                        for (var n = 0; n < userInfo.children.length - 1; n++) {
                            setImp(userInfo.children[n], 'display', 'none');
                        }
                        setImp(userInfo, 'display', 'flex');
                        setImp(userInfo, 'flex-direction', 'row');
                        setImp(userInfo, 'margin-left', 'auto');
                        setImp(userInfo, 'flex', '0 0 auto');
                    }
                }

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
                    fixLayout();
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
                        // SPA 路由跳转与 React 重渲染都会换掉 DOM 节点，
                        // 内联的压平样式随之丢失，必须每次 DOM 变化后补。
                        // scheduleEnsure 有 200ms 节流，fixLayout 只改
                        // 不一致的属性，不会自激循环。
                        scheduleEnsure();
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
