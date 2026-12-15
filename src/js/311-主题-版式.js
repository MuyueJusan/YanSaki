        // ---------- 主题 / 版式 ----------

        function stSbSetTheme(id) {
            if (ST_SB_THEME_IDS.indexOf(String(id)) < 0) return;
            stEditor.card.statusBar.theme = String(id);
            stSbSync();
            stSaveDraft();
            stRerender();
        }

        function stSbApplyTemplate(i) {
            const t = ST_SB_TEMPLATES[Number(i)];
            if (!t) return;
            const c = stEditor.card;
            const n = stSbCount(c.statusBar.blocks);
            if (n && !window.confirm('当前画布包含 ' + n + ' 个块。\n\n' +
                '应用版式模板「' + t.name + '」将替换全部现有内容，确定继续吗？')) return;
            c.statusBar.blocks = stSbTplBlocks(t.id);
            c.statusBar.theme = t.theme;
            stEditor.sbSel = '';
            stEditor.sbOpen = {};
            stSbSync();
            stSaveDraft();
            stRerender();
        }

