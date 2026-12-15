        // ⚠ 覆盖时**只改 content / comment / keys**，条目对象本身留着（`id` 不变）——
        //   这样它还在原位、还是同一条，用户在世界书页里给它调过的东西
        //   （启用开关、正则开关、顺序）不会跟着被抹掉。
        function stPersonaBookWrite(action) {
            const out = String(stEditor.personaOut || '').trim();
            if (!out) { stExportMsg('⚠ 尚未生成结果。', 'warn', 'persona'); return; }
            if (!stEditor.card) return;
            if (!Array.isArray(stEditor.card.bookEntries)) stEditor.card.bookEntries = [];
            const a = stEditor.card.bookEntries;
            const r = stPersonaOutName(out);
            // ⚠ 记过账、但那条已经不在了（用户在世界书页删掉了）⇒ 当新条目处理。
            //   这件事也要**说出来**，否则「点了却没弹窗」看着像记账失灵了。
            const stale = !!(stEditor.personaBookRef && !stPersonaBookRefEntry());
            const prev = (action === 'overwrite') ? stPersonaBookRefEntry() : null;
            const e = prev || stBlankEntry();
            e.content = out;
            // 备注留空的话，世界书列表里那一行只剩「（没写备注）」+ 关键词，很难认出来
            e.comment = r.name || '人设';
            e.keys = r.name ? [r.name] : [];
            let idx;
            if (prev) { idx = a.indexOf(prev); }
            else { a.push(e); idx = a.length - 1; }
            stEditor.personaBookRef = e.id;
            stEditor.personaBookAsk = null;
            stSaveDraft();
            stRerender();
            // ⚠ 提示里那个「第 N 条」是**这次操作自己算出来的数**，所以它天然为真 ——
            //   push 被拆掉时 `a.length` 根本不会变，提示照样说得出口。
            //   ⇒ 断言别盯这句话，盯状态（条数 / 正文 / 备注 / 关键词）。见 RULES.md 六之二十五。
            //
            // ⚠ 一条既没有关键词、也不是常驻的条目**永远不会触发**，
            //   而「按钮点了、条目也建了、聊起来却像没生效」是最难查的一种坏。
            // ⚠ 回落这件事**必须在提示里说出来**：用的是卡名而不是生成结果里的名字，
            //   从条目本身完全看不出来（照样建好了、照样有内容）。
            const tail = r.fromOut ? ''
                : (r.name ? '（生成结果未包含「姓名:」，已回落使用角色卡名称）'
                          : '（生成结果未包含「姓名:」且角色卡尚未命名，请前往世界书页补充关键词以启用触发）');
            stExportMsg('✅ 已将' + (r.name ? '「' + r.name + '」' : '结果') +
                (prev ? '覆盖至世界书第 ' + (idx + 1) + ' 条'
                      : '追加为新的世界书条目（第 ' + (idx + 1) + ' 条）') +
                (stale ? '（原条目已不存在，已按新条目追加）' : '') + tail + '。',
                r.name ? 'ok' : 'warn', 'persona');
        }

        // 弹窗里的三个选择。⚠ 用「按钮 → 函数」而不是 `window.confirm`：
        //   confirm 只有两个出口，而这里要**三选一**，且「取消」必须等于**什么都不做**。
        function stPersonaBookAnswer(choice) {
            if (!stEditor.personaBookAsk) return;   // 没在问就别理（防重复点）
            if (choice === 'overwrite') { stPersonaBookWrite('overwrite'); return; }
            if (choice === 'new') { stPersonaBookWrite('new'); return; }
            stEditor.personaBookAsk = null;
            stRerender();
            stExportMsg('已取消，世界书未作变更。', 'warn', 'persona');
        }

        function stPersonaCopy() {
            const out = String(stEditor.personaOut || '');
            if (!out) { stExportMsg('⚠ 尚未生成结果。', 'warn', 'persona'); return; }
            // 名字跟另外三个按钮同源（取「姓名:」，取不到回落卡名）—— 四个按钮的反馈
            // 说的是同一个人，不然「复制」那条会看起来像在说别的东西
            const nm = stPersonaOutName(out).name;
            const done = ok => stExportMsg(ok
                ? '✅ ' + (nm ? '已复制「' + nm + '」的人设' : '已复制') +
                  '（' + out.length + ' 字符）。'
                : '复制失败，请手动选中预览框里的文字。', ok ? 'ok' : 'warn', 'persona');
            if (navigator.clipboard && navigator.clipboard.writeText) {
                navigator.clipboard.writeText(out).then(() => done(true), () => done(false));
                return;
            }
            // headless / 非安全上下文里 navigator.clipboard 可能没有，退回老路
            try {
                const ta = document.createElement('textarea');
                ta.value = out;
                ta.style.position = 'fixed';
                ta.style.opacity = '0';
                document.body.appendChild(ta);
                ta.select();
                const ok = document.execCommand('copy');
                ta.remove();
                done(ok);
            } catch (e) { done(false); }
        }

        function stPanePersona() {
            const busy = stEditor.personaBusy === true;
            const tpl = stPersonaTpl();
            const out = String(stEditor.personaOut || '');
            // 「要不要拿卡名当人物姓名」—— 勾选框的状态，以及卡名本身（标签里要显示它）。
            // ⚠ 勾选态**从状态渲染**，不是只活在 DOM 上 —— 否则 stRerender 一重建就弹回勾上
            const nameUse = stPersonaNameUse();
            const nm = stStr((stEditor.card || {}).name);
            const cfg = stAiCfg();
            const ready = stAiReady(cfg);
            const custom = !stPersonaTplIsDefault();
            // —— 模板库（第三十六轮）——
            // ⚠ 这三样全部**从状态/存储算**，不从 DOM 读：`stRerender()` 会把整个 pane
            //   重建，只活在 select / input 上的东西一切页就没了
            const tplId = stPersonaTplId();
            const tplIsBuiltin = stPersonaTplIsBuiltin();
            // 内置模板被改过（自定义的「改过」没意义 —— 它本来就是用户的）
            const tplDirty = tplIsBuiltin && custom;
            const tplList = stPersonaTplList();
            const tplName = stPersonaTplNameDraft();
            const labels = stPersonaLabels(tpl);
            const hit = out ? labels.filter(k => out.indexOf(k) >= 0).length : 0;
            // 折叠态**从状态渲染**，不是只活在 DOM 上 —— 否则 stRerender 一重建就弹回展开
            const tplOpen = stEditor.personaTplOpen === true;
            // 「参考素材」那一块的折叠态 / 标题提示 / 两个来源，同样全部从状态算
            const pickOpen = stEditor.personaPickOpen === true;
            const pickHint = stPersonaPickHintText();
            const loreSources = stPersonaLoreSources();
            return stPaneHead('🎭 人设生成器',
                '输入设定或要求，AI 将依据下方<b>模板</b>逐项补全并生成完整人设。' +
                '支持从世界书中选取若干条目作为<b>参考素材</b>（可选用当前角色卡世界书，或临时导入外部世界书，仅用于本次生成，不会写入角色卡）。' +
                '模板支持自定义编辑与多份命名保存（存储于浏览器本地，<b>不写入角色卡</b>）；' +
                '生成结果支持预览与手动微调，确认点击<b>写入</b>后方可写入角色描述或追加为世界书条目。') +
                '<div class="st-sub">设定需求</div>' +
                '<div class="st-field st-wide">' +
                    '<label for="st-persona-req">设定 / 要求 ' +
                        '<span class="st-hint-inline">描述人物核心特征，越具体效果越佳</span></label>' +
                    '<textarea id="st-persona-req" rows="3"' +
                        ' placeholder="例如：冷淡的吸血鬼女仆，偏爱红茶，畏惧阳光，言辞简短"' +
                        ' oninput="stPersonaReqSet(this.value)">' +
                        escapeHtml(stEditor.personaReq || '') + '</textarea>' +
                '</div>' +
                // 要不要拿卡名当人物姓名。**放在要求下面**：它跟「要求」一起构成输入，
                // 而不是跟生成按钮一起构成动作。
                // ⚠ 卡里还没写名字时**不禁用**它 —— 禁用看着像坏了；勾着也确实没东西可喂，
                //   所以直接把这个事实写在标签里
                '<div class="st-checks">' +
                    '<label class="st-check" title="启用后将把当前角色卡名称作为人物姓名提交给 AI；' +
                        '关闭则由 AI 依据设定自行拟定姓名">' +
                        '<input type="checkbox" id="st-persona-name-use"' +
                            (nameUse ? ' checked' : '') +
                            ' onchange="stPersonaNameUseSet(this.checked)">' +
                        '<span>使用角色卡名称作为人物姓名' +
                            (nm ? '（' + escapeHtml(nm) + '）' : '（当前角色卡尚未命名）') +
                        '</span>' +
                    '</label>' +
                '</div>' +
                // —— 参考素材（世界书）——
                // 折叠块，跟「模板」同一个 `.st-fold` 实现。**默认收起**：卡内世界书几十条，
                // 摊开会把「生成人设」按钮挤出屏幕。
                // ⚠ 两个来源共用一套渲染：`src` 只用来拼勾选键和标题，条目本身**同构**
                //   （卡内的是 card.bookEntries，导入的是 parseWorldBook 的产物）。
                // ⚠ 勾选框带 `data-key`（'card:<id>' / 'imp:<id>'），**不带下标** ——
                //   下标会被世界书页的增删挪走。
                '<div class="st-fold' + (pickOpen ? ' st-fold-open' : '') +
                    '" id="st-persona-pick-fold">' +
                    '<button class="st-fold-head" type="button" id="st-persona-pick-toggle"' +
                        ' aria-expanded="' + (pickOpen ? 'true' : 'false') + '"' +
                        ' aria-controls="st-persona-pick-body"' +
                        ' onclick="stPersonaPickFoldToggle()">' +
                        '<span class="st-fold-ico">▲</span>' +
                        '<span class="st-sub">参考素材（世界书）</span>' +
                        '<span class="st-fold-hint" id="st-persona-pick-hint">' +
                            escapeHtml(pickHint) + '</span>' +
                    '</button>' +
                    '<div class="st-fold-body" id="st-persona-pick-body">' +
                        '<div class="st-fold-inner">' +
                            (loreSources.length
                                ? loreSources.map(s =>
                                    '<div class="st-sub">' + escapeHtml(s.name) +
                                        ' · ' + s.entries.length + ' 条</div>' +
                                    '<div class="st-lore-list">' +
                                        s.entries.map(e => {
                                            const key = stPersonaPickKey(s.src, e.id);
                                            const ks = (e.keys || []).join('、');
                                            const meta = [];
                                            if (ks) meta.push(ks.slice(0, 28));
                                            if (!e.enabled) meta.push('停用');
                                            const label = stStr(e.comment) || '（未填备注）';
                                            return '<label class="st-check" title="' +
                                                    escapeHtml(label) + '">' +
                                                '<input type="checkbox" data-key="' +
                                                    escapeHtml(key) + '"' +
                                                    (stPersonaPickHas(key) ? ' checked' : '') +
                                                    ' onchange="stPersonaPickToggle(this)">' +
                                                '<span>' + escapeHtml(label) +
                                                    (meta.length
                                                        ? '（' + escapeHtml(meta.join(' · ')) + '）'
                                                        : '') +
                                                '</span>' +
                                            '</label>';
                                        }).join('') +
                                    '</div>').join('')
                                : '<div class="st-empty">当前角色卡暂无世界书条目，' +
                                    '可临时导入世界书 JSON（仅用于本次生成，不会写入角色卡）。</div>') +
                            '<div class="st-actions">' +
                                '<button class="st-mini" type="button" id="st-persona-lore-import"' +
                                    ' onclick="stPersonaLorePick()">📖 导入世界书 JSON</button>' +
                                '<input type="file" id="st-persona-lore-file" class="ai-hidden-file"' +
                                    ' accept=".json,application/json"' +
                                    ' onchange="stPersonaLoreFilePicked(event)">' +
                                (loreSources.length
                                    ? '<button class="st-mini st-plain" type="button"' +
                                        ' onclick="stPersonaPickAll(true)">全选</button>' +
                                      '<button class="st-mini st-plain" type="button"' +
                                        ' onclick="stPersonaPickAll(false)">清空</button>'
                                    : '') +
                                (stEditor.personaLore
                                    ? '<button class="st-mini st-danger" type="button"' +
                                        ' onclick="stPersonaLoreDrop()">✕ 移除导入的书</button>'
                                    : '') +
                            '</div>' +
                            '<div class="st-note">' +
                                '已勾选条目将与「设定 / 要求」一并提交 AI 作为参考。<br>' +
                                '⚠ <b>临时导入的世界书不会写入角色卡</b>，仅用于本次生成；' +
                                '如需持久保存至角色卡，请前往「世界书」页添加。<br>' +
                                '⚠ 已停用条目亦可勾选（「启用」状态仅控制对话时是否触发）。' +
                            '</div>' +
                        '</div>' +
                    '</div>' +
                '</div>' +
                // 「模板」折叠块 —— **默认收起**，点标题展开。
                // ⚠ 标题仍用 `.st-sub` 包着：它既是可见标签（默认 / 已自定义），
                //   也是套件按 `.st-sub` 去找的那个节点。
                '<div class="st-fold' + (tplOpen ? ' st-fold-open' : '') +
                    '" id="st-persona-tpl-fold">' +
                    '<button class="st-fold-head" type="button" id="st-persona-tpl-toggle"' +
                        ' aria-expanded="' + (tplOpen ? 'true' : 'false') + '"' +
                        ' aria-controls="st-persona-tpl-body"' +
                        ' onclick="stPersonaTplToggle()">' +
                        '<span class="st-fold-ico">▲</span>' +
                        // ⚠ 第三十七轮起内置有四份，「（默认）」这种说法不够用了
                        //   （四份里哪一份是「默认」？）—— 直接显示**名字**，
                        //   内置那份被改过再加一个「· 已改」
                        '<span class="st-sub">模板「' + escapeHtml(stPersonaTplName(tplId)) + '」' +
                            (tplDirty ? ' · 已改' : '') + '</span>' +
                        '<span class="st-fold-hint">' + labels.length + ' 项 · 点击展开编辑</span>' +
                    '</button>' +
                    '<div class="st-fold-body" id="st-persona-tpl-body">' +
                        '<div class="st-fold-inner">' +
                            // —— 切换（第三十六轮）——
                            // 内置一份 + 用户自己存的多份。`onchange` 立刻切、立刻落盘，
                            // 不设「确定」按钮：下拉本身就是那个动作
                            '<div class="st-field st-wide">' +
                                '<label for="st-persona-tpl-pick">当前模板 ' +
                                    '<span class="st-hint-inline">切换后下方将载入对应模板正文</span></label>' +
                                '<select id="st-persona-tpl-pick"' +
                                    ' onchange="stPersonaTplPick(this.value)">' +
                                    tplList.map(t =>
                                        '<option value="' + escapeHtml(t.id) + '"' +
                                            (t.id === tplId ? ' selected' : '') + '>' +
                                            escapeHtml(t.name) + (t.builtin ? '（内置）' : '') +
                                        '</option>').join('') +
                                '</select>' +
                            '</div>' +
                            // 名字：既是「另存为」的新名字，也是「改名」的目标。
                            // ⚠ 值**从状态算**（草稿空 ⇒ 当前模板的名字），否则重绘一次
                            //   用户敲了一半的名字就没了
                            '<div class="st-field st-wide">' +
                                '<label for="st-persona-tpl-name">模板名称 ' +
                                    '<span class="st-hint-inline">最多 ' + ST_PERSONA_TPL_NAME_MAX +
                                    ' 字 · 用于「另存为新模板」或「重命名」</span></label>' +
                                '<input type="text" id="st-persona-tpl-name" maxlength="' +
                                    ST_PERSONA_TPL_NAME_MAX + '" value="' + escapeHtml(tplName) + '"' +
                                    ' oninput="stPersonaTplNameSet(this.value)">' +
                            '</div>' +
                            '<div class="st-actions">' +
                                '<button class="st-mini" type="button" id="st-persona-tpl-save"' +
                                    ' onclick="stPersonaTplSaveAs()">💾 另存为新模板</button>' +
                                // 改名 / 删除只对**自定义**的显示：内置那份名字固定、删不掉，
                                // 摆一个点了只会弹「不能这样」的按钮等于骗人
                                (tplIsBuiltin
                                    ? ''
                                    : '<button class="st-mini st-plain" type="button"' +
                                        ' id="st-persona-tpl-rename"' +
                                        ' onclick="stPersonaTplRename()">✏ 重命名</button>' +
                                      '<button class="st-mini st-danger" type="button"' +
                                        ' id="st-persona-tpl-drop"' +
                                        ' onclick="stPersonaTplDrop()">🗑 删除模板</button>') +
                            '</div>' +
                            '<div class="st-field st-wide">' +
                                '<label for="st-persona-tpl">模板内容 ' +
                                    '<span class="st-hint-inline">' + labels.length + ' 项' +
                                    (tplIsBuiltin ? ' · 清空将恢复默认内置内容' : ' · 修改将自动保存') +
                                    '</span></label>' +
                                '<textarea id="st-persona-tpl" rows="14"' +
                                    ' oninput="stPersonaTplSet(this.value)">' +
                                    escapeHtml(tpl) + '</textarea>' +
                            '</div>' +
                        '</div>' +
                    '</div>' +
                '</div>' +
                // 状态提示：**挪到模板下面**（原来夹在模板和它自己的按钮之间，
                // 把「模板」和「跟模板一起看的 AI 配置」隔成了两截）
                '<div class="st-ai-status' + (ready.ok ? ' st-ok' : ' st-warn') + '"' +
                    ' id="st-persona-ai-status">' +
                    '当前生效：' + escapeHtml(stAiModeLabel(cfg)) +
                    (ready.ok ? '' : '\n⚠ ' + escapeHtml(ready.why)) +
                '</div>' +
                // 生成器的**工作状态**（「⏳ 正在让 AI 生成人设…」/「✅ 生成了 N 字符」…）
                // —— **就贴在按钮上方**。原来它只出现在浮层最上面那条常驻状态条里，
                //   眼睛在按钮上时看不见，点了没反应看着像坏了。内容由 `stPaintMsg()` 刷。
                '<div class="st-ai-status" id="st-persona-msg" style="display:none"></div>' +
                '<div class="st-actions">' +
                    '<button class="st-big" type="button" id="st-persona-run"' +
                        (busy ? ' disabled' : '') + ' onclick="stPersonaRun()">' +
                        (busy ? '⏳ 生成中…' : '✨ 生成人设') + '</button>' +
                    '<button class="st-big st-plain" type="button" id="st-persona-tpl-reset"' +
                        ' onclick="stPersonaTplReset()">↩ 恢复默认模板</button>' +
                '</div>' +
                '<div class="st-sub">生成结果' + (out
                    ? '（' + out.length + ' 字符' + (labels.length
                        ? ' · 模板 ' + labels.length + ' 项对上了 ' + hit + ' 项' : '') + '）'
                    : '') + '</div>' +
                (out
                    ? '<div class="st-field st-wide">' +
                        '<label for="st-persona-out">支持在此直接修改后再写入 ' +
                            '<span class="st-hint-inline">不会自动写入角色卡</span></label>' +
                        '<textarea id="st-persona-out" rows="16"' +
                            ' oninput="stPersonaOutSet(this.value)">' +
                            escapeHtml(out) + '</textarea>' +
                      '</div>' +
                      '<div class="st-actions">' +
                        '<button class="st-big" type="button" id="st-persona-write"' +
                            ' onclick="stPersonaApply(\'replace\')">📝 写入角色描述</button>' +
                        '<button class="st-big st-plain" type="button" id="st-persona-append"' +
                            ' onclick="stPersonaApply(\'append\')">➕ 追加到角色描述</button>' +
                        '<button class="st-big st-plain" type="button" id="st-persona-to-book"' +
                            ' onclick="stPersonaApply(\'book\')">📖 追加到世界书</button>' +
                        '<button class="st-big st-plain" type="button" id="st-persona-copy"' +
                            ' onclick="stPersonaCopy()">📋 复制</button>' +
                      '</div>'
                    : '<div class="st-empty" id="st-persona-empty">尚未生成结果。' +
                      '请填写设定要求后点击上方「✨ 生成人设」。</div>') +
                '<div class="st-note">' +
                    '模板中<b>每行以冒号结尾</b>，AI 将在冒号后补充对应内容，' +
                    '您可自由增删条目或调整字段名称。<br>' +
                    '⚠ 生成结果<b>需手动点击按钮方可写入角色卡</b>；当角色描述非空时，' +
                    '「写入角色描述」将弹出确认提示，「追加到角色描述」则直接附加于末尾。<br>' +
                    '「📖 追加到世界书」将结果保存为世界书条目，' +
                    '条目名称与关键词优先取自结果中的<b>「姓名:」</b>字段，' +
                    '若缺失则回落为角色卡名称，均为空时留空。<br>' +
                    '⚠ <b>已追加过一次</b>后再次点击将提示选择：' +
                    '「覆盖」更新原有条目、「追加为新条目」新建独立条目、「取消」放弃操作；' +
                    '重新生成人设后该记录自动重置。' +
                '</div>' +
                // 三选一弹窗。**从状态渲染**（`stEditor.personaBookAsk`）——
                // 不是凭空 appendChild，所以 `stRerender()` 重建面板时它不会掉、也不会出现两个。
                // 放在面板最后：它是盖住全屏的一层，DOM 位置不影响它盖住谁。
                (stEditor.personaBookAsk
                    ? '<div class="st-ask" id="st-persona-book-ask">' +
                        '<div class="st-ask-box" role="dialog" aria-modal="true"' +
                            ' aria-labelledby="st-persona-book-ask-title">' +
                            '<div class="st-ask-title" id="st-persona-book-ask-title">' +
                                (stEditor.personaBookAsk.name
                                    ? '「' + escapeHtml(stEditor.personaBookAsk.name) +
                                      '」已经添加过了，请选择'
                                    : '这份人设已经添加过了，请选择') +
                            '</div>' +
                            '<div class="st-ask-note">' +
                                '世界书中仍保留上一次「追加到世界书」创建的条目。' +
                                '选择<b>覆盖</b>将更新该条目正文（保留原位置与开关状态）；' +
                                '选择<b>追加为新条目</b>将新建独立条目。' +
                            '</div>' +
                            '<div class="st-actions">' +
                                '<button class="st-big st-plain" type="button"' +
                                    ' id="st-persona-book-cancel"' +
                                    ' onclick="stPersonaBookAnswer(\'cancel\')">取消</button>' +
                                '<button class="st-big" type="button"' +
                                    ' id="st-persona-book-overwrite"' +
                                    ' onclick="stPersonaBookAnswer(\'overwrite\')">覆盖</button>' +
                                '<button class="st-big st-plain" type="button"' +
                                    ' id="st-persona-book-new"' +
                                    ' onclick="stPersonaBookAnswer(\'new\')">追加为新条目</button>' +
                            '</div>' +
                        '</div>' +
                      '</div>'
                    : '');
        }

        function stPaneSys() {
            const c = stEditor.card;
            return stPaneHead('⚙ 系统提示词',
                '角色卡内置的系统提示词。在酒馆模式下，<code>system_prompt</code> 将覆盖预设主提示词，' +
                '<code>post_history_instructions</code> 将覆盖收尾槽' +
                '（若预设对应槽位启用了「禁止覆盖」则保持原样）。') +
                '<div class="st-grid">' +
                    stArea('卡片系统提示词 system_prompt', 'card.systemPrompt', {
                        id: 'sys', rows: 8, tall: true,
                        ph: '留空则沿用预设中的主提示词'
                    }) +
                    stArea('历史后指令 post_history_instructions', 'card.postHistoryInstructions', {
                        id: 'post', rows: 6,
                        ph: '置于聊天记录之后的收尾指令'
                    }) +
                '</div>' +
                '<div class="st-sub">深度提示词 depth_prompt（V3，存储于 extensions 字段）</div>' +
                '<div class="st-grid">' +
                    stArea('深度提示词正文', 'card.depthPrompt', {
                        id: 'dprompt', rows: 4,
                        ph: '按指定深度插入对话历史的补充指令'
                    }) +
                    stSelect('角色', 'card.depthPromptRole', [
                        { value: '0', label: '系统' }, { value: '1', label: '用户' }, { value: '2', label: 'AI' }
                    ], { id: 'dprole' }) +
                    stNum('深度', 'card.depthPromptDepth', 0, WI_MAX_INJECTION_DEPTH, {
                        id: 'ddepth', hint: '默认 4'
                    }) +
                '</div>' +
                (c.spec === 'v1'
                    ? '<div class="st-note st-warn">当前选用 V1 规格，本页内容不会写入导出文件。</div>'
                    : '');
        }

        function stPaneMeta() {
            const c = stEditor.card;
            const fmt = ts => {
                const n = Number(ts);
                if (!n) return '未设置';
                try { return new Date(n * 1000).toLocaleString(); } catch (e) { return String(n); }
            };
            return stPaneHead('ℹ 元信息',
                '记录作者、版本、标签等卡片元数据。此类信息不参与提示词拼装，' +
                '仅用于 SillyTavern 角色列表展示与检索。') +
                '<div class="st-grid">' +
                    stInput('作者 creator', 'card.creator', { id: 'creator', ph: '作者署名' }) +
                    stInput('角色版本 character_version', 'card.characterVersion', {
                        id: 'cver', ph: '1.0'
                    }) +
                    stInput('标签 tags', 'card.tagsText', {
                        id: 'tags', wide: true, ph: '以逗号分隔，例如：猫娘, 日常, 治愈'
                    }) +
                    stArea('作者备注 creator_notes', 'card.creatorNotes', {
                        id: 'notes', rows: 6,
                        ph: '面向使用者的说明与注意事项'
                    }) +
                    (c.spec === 'v3'
                        ? stArea('来源 source', 'card.sourceText', {
                            id: 'source', rows: 3,
                            ph: '每行一项：填写来源链接或标识 ID'
                          })
                        : '') +
                '</div>' +
                '<div class="st-sub">时间戳（仅 V3 支持）</div>' +
                '<div class="st-kv">' +
                    '<b>创建时间</b><span>' + escapeHtml(fmt(c.creationDate)) + '</span>' +
                    '<b>修改时间</b><span>导出时自动更新为当前时间</span>' +
                '</div>' +
                '<div class="st-actions">' +
                    '<button class="st-mini" type="button" onclick="stTouchDate()">重置为当前时间</button>' +
                '</div>';
        }

