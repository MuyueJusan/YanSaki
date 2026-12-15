        // ---------- 接管 / 写回 ----------

        // state='mine' 是「卡里那条带着本编辑器的结构注释」，能读回来。
        // 读回来会覆盖画布，所以画布非空时先问一句；想反过来就走 stSbOverwrite
        function stSbTakeOver() {
            const d = stSbDetect();
            if (d.state === 'none') {
                stExportMsg('当前角色卡尚未包含「状态栏界面」正则——请先前往 MVU 页面添加 MVU 框架。', 'warn');
                return;
            }
            if (d.state === 'mine') {
                const n = stSbCount(stEditor.card.statusBar.blocks);
                if (n && !window.confirm('角色卡中的状态栏正则包含结构注释，可还原至画布。\n\n' +
                    '接管操作将覆盖当前画布中的 ' + n + ' 个块。\n\n' +
                    '若希望以画布内容覆盖角色卡，请点击“取消”后选择“用画布覆盖”。')) return;
                if (!stSbAdopt()) {
                    stExportMsg('⚠ 无法读取角色卡中状态栏正则的结构信息，接管失败。', 'warn');
                    return;
                }
                stEditor.sbOwn = true;
                stEditor.sbSel = '';
                stEditor.sbOpen = {};
                stSbSync();
                stSaveDraft();
                stRerender();
                stExportMsg('✅ 已接管状态栏，画布已切换为角色卡中的配置。', 'ok');
                return;
            }
            // foreign：卡里那条是别人手写的，结构读不回来。接管 = 用画布覆盖它
            const n = stSbCount(stEditor.card.statusBar.blocks);
            if (!window.confirm('当前角色卡已存在「状态栏界面」正则，但并非由本编辑器生成。\n\n' +
                '直接接管将以当前画布内容覆盖原有 HTML——若原稿包含手写宏或自定义布局，' +
                '相关内容将被清除。\n\n' +
                '如需保留原有元素，请点击“取消”后选择“🔍 解析现有状态栏”。\n\n确定覆盖吗？')) return;
            if (!n) stEditor.card.statusBar.blocks = stSbDefaultBlocks();
            stEditor.sbOwn = true;
            stEditor.sbParse = null;
            stSbSync(true);          // 明确覆盖：跳过「还认得出是本编辑器画的」这道闸
            stSaveDraft();
            stRerender();
            stExportMsg('✅ 已接管并覆盖角色卡中原有的状态栏。', 'ok');
        }

        function stSbOverwrite() {
            stEditor.sbOwn = true;
            const did = stSbSync(true);
            stSaveDraft();
            stRerender();
            stExportMsg(did ? '✅ 已使用画布内容覆盖角色卡中的状态栏正则。'
                : '画布与角色卡内容已一致，无需更新。', did ? 'ok' : 'warn');
        }

        // 卡里那条是手写的 → 试着拆成可编辑的块再接管。
        // 拆不动的原样留成「高级 HTML」块；一段都拆不出来就什么都不做
        function stSbParseFromCard() {
            const d = stSbDetect();
            if (d.state === 'none') {
                stExportMsg('当前角色卡尚未包含「状态栏界面」正则——请先前往 MVU 页面添加 MVU 框架。', 'warn');
                return;
            }
            // 自带结构注释的（本编辑器画的）不用解析，直接读回就行
            if (d.state === 'mine') { stSbTakeOver(); return; }

            const src = String(d.regex.replaceString || '');
            const r = stSbParseDoc(src);
            if (!r.ok) {
                stExportMsg('⚠ 解析失败：' + r.why + ' 如需替换，请使用“直接覆盖”。', 'warn');
                return;
            }
            if (!r.blocks.length) {
                stExportMsg('⚠ 未能从该段 HTML 中解析出可编辑的块。', 'warn');
                return;
            }

            const tmp = stStatusBarFromRaw({
                theme: r.theme, width: r.width, shellExtra: r.shellExtra,
                shellCls: r.shellCls,
                shellOff: r.shellOff, blocks: r.blocks,
                // 围栏代码块**外面**的原文（说明文字 / 别的代码块）。运行时只认围栏里
                // 那一段，外面这些跟界面无关 —— 但那是作者写的东西，一个字节都不能动
                pre: r.runtime.pre, post: r.runtime.post
            });
            const total = stSbCount(tmp.blocks);
            const n0 = stSbCount(stEditor.card.statusBar.blocks);
            const themeName = (ST_SB_THEMES[r.theme] || {}).name || r.theme;
            const textOk = r.textOk;

            const notes = ['· 已识别 ' + total + ' 个块（' + r.blocks.length + ' 个顶层块）'];
            notes.push(r.stats.raw
                ? '· 其中 ' + r.stats.raw + ' 个无法映射为标准块 → 原样保留为「高级 HTML」'
                : '· 全部块均已成功识别');
            notes.push('· 外壳匹配为「' + themeName + '」主题' +
                (r.themeExact ? '（背景色一致）' : '（背景色不同，按明暗度自动匹配）'));
            if (!r.shell) {
                notes.push('· 原稿未包含外框 → 已关闭主题外壳样式（边框 / 背景色 / 内边距），' +
                    '仅按原样排列内部块');
            }
            if (r.stats.keptDecls) {
                notes.push('· 原稿包含 ' + r.stats.keptDecls + ' 条编辑器暂不支持的自定义样式' +
                    '（涉及 ' + r.stats.kept + ' 个块，例如自定义轨道色 / 阴影 / 间距）' +
                    '→ 已原样保留，写回后保持不变');
            } else {
                notes.push('· 原稿样式均在编辑器支持范围内');
            }
            if (r.keepOk === false) {
                notes.push('⚠ 有 ' + r.keepMiss.length + ' 条保留样式未能写入产物：' +
                    r.keepMiss.join(' / '));
            }
            if (r.shellExtra) {
                notes.push('· 外壳包含主题之外的附加样式（阴影 / 渐变等）→ 已原样保留');
            }
            if (r.shellCls) {
                notes.push('· 外壳带有 class（' + r.shellCls + '）→ 已原样保留。' +
                    '运行时处于独立 iframe 环境，原稿 <style> 中对应规则将正常生效');
            }
            if (r.stats.styleTags) {
                notes.push('· 原稿包含 ' + r.stats.styleTags + ' 个 <style> 标签 → 原样保留为「高级 HTML」' +
                    (r.stats.head ? '（其中 ' + r.stats.head + ' 个位于 <head> 中）' : ''));
            }
            if (r.stats.cls) {
                notes.push('· 原稿包含 ' + r.stats.cls + ' 层 class 属性 → 已全部原样保留' +
                    (r.stats.clsBare
                        ? '。其中 ' + r.stats.clsBare + ' 层未设置内联样式，' +
                          '外观完全由外部 CSS 控制——编辑器将不对这些层级输出内联样式，' +
                          '以免覆盖原有规则'
                        : '') +
                    '。运行时处于独立 iframe 环境，对应 class 规则将正常生效');
            }
            notes.push(textOk ? '· 文本内容校验一致'
                : '⚠ 文本内容与原稿存在差异，接管后请对照原稿核验');
            // 运行时判定 —— 这条最要紧。不满足条件的话玩家那边**什么都没显示过**，
            // 作者八成一直在纳闷；写回时会被补成合格包装，等于顺手修好了
            if (r.runtime.ok) {
                if (r.runtime.live > 1) {
                    notes.push('· 当前内容包含 ' + r.runtime.live +
                        ' 个满足运行时渲染条件的代码块，前端可能会同时渲染');
                }
            } else {
                notes.push('🚫 当前内容**不满足运行时渲染条件**（' + r.runtime.why + '）——' +
                    '前端运行时无法将其渲染为界面，仅会显示源码。' +
                    '接管后将自动补充标准包装并修复此问题');
            }

            const head = '角色卡中的「状态栏界面」正则并非由本编辑器生成，解析报告如下：';
            const tail = (n0 ? '当前画布中的 ' + n0 + ' 个块将被替换。\n\n' : '') +
                '接管后将立即以解析结果覆写角色卡中的正则——\n' +
                '原始 HTML 仅在**本次会话**内支持还原。\n\n确定继续吗？';
            if (!window.confirm(head + '\n\n' + notes.join('\n') + '\n\n' + tail)) return;

            stSbParseBackup = { html: src };
            stEditor.card.statusBar = tmp;
            stEditor.sbOwn = true;
            stEditor.sbSel = '';
            stEditor.sbOpen = {};
            stEditor.sbParse = {
                total: total, raw: r.stats.raw, theme: r.theme, themeExact: r.themeExact,
                extra: !!r.shellExtra, styleTags: r.stats.styleTags, textOk: textOk,
                kept: r.stats.kept, keptDecls: r.stats.keptDecls, keepOk: r.keepOk,
                noShell: !r.shell, shellCls: r.shellCls,
                // 运行时判定 + 围栏外原文的规模（原文已经进了 statusBar.pre/post）
                runtimeOk: r.runtime.ok, runtimeWhy: r.runtime.why,
                runtimeLive: r.runtime.live, head: r.stats.head,
                cls: r.stats.cls, clsBare: r.stats.clsBare,
                pre: r.runtime.pre, post: r.runtime.post
            };
            stSbSync(true);            // 明确覆盖：跳过「还认得出是本编辑器画的」那道闸
            stSaveDraft();
            stRerender();
            stExportMsg('✅ 已解析出 ' + total + ' 个块' +
                (r.stats.raw ? '（其中 ' + r.stats.raw + ' 个原样保留）' : '') +
                '，角色卡中的状态栏已更新为可编辑版本。', 'ok');
        }

        // 把卡里那条换回解析**之前**的 HTML。本次会话内有效
        function stSbRestoreParsed() {
            if (!stSbParseBackup) return;
            const d = stSbDetect();
            if (!d.regex) {
                stExportMsg('角色卡中不存在「状态栏界面」正则，无法还原。', 'warn');
                return;
            }
            if (!window.confirm('确定将角色卡中的状态栏正则还原为解析前的 HTML 吗？\n\n' +
                '画布上已解析的块将被清空，如需编辑需重新解析。')) return;
            d.regex.replaceString = stSbParseBackup.html;
            stSbParseBackup = null;
            stEditor.sbOwn = false;
            stEditor.sbParse = null;
            stEditor.sbSel = '';
            stEditor.card.statusBar = stBlankStatusBar();
            stSaveDraft();
            stRerender();
            stExportMsg('↩ 已还原角色卡原始 HTML，画布已清空。', 'ok');
        }

        function stSbWriteBack() {
            if (!stEditor.sbOwn) {
                stExportMsg('尚未接管当前角色卡的状态栏，无法写回。', 'warn');
                return;
            }
            const d = stSbDetect();
            if (!d.regex) {
                stExportMsg('角色卡中不存在「状态栏界面」正则，无法写回。', 'warn');
                return;
            }
            if (d.state !== 'mine') {
                stExportMsg('角色卡中的状态栏正则已非本编辑器生成——直接写回可能覆盖外部修改，' +
                    '请先点击「接管并覆盖」。', 'warn');
                stRerender();
                return;
            }
            const html = stSbDocHtml();
            if (d.regex.replaceString === html) {
                stExportMsg('画布与角色卡内容已一致，无需写回。', 'warn');
                return;
            }
            d.regex.replaceString = html;
            stSaveDraft();
            stRerender();
            stExportMsg('✅ 已写回角色卡中的状态栏正则。', 'ok');
        }

