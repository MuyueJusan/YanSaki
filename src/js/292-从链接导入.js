        // —— 从链接导入 ——

        function stCodeSkillUrlSet(v) {
            // ⚠ 只写状态、不重画 —— 一个字一个字敲，重画会把光标顶掉
            stCode.skillUrl = String(v == null ? '' : v);
        }

        async function stCodeImportUrl() {
            if (stCode.skillBusy) return;
            const raw = String(stCode.skillUrl || '').trim();
            if (!raw) {
                stCode.skillErr = '请先输入或粘贴链接地址。';
                stCode.skillMsg = '';
                stCodeRepaint();
                return;
            }
            stCode.skillBusy = true;
            stCode.skillErr = '';
            stCode.skillMsg = '正在获取…';
            stCodeRepaint();
            let r;
            try {
                r = await stCodeUrlToSkills(raw);
            } catch (e) {
                stCode.skillBusy = false;
                stCode.skillErr = String((e && e.message) || e);
                stCode.skillMsg = '';
                stCodeRepaint();
                return;
            }
            stCode.skillBusy = false;
            if (!r.found.length) {
                stCode.skillErr = (r.errs && r.errs.length)
                    ? ('已获取内容，但无法安装：\n· ' + r.errs.join('\n· '))
                    : '已获取内容，但未包含可用的 Skill（无法提取名称）。';
                stCode.skillMsg = '';
                stCodeRepaint();
                return;
            }
            stCode.skillMsg = r.note || '';
            await stCodeSkillsApply(r.found, 0, '从链接导入：', r.errs);
        }

        function stCodeSkillDrop(name) {
            const key = String(name || '');
            stCode.skills = stCode.skills.filter(s => s.name !== key);
            stCodeSaveSkills();
            stCodeRepaint();
            stCodeFlash('已移除 skill：' + key);
        }

        function stCodeSkillClear() {
            if (!stCode.skills.length) return;
            if (!window.confirm('确定清空全部 ' + stCode.skills.length +
                ' 个 Skill 吗？（仅从当前浏览器本地移除，不影响磁盘上的原文件）')) return;
            stCode.skills = [];
            stCodeSaveSkills();
            stCodeRepaint();
        }

