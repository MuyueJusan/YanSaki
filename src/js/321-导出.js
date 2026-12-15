        // ===== 导出 =====

        function stPaneExport() {
            const c = stEditor.card;
            const warns = [];
            if (!String(c.name || '').trim()) warns.push('尚未填写角色名称，导出时将默认记为「未命名角色」。');
            if (c.spec === 'v1') {
                const drops = [];
                if (c.bookEntries.length) drops.push('世界书');
                if (c.regex.length) drops.push('正则');
                if (c.thScripts.length) drops.push('酒馆助手脚本');
                if (c.alternateGreetings.length) drops.push('备选开场白');
                if (drops.length) warns.push('V1 规格不支持' + drops.join(' / ') + '，导出后将予以舍弃。');
            }
            if (!stEditor.avatar) warns.push('尚未选择头像，导出 PNG 时将自动生成占位封面（JSON 导出不受影响）。');
            if (c.regex.length) {
                warns.push('本应用仅负责将正则脚本写入角色卡，不会在本地执行。');
            }
            if (c.thScripts.length) {
                warns.push('本应用仅负责将酒馆助手脚本写入角色卡，' +
                    '需在已安装酒馆助手插件的 SillyTavern 环境中运行。');
            }
            const json = stCardToStJson();
            const jsonText = JSON.stringify(json, null, 2);
            return stPaneHead('💾 导出',
                '支持导出为标准 <b>PNG 角色卡</b>（角色数据嵌入 <code>' +
                (c.spec === 'v3' ? 'ccv3' : 'chara') + '</code> 数据块，兼容 SillyTavern 直接导入）' +
                '或 <b>JSON</b> 文件（支持 V1 / V2 / V3 规格）。') +
                '<div class="st-sub">头像</div>' +
                '<div class="st-avatar-box">' +
                    (stEditor.avatar
                        ? '<img class="st-avatar-prev" alt="头像预览" src="' +
                          escapeHtml(stEditor.avatar) + '">'
                        : '<div class="st-avatar-prev"></div>') +
                    '<div>' +
                        '<div class="st-avatar-meta">' +
                            (stEditor.avatar
                                ? '已选择：' + escapeHtml(stEditor.avatarName || '（未命名文件）') +
                                  '<br>大小约 ' + Math.round(stEditor.avatar.length / 1024) + ' KB'
                                : '尚未选择头像，可直接导出并自动生成 ' +
                                  ST_PLACEHOLDER_W + '×' + ST_PLACEHOLDER_H + ' 规格占位图。') +
                            (stEditor.avatar && stEditor.avatar.length > ST_AVATAR_MAX
                                ? '<br><b>文件超过 ' + Math.round(ST_AVATAR_MAX / 1024) +
                                  ' KB，暂不随草稿存入本地存储，刷新页面后需重新选择。</b>'
                                : '') +
                        '</div>' +
                        '<div class="st-actions">' +
                            '<button class="st-mini" type="button" onclick="stPickAvatar()">📁 选择图片</button>' +
                            (stEditor.avatar
                                ? '<button class="st-mini st-danger" type="button" onclick="stClearAvatar()">✕ 清除</button>'
                                : '') +
                        '</div>' +
                    '</div>' +
                '</div>' +
                (warns.length
                    ? '<div class="st-note st-warn">' + warns.map(escapeHtml).join('<br>') + '</div>'
                    : '<div class="st-note">校验通过，可直接导出。</div>') +
                '<div class="st-sub">导出</div>' +
                '<div class="st-actions">' +
                    '<button class="st-big" type="button" id="st-png-btn" onclick="stExportPng()">🖼 导出 PNG 角色卡</button>' +
                    '<button class="st-big st-plain" type="button" id="st-json-btn" onclick="stExportJson()">📄 导出 JSON</button>' +
                '</div>' +
                '<div class="st-note" id="st-export-note">' +
                    (stEditor.lastExport
                        ? '上次导出：' + escapeHtml(stEditor.lastExport)
                        : '本次会话尚未执行导出。') +
                '</div>' +
                '<div class="st-sub">将要写入的 JSON（' + jsonText.length + ' 字符 · ' +
                    '约 ' + estimateTokens(jsonText) + ' tokens）</div>' +
                '<pre class="st-json" id="st-export-json">' + escapeHtml(jsonText) + '</pre>';
        }

