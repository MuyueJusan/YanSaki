        // ===== AI 聊天窗口放大 =====
        // 手机/窄屏 → 铺满整个浏览器窗口；桌面/宽屏 → 手机比例竖向居中
        let aiMaxPrevState = null;

        function scrollAiMessagesToBottom() {
            requestAnimationFrame(() => {
                const box = document.getElementById('ai-messages');
                if (box) box.scrollTop = box.scrollHeight;
            });
        }

        function toggleAiMaximize() {
            const card = document.getElementById('ai-card');
            const btn = document.getElementById('ai-max-btn');
            const on = card.classList.toggle('ai-maximized');
            document.body.classList.toggle('ai-max-on', on);

            if (on) {
                // 记下原来的展开状态；放大时收起设置面板，把高度让给聊天
                aiMaxPrevState = {
                    collapsed: card.classList.contains('ai-collapsed'),
                    settingsCollapsed: card.classList.contains('ai-settings-collapsed'),
                    advCollapsed: card.classList.contains('ai-adv-collapsed')
                };
                card.classList.remove('ai-collapsed');
                card.classList.add('ai-settings-collapsed', 'ai-adv-collapsed');
                btn.classList.add('active');
                btn.title = '退出放大';
            } else {
                // 还原放大前的折叠状态
                if (aiMaxPrevState) {
                    card.classList.toggle('ai-collapsed', aiMaxPrevState.collapsed);
                    card.classList.toggle('ai-settings-collapsed', aiMaxPrevState.settingsCollapsed);
                    card.classList.toggle('ai-adv-collapsed', aiMaxPrevState.advCollapsed);
                    aiMaxPrevState = null;
                }
                btn.classList.remove('active');
                btn.title = '放大聊天窗口';
            }

            scrollAiMessagesToBottom();
        }

        function isAiMaximized() {
            return document.getElementById('ai-card').classList.contains('ai-maximized');
        }

        // Esc 退出放大（忽略输入法组字；历史面板 / 上层弹窗 / 编写器浮层打开时让它们先处理）
        document.addEventListener('keydown', (e) => {
            if (e.isComposing || e.keyCode === 229) return;
            if (e.key !== 'Escape' || !isAiMaximized()) return;
            const hist = document.getElementById('ai-hist-panel');
            if (hist && hist.classList.contains('ai-hist-on')) return;
            if (document.querySelector('.modal-overlay.active')) return;
            if (typeof stIsOpen === 'function' && stIsOpen()) return;
            toggleAiMaximize();
        });

        // 点击遮罩（body 空白处）退出放大
        document.body.addEventListener('click', (e) => {
            if (e.target === document.body && document.body.classList.contains('ai-max-on')) {
                toggleAiMaximize();
            }
        });

