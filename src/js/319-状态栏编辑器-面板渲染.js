        // ---------- 界面 ----------

        function stPaneSb() {
            const c = stEditor.card;
            const sb = c.statusBar;
            const d = stSbDetect();
            const n = stSbCount(sb.blocks);

            return stPaneHead('🎨 MVU 状态栏外观',
                '用于可视化编辑聊天界面中展示的状态栏。其在角色卡中对应<b>一条正则</b>（' +
                '「状态栏界面」的替换内容），此处的修改会自动同步重写该正则的 HTML。' +
                '左侧为图层树，中间为画布（<b>单击选中、双击编辑文本、拖拽调整位置</b>，' +
                '拖入「一行多列」容器即可编入该分组），右侧为属性面板。') +
                '<div class="st-note">生成的替换产物<b>默认采用内联 style</b>，以保证样式优先级明确、' +
                '与主题样式共存时易于排查覆盖关系。合格产物在酒馆中会作为独立网页加载于 iframe 内，' +
                '<code>&lt;style&gt;</code> 与 <code>&lt;script&gt;</code> 均可正常生效' +
                '（因此原稿中的 class 与 &lt;style&gt; 均会原样保留）。' +
                '进度条与圆点使用 <code>{{get_message_variable::…}}</code>（输出原始数值以便参与 CSS ' +
                '<code>calc()</code> 运算），其余显示项使用 ' +
                '<code>{{format_message_variable::…}}</code>。</div>' +
                stSbStatusHtml(d, n) +
                '<div class="st-sb-top">' +
                    '<div class="st-sb-panel">' +
                        '<div class="st-mvu-col-head">版式模板（点击应用整套布局）</div>' +
                        '<div class="st-sb-tpls">' +
                            ST_SB_TEMPLATES.map((t, i) =>
                                '<button class="st-mini" type="button" onclick="stSbApplyTemplate(' +
                                i + ')">' + escapeHtml(t.name) + '</button>').join('') +
                        '</div>' +
                    '</div>' +
                    '<div class="st-sb-panel">' +
                        '<div class="st-mvu-col-head">主题（外壳的颜色 / 圆角 / 字体）</div>' +
                        '<div class="st-sb-themes">' +
                            ST_SB_THEME_IDS.map(id => {
                                const t = ST_SB_THEMES[id];
                                return '<button class="st-sb-theme' +
                                    (sb.theme === id ? ' st-on' : '') + '" type="button"' +
                                    ' onclick="stSbSetTheme(\'' + id + '\')">' +
                                    '<span class="st-sb-sw" style="background:' + t.bg +
                                    ';border-color:' + t.border + '"></span>' +
                                    escapeHtml(t.name) + '</button>';
                            }).join('') +
                        '</div>' +
                        '<div class="st-grid" style="margin-top:8px">' +
                            stInput('宽度 px', 'card.statusBar.width', {
                                id: 'sb-width', type: 'number',
                                hint: '0 / 留空 = 自适应', ph: '0'
                            }) +
                        '</div>' +
                        stSbShellField(sb) +
                        stSbShellExtraField(sb) +
                    '</div>' +
                '</div>' +
                '<div class="st-sb-split">' +
                    '<div class="st-sb-layers">' +
                        '<div class="st-mvu-col-head">图层</div>' +
                        (sb.blocks.length
                            ? stSbLayerRows(sb.blocks, 0)
                            : '<div class="st-empty">画布当前为空。<br>请从下方的预制块或块库中点击添加。</div>') +
                        stSbPrefabHtml() +
                        '<div class="st-mvu-col-head" style="margin-top:10px">' +
                            '块库（点击添加至画布；选中分组时添加至该分组内）</div>' +
                        '<div class="st-sb-palette">' +
                            ST_SB_BLOCKS.map(t =>
                                '<button class="st-mini" type="button" title="' +
                                    escapeHtml(ST_SB_BLOCK_HINT[t] || '') + '"' +
                                    ' onclick="stSbAddBlock(\'' + t + '\')">' +
                                    escapeHtml((ST_SB_BLOCK_ICON[t] || '•') + ' ' +
                                        ST_SB_BLOCK_LABEL[t]) + '</button>').join('') +
                        '</div>' +
                    '</div>' +
                    '<div class="st-sb-canvas-wrap">' +
                        '<div class="st-mvu-col-head">画布' +
                            ' <span class="st-hint-inline">' + (stSbFreeOn()
                                ? '自由摆放 · 可拖拽移动块并拖动四角调整尺寸（按住 Shift 吸附 8px 网格）'
                                : '结构排序 · 拖拽块调整顺序（落点将显示插入引导线）') + '</span>' +
                        '</div>' +
                        '<div class="st-actions st-sb-cvbar">' +
                            '<button class="st-mini' + (stSbFreeOn() ? ' st-on' : '') + '"' +
                                ' type="button" onclick="stSbFreeSet(' + (stSbFreeOn() ? 'false' : 'true') + ')">' +
                                (stSbFreeOn() ? '⇱ 自由摆放：开' : '⇱ 自由摆放：关') + '</button>' +
                            '<button class="st-mini" type="button" onclick="stSbOffResetAll()">' +
                                '⌗ 全部归位</button>' +
                            '<button class="st-mini" type="button" onclick="stSbSizeResetAll()">' +
                                '⤡ 尺寸复原</button>' +
                            '<span class="st-hint-inline">' + (stSbFreeOn()
                                ? '关闭后可恢复为“拖拽调整顺序”模式'
                                : '开启后支持像素级定位与拖拽调整尺寸') + '</span>' +
                        '</div>' +
                        '<div class="st-sb-canvas" id="st-sb-canvas">' + stSbCanvasHtml() + '</div>' +
                        stSbFrameHtml() +
                    '</div>' +
                    '<div class="st-sb-insp">' +
                        '<div class="st-mvu-col-head">属性</div>' +
                        stSbInspectorHtml() +
                    '</div>' +
                '</div>' +
                stSbPreviewHtml();
        }

        // 外壳附加样式。解析别人的状态栏时，主题表达不了的声明（阴影 / 渐变 /
        // 毛玻璃…）会留在这里，追加在主题样式后面 —— 同属性后者胜，所以它盖住主题，
        // 而主题仍然管着块内部的默认色。没有就不显示这一格，免得平白多个空框
        function stSbShellExtraField(sb) {
            const v = String(sb.shellExtra || '').trim();
            const c = stSbSafeCls(sb.shellCls);
            if (!v && !c) return '';
            // 外壳的 class 单独一格 —— 它往往就是整张状态栏的主样式
            const clsField = c
                ? '<div class="st-field" style="margin-top:8px">' +
                    '<label for="st-sb-shell-cls">外壳 class' +
                        ' <span class="st-hint-inline">原稿最外层元素的 class，写回时原样保留</span>' +
                    '</label>' +
                    '<input id="st-sb-shell-cls" type="text" value="' + escapeHtml(c) + '"' +
                        ' oninput="stSet(\'card.statusBar.shellCls\',this.value)">' +
                  '</div>'
                : '';
            const extraField = v
                ? '<div class="st-field st-wide" style="margin-top:8px">' +
                    '<label for="st-sb-shell-extra">外壳附加样式' +
                        ' <span class="st-hint-inline">接管时自角色卡解析获得，追加于主题样式之后</span>' +
                    '</label>' +
                    '<textarea id="st-sb-shell-extra" rows="2"' +
                        ' oninput="stSet(\'card.statusBar.shellExtra\',this.value)">' +
                        escapeHtml(v) + '</textarea>' +
                  '</div>'
                : '';
            return clsField + extraField +
                '<div class="st-actions" style="margin-top:6px">' +
                    '<button class="st-mini" type="button" onclick="stSbClearShellExtra()">' +
                        '🧹 按主题重置外壳（清除附加样式）</button>' +
                '</div>';
        }

        // 外壳那个盒子的开关。解析一张**本来没有外框**的状态栏时，生成器不该
        // 自作主张给它套上主题的边框 / 底色 / 内边距 —— 那就不是「按原样」了。
        // 关掉之后外壳只剩一个裸 div，样子回到原稿
        function stSbShellOff(sb) {
            const off = Array.isArray(sb.shellOff) ? sb.shellOff : [];
            return off.length >= ST_SB_SHELL_PROPS.length;
        }

        function stSbShellField(sb) {
            const off = stSbShellOff(sb);
            return '<div class="st-actions" style="margin-top:8px">' +
                '<button class="st-mini" type="button" onclick="stSbShellToggle()">' +
                    (off ? '▣ 应用主题外框' : '▢ 移除主题外框（仅保留裸 div）') +
                '</button>' +
                '</div>' +
                '<div class="st-hint">' +
                (off ? '当前外壳不附带边框、背景色与内边距（解析无外框原稿时默认启用此状态）。' +
                    '如需恢复主题外框，请点击上方按钮。'
                    : '外壳将应用当前主题的边框、背景色、内边距与字体样式。' +
                      '若解析的原稿不含外框，系统将自动关闭此项。') +
                '</div>';
        }

        function stSbShellToggle() {
            const sb = stEditor.card.statusBar;
            sb.shellOff = stSbShellOff(sb) ? [] : ST_SB_SHELL_PROPS.slice();
            stAfterSet('card.statusBar.shellOff');
            stRerender();
        }

        // 丢掉外壳附加样式 / 外壳 class，外壳回到纯主题的样子
        function stSbClearShellExtra() {
            stSet('card.statusBar.shellExtra', '');
            stSet('card.statusBar.shellCls', '');
            stRerender();
            stExportMsg('已按当前主题重置外壳样式。', 'ok');
        }

        function stSbStatusHtml(d, n) {
            const theme = ST_SB_THEMES[stEditor.card.statusBar.theme] || ST_SB_THEMES.dark;
            const bits = [
                ['状态栏正则', d.state !== 'none'],
                ['已接管', !!stEditor.sbOwn],
                ['块 ' + n + ' 个', n > 0],
                ['主题 ' + theme.name, true]
            ];
            const chips = bits.map(b =>
                '<span class="st-mvu-chip' + (b[1] ? ' st-on' : '') + '">' +
                (b[1] ? '✓ ' : '✕ ') + escapeHtml(b[0]) + '</span>').join('');

            const takeBtn = '<button class="st-big st-mvu-install" type="button" id="st-sb-take" ' +
                'onclick="stSbTakeOver()">' +
                (d.state === 'foreign' ? '🔗 接管并覆盖现有状态栏' : '🔗 载入角色卡中的结构') + '</button>';

            let state, btns;
            if (d.state === 'none') {
                state = '当前角色卡尚未包含「状态栏界面」正则，说明尚未安装 MVU 框架。' +
                    '请前往 MVU 页面点击「一键添加 MVU」，系统将自动创建可编辑的初始状态栏正则。';
                btns = '<button class="st-big" type="button" onclick="stSwitchTab(\'mvu\')">' +
                    '🧮 前往 MVU 页面</button>';
            } else if (d.state === 'foreign') {
                state = '当前角色卡已存在「状态栏界面」正则，但<b>并非由本编辑器生成</b>——' +
                    '缺少结构注释，无法直接还原为块列表。可点击<b>「解析」</b>尝试拆分：' +
                    '支持识别标题、文本、变量、进度条、圆点、分割线与一行多列，' +
                    '无法识别的部分将<b>原样保留为「高级 HTML」块</b>，不丢失内容。' +
                    '若无需解析而直接替换，请点击「直接覆盖」。';
                btns = '<button class="st-big st-mvu-install" type="button" id="st-sb-parse" ' +
                        'onclick="stSbParseFromCard()">🔍 解析现有状态栏</button>' +
                    '<button class="st-big st-plain" type="button" ' +
                        'onclick="stSbTakeOver()">⇧ 直接覆盖（不解析）</button>';
            } else if (!stEditor.sbOwn) {
                state = '角色卡中的状态栏正则包含结构注释，可还原至画布，当前尚未接管。' +
                    '「载入角色卡中的结构」将以角色卡内容覆盖画布；「用画布覆盖角色卡」则相反。' +
                    '接管后，画布上的修改将自动写回角色卡。';
                btns = takeBtn +
                    '<button class="st-big st-plain" type="button" onclick="stSbOverwrite()">' +
                    '⇧ 用画布覆盖角色卡</button>';
            } else {
                state = '已接管。画布上的所有修改将自动同步至角色卡的状态栏正则。';
                btns = '<button class="st-big st-plain" type="button" id="st-sb-write" ' +
                    'onclick="stSbWriteBack()">↻ 立即写回</button>';
            }
            return '<div class="st-mvu-status' + (d.state !== 'none' ? ' st-on' : '') + '">' +
                '<div class="st-mvu-chips">' + chips + '</div>' +
                '<div class="st-mvu-state">' + state + '</div>' +
                '<div class="st-actions">' + btns + '</div>' +
                '</div>' +
                stSbParseReportHtml();
        }

        // 解析接管之后把「认出了什么、丢了什么」摆在明面上 ——
        // 这类自动解析最怕用户以为全认出来了，其实有一半是原样贴回去的
        function stSbParseReportHtml() {
            const r = stEditor.sbParse;
            if (!r) return '';
            const themeName = (ST_SB_THEMES[r.theme] || {}).name || r.theme;
            const bits = ['已识别 ' + r.total + ' 个块'];
            if (r.raw) bits.push(r.raw + ' 个原样保留为高级 HTML');
            if (r.keptDecls) bits.push('原样保留 ' + r.keptDecls + ' 条自定义样式');
            if (r.noShell) bits.push('原稿无外框，已关闭主题外壳');
            if (r.extra) bits.push('外壳含附加样式');
            if (r.styleTags) bits.push(r.styleTags + ' 个 <style> 原样保留');
            if (r.shellCls) bits.push('已保留外壳 class');
            if (r.cls) {
                bits.push('已保留 ' + r.cls + ' 层 class' +
                    (r.clsBare ? '（其中 ' + r.clsBare + ' 层完全由 CSS 控制）' : ''));
            }
            if (r.head) bits.push('其中 ' + r.head + ' 个位于 <head> 中，已一并提取');
            if (r.pre || r.post) {
                bits.push('围栏外原文已原样保留（前 ' + String(r.pre || '').length +
                    ' / 后 ' + String(r.post || '').length + ' 字）');
            }
            return '<div class="st-note st-sb-report">🔍 上次解析：' + escapeHtml(bits.join(' · ')) +
                '；外壳匹配为「' + escapeHtml(themeName) + '」主题' +
                (r.themeExact ? '（背景色一致）' : '（背景色不同，按明暗度匹配）') + '。' +
                (r.textOk ? '文本内容校验一致。'
                    : '<b>⚠ 文本内容与原稿存在差异</b>——请对照原稿核验。') +
                (r.keepOk === false ? '<b>⚠ 部分保留样式未能写入产物。</b>' : '') +
                (r.runtimeOk === false
                    ? '<br><b>🚫 原稿不满足运行时渲染条件（' + escapeHtml(r.runtimeWhy || '') +
                      '）——前端原本无法显示该界面。</b>写回时已自动补充标准包装并修复。'
                    : '') +
                (stSbParseBackup
                    ? ' <button class="st-mini" type="button" onclick="stSbRestoreParsed()">' +
                      '↩ 还原解析前的 HTML</button>'
                    : '') +
                '</div>';
        }

        // 图层树。样式复用 MVU 大纲那一套（.st-mvu-row 等），复古皮肤也跟着有了
        function stSbLayerRows(list, depth) {
            const out = [];
            (list || []).forEach(b => {
                const sel = stEditor.sbSel === b.id;
                const box = stSbIsBox(b);
                const kids = b.children || [];
                const open = stEditor.sbOpen[b.id] !== false;
                const lit = "'" + b.id + "'";
                out.push('<div class="st-mvu-row' + (sel ? ' st-mvu-sel' : '') + '"' +
                    ' id="' + stSbDomId(b.id) + '"' +
                    ' style="padding-left:' + (8 + depth * 14) + 'px"' +
                    ' onclick="stSbSelect(' + lit + ')">' +
                    (box && kids.length
                        ? '<span class="st-mvu-tw" onclick="event.stopPropagation();' +
                          'stSbToggleOpen(' + lit + ')">' + (open ? '▾' : '▸') + '</span>'
                        : '<span class="st-mvu-tw st-mvu-tw-x"></span>') +
                    '<span class="st-mvu-ico">' + (ST_SB_BLOCK_ICON[b.type] || '•') + '</span>' +
                    '<span class="st-mvu-name">' + escapeHtml(stSbBlockTitle(b)) + '</span>' +
                    '<span class="st-mvu-tag">' +
                        escapeHtml(ST_SB_BLOCK_LABEL[b.type] || b.type) + '</span>' +
                    '</div>');
                if (box && kids.length && open) out.push(stSbLayerRows(kids, depth + 1));
            });
            return out.join('');
        }

        // 变量路径：input + datalist。一个控件既能下拉选也能手填，
        // 也不会出现「下拉显示旧值、输入框显示新值」那种两处不同步
        function stSbPathField(label, path, opts) {
            const o = opts || {};
            const v = String(stGet(path) || '');
            const dl = o.id + '-dl';
            const items = stSbVarPaths().map(p => {
                const nm = String(p.name).split('.').pop();
                return '<option value="' + escapeHtml(p.path) + '">' +
                    escapeHtml(nm + '（' + (ST_MVU_TYPE_LABEL[p.type] || p.type) + '）') +
                    '</option>';
            }).join('');
            return '<div class="st-field st-wide">' +
                '<label for="st-' + o.id + '">' + escapeHtml(label) +
                    ' <span class="st-hint-inline">支持下拉选择或手动填写</span></label>' +
                '<input id="st-' + o.id + '" list="' + dl + '" placeholder="stat_data.好感度"' +
                    ' value="' + escapeHtml(v) + '"' +
                    ' oninput="stSet(\'' + path + '\',this.value)">' +
                '<datalist id="' + dl + '">' + items + '</datalist>' +
                (items ? '' : '<div class="st-hint">变量树中尚无变量，当前仅支持手动填写路径。' +
                    '在 MVU 页面配置变量结构后，此处即可下拉选择。</div>') +
                '</div>';
        }

        function stSbColorField(label, path, id, hint) {
            const v = String(stGet(path) || '').trim();
            return '<div class="st-field">' +
                '<label for="st-' + id + '">' + escapeHtml(label) +
                    (hint ? ' <span class="st-hint-inline">' + escapeHtml(hint) + '</span>' : '') +
                '</label>' +
                '<div class="st-sb-color">' +
                    '<input type="color" id="st-' + id + '" value="' +
                        escapeHtml(/^#[0-9a-fA-F]{6}$/.test(v) ? v : '#3b7dd8') + '"' +
                        ' oninput="stSet(\'' + path + '\',this.value)">' +
                    (v
                        ? '<button class="st-mini" type="button" onclick="stSbClearColor(\'' +
                          path + '\')">跟随主题</button>'
                        : '<span class="st-hint-inline">跟随主题</span>') +
                '</div></div>';
        }

        // 颜色字段的路径 → 输入框 id 后缀。三个颜色字段共用一套刷新逻辑
        const ST_SB_COLOR_SUFFIX = {
            color: 'color', labelColor: 'lcolor', emptyColor: 'ecolor', valueColor: 'vcolor'
        };

        function stSbColorKeyOf(path) {
            const m = /^card\.statusBar\.blocks\[\d+\](?:\.children\[\d+\])*\.(color|labelColor|emptyColor|valueColor)$/
                .exec(String(path));
            return m ? m[1] : '';
        }

        // 颜色改了要立刻把「跟随主题」按钮补上 / 撤掉。
        // 只动颜色输入框旁边那一小格 —— **不能**整块重画属性面板：
        // input[type=color] 在部分浏览器里是边拖边触发 input 的，
        // 把输入框元素换掉，取色器会当场断掉
        function stSbRefreshColorBtn(path) {
            const key = stSbColorKeyOf(path);
            if (!key) return;
            const hit = stSbSelected();
            if (!hit) return;
            const wid = stSbDomId(hit.block.id).replace(/^st-/, '');
            const input = document.getElementById('st-' + wid + '-' + ST_SB_COLOR_SUFFIX[key]);
            const box = input && input.parentNode;
            if (!box || !box.classList || !box.classList.contains('st-sb-color')) return;
            const v = String(stGet(path) || '').trim();
            // 输入框自己也要跟上（比如颜色是被程序改的、或者草稿重放）。
            // 但**正在被操作的那个**绝对不能碰 —— 用户还在取色器里拖着呢
            const want = /^#[0-9a-fA-F]{6}$/.test(v) ? v : '#3b7dd8';
            if (input && document.activeElement !== input && input.value !== want) {
                input.value = want;
            }
            const old = box.querySelector('button, .st-hint-inline');
            if (old && old.parentNode) old.parentNode.removeChild(old);
            const fresh = document.createElement(v ? 'button' : 'span');
            if (v) {
                fresh.className = 'st-mini';
                fresh.type = 'button';
                fresh.setAttribute('onclick', 'stSbClearColor(\'' + path + '\')');
                fresh.textContent = '跟随主题';
            } else {
                fresh.className = 'st-hint-inline';
                fresh.textContent = '跟随主题';
            }
            box.appendChild(fresh);
        }

