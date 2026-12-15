        // —— skill ——

        // 解析 SKILL.md。有 frontmatter 就用它；没有就用正文第一个标题当名字、
        // 第一段非标题文字当描述 —— 别人手写的 skill 不一定带 frontmatter
        // 「a, b、c / d」→ ['a','b','c','d']。触发词是**人随手写的**，分隔符全凭手感，
        // 所以几种都认。⚠ 一个字以内的直接丢掉 —— 单字触发词等于「每条消息都命中」，
        // 那不是触发，是把整个 skill 常驻进上下文
        function stCodeTrigList(raw) {
            return String(raw == null ? '' : raw)
                .split(/[,，、;；\/|\n]+/)
                .map(x => String(x).trim())
                .filter(x => x.length >= 2)
                .slice(0, ST_CODE_TRIG_MAX);
        }

        // 从 .js 源码里抠出 manifest。返回 { ok:true, m } 或 { ok:false, why }
        // ⚠ 每一条拒绝都要**说清为什么** —— 导入失败却只说「格式不对」的话，
        //   写 skill 的人只能靠猜
        function stCodeManifestOf(code) {
            const r = ST_CODE_MANIFEST_RX.exec(String(code || ''));
            if (!r) {
                return { ok: false, why: '文件开头缺少 /*!MANIFEST {…} !*/ 声明，' +
                    '无法识别工具名称与参数定义，因而无法注册给模型。' };
            }
            let m = null;
            try { m = JSON.parse(r[1]); }
            catch (e) { return { ok: false, why: 'MANIFEST 中的 JSON 解析失败：' + ((e && e.message) || e) }; }
            if (!m || typeof m !== 'object' || Array.isArray(m)) {
                return { ok: false, why: 'MANIFEST 必须为 JSON 对象' };
            }
            const name = String(m.name == null ? '' : m.name).trim();
            if (!ST_CODE_TOOLNAME_RX.test(name)) {
                return { ok: false, why: '工具名称「' + name + '」不合法——仅允许使用英文字母、数字、' +
                    '下划线及连字符（1–64 个字符）。此为模型接口协议的强制规范，' +
                    '包含中文或点号的名称将在调用阶段报错。' };
            }
            if (ST_CODE_TOOLS.some(t => t.name === name)) {
                return { ok: false, why: '工具名称「' + name + '」与内置工具冲突，请更换名称' +
                    '（建议添加前缀，如 skill_' + name + '），否则模型将始终优先调用内置工具。' };
            }
            const perm = Array.isArray(m.perm) ? m.perm.map(x => String(x)).filter(x => x) : [];
            const bad = perm.filter(p => ST_CODE_SANDBOX_PERM.indexOf(p) < 0);
            if (bad.length) {
                return { ok: false, why: '请求了暂不支持的权限：' + bad.join('、') +
                    '。当前支持的权限为：' + (ST_CODE_SANDBOX_PERM.join('、') || '（无）') +
                    '（card.read = 读取角色卡，card.write = 修改角色卡，progress = 上报进度）。' +
                    '为避免运行时调用失败，该 Skill 无法安装。' };
            }
            const desc = String(m.description || m.desc || '').trim();
            if (!desc) {
                return { ok: false, why: 'MANIFEST 缺少 description 字段，' +
                    '模型依赖此描述判断是否调用该工具。' };
            }
            const params = (m.parameters && typeof m.parameters === 'object' && !Array.isArray(m.parameters))
                ? m.parameters : { type: 'object', properties: {} };
            return { ok: true, m: { name: name, desc: desc.slice(0, 600), params: params, perm: perm } };
        }

