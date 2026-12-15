# saki.html 项目文档

> 个人主页「YanSaki的小屋」——单文件 HTML 应用，无构建步骤，直接双击打开即可运行。
>
> - 入口文件：`G:\saki\saki.html`
> - 相对资源：`fonts/fusion-pixel-12px-proportional-ja.ttf`（全页**唯一**的外部文件，7 012 636 字节）
> - 规模：**35 275 行 / 1 837 607 字节**（≈ 1 795 KB；单文件，HTML + CSS + JS 全内联）
>   —— 现量口径，2026-10-29 第三十七轮。**别照抄这行**：判据永远现量，`node build.js --check`。

---

## 目录

| 文档 | 内容 |
|---|---|
| [README.md](README.md) | 本文件：总览、文件结构、启动流程、持久化、验证体系 |
| [01-clock-calendar.md](01-clock-calendar.md) | 时钟（含时区、复古模式）与交互式日历 |
| [02-ai-chat.md](02-ai-chat.md) | AI 对话：供应商、预设、`{{user}}` 宏、流式、重试 |
| [03-tavern.md](03-tavern.md) | 酒馆模式：角色卡、世界书、作者注释、用户人设、提示词预设 |
| [04-card-editor.md](04-card-editor.md) | SillyTavern 角色卡编写器（全屏浮层，16 个选项卡） |
| [05-games.md](05-games.md) | 小游戏：Cat Runner / Doodle Jump / Cat Parade |
| [06-fonts-theme.md](06-fonts-theme.md) | 字体（本地像素字体）与复古皮肤 |
| [CHANGELOG.md](CHANGELOG.md) | 更新与修复记录 |

---

## 1. 文件结构

```
G:\saki\
├── src\                      ← **现在改这里**：161 个功能模块（CSS 20 / JS 138 / HTML 3）
│                               · `manifest.json` 决定拼装顺序 —— **顺序就是语义**
│                               · `INDEX.md` 是构建自动重写的模块索引（别手改）
│                               · 全部存 **LF**；产物是 CRLF，构建时统一转
├── build.js                  ← 把 `src/` 拼回 `saki.html`，并同步 `index.html`
│                               `node build.js` 构建 · `--check` 只校验 ·
│                               `--where 关键字` 搜模块 · `--baseline` 跟拆分时基线比
├── saki.html                 ← **产物**（`build.js` 从 `src/` 拼出来，**别直接改**）
│                               ⚠ 真品判据：**1 837 607 字节 / 35 275 行**（`sha1 7dddd8c9f98d…`，第三十七轮）。
│                                 ⚠ 但**别抄这个数**：产物是不是最新的，唯一判据是
│                                   `node build.js --check`（退出码 0 = 磁盘上的产物与 `src/` 一致）。
│                                   `check.js` 的 `BUILD-SYNC` 那一项跑的是同一件事。
│                                 行数是 `grep -c ''` 口径（末行 `</html>` 后没有换行，所以 `wc -l` 会报 35 274）。
│                                 ⚠ **仓库里已经没有旧副本了** —— 六份 `saki - 副本*.html`
│                                   已于 **2026-09-30 删除**（身份 / 恢复办法见本节末尾「那六份副本去哪了」）。
│                                   以前这里写「旁边那几份副本字节数都很接近，别靠文件名认」——
│                                   陷阱没了，**但判据没变：只认 `sha1sum`**。
│                                 ⚠ **这个数会漂** —— 本行换过好几轮
│                                    （`1 467 029 / 65df7b0b` → `1 487 774 / ecb46ca8de99`
│                                     → `1 493 542 / d0bf0d34` → `1 495 761 / 98ecb1b1`
│                                     → `1 500 654 / e3a3797c` → `1 502 845 / 9293421443`
│                                     → `1 514 918 / f26eb8c02a9e` → `1 515 017 / b3149a58ea13`
│                                     → `1 550 630 / f48bd9a507c9` → `1 589 633 / a3ff5e1ad77a`
│                                     → `1 594 295 / 47e78fa4a57f` → `1 620 020 / d58a4f2d17ae`
│                                     → `1 620 220 / ef62eba8edb3` → `1 745 476 / 1999e14eccea` → 现在这份），
│                                    每一版写进来的时候都是真的。
│                                 ⚠ **别把这里当「远端上一版」的线索** —— 远端现在是什么版本
│                                    **只能现查**（`_verify/deploy-check.js`）。本行以前写过
│                                    「那个 1 467 029 字节的版本现在是远端上一版」，那句话
│                                    早在好几轮之前就不成立了（**没人管的历史断言 = 错的**）。
│                                    判据永远现量：`sha1sum saki.html`
├── index.html                ← **发布副本**，内容与 `saki.html` **逐字节相同**（在 git 里是同一个 blob）。
│                               ⚠ 站点发的是**它**（GitHub Pages 只认 `index.html`）。
│                                 **`build.js` 会一起写它**（内容就是同一个 Buffer），
│                                 所以「改完忘了 cp」这个老坑在正常流程里已经没有了；
│                                 只有用 `--no-index` 构建时才需要自己补。
│                                 ⚠ **别把它当独立文件改** —— 两边一分叉就没人知道哪份是对的。
├── setup-dev.sh              ← 开发环境准备（把技能与记忆装回新设备，见本节「在新设备上把技能与记忆装回去」）
├── android\                  ← APK 壳（`build.sh` / `verify.sh` / `tools\release.js`；产物与 keystore 走 gitignore）
├── .github\workflows\static.yml ← Pages 发布（推 `main` 触发；三条工作流见本节末尾「仓库与发布」）
├── CNAME                     ← `yansaki.top`
├── .gitattributes            ← `* -text`：**绝不**做行尾转换（本项目混行尾，理由见本节末尾「仓库与发布」）
├── .gitignore                ← 排除 `.workbuddy-ai/`（记忆 / 凭据）与 `_verify/shots/`（每次重生成的截图）
├── _audit-2026-09-20.md      ← 审查报告（**留着**，不是残留）
│                               ⚠ 原来的 `_disk.txt` / `_disk2.txt` / `_disk3.txt`（09-20 03:42~03:47
│                                 的一次性磁盘快照）**已于第十七轮删除** ——
│                                 `_disk3.txt` 是「tmpdir 里 12 个前缀」的唯一出处，
│                                 内容已并进本文 §7，删前先并档、不是直接丢。
├── _verify\                  ← 验证 harness（20 套 + 探针，见 §7）
├── fonts\
│   ├── fusion-pixel-12px-proportional-ja.ttf  ← **页面唯一引用的那份**（7 012 636 字节）
│   └── myFont.ttf / ttf\ / web\               ← 另外 4 个文件没任何地方引用（见 06 第二节）
└── markdown\                 ← 本目录
```

> **2026-10-29（第三十八段）从根目录清掉了 22 个路径 / 111 340 623 字节（≈ 106 MiB）** ——
> 它们之前是「跟踪中但在磁盘上不存在」的状态（`git status` 一片 `D`）。
> 逐项核过**没有任何脚本读它们**（`build.js` / `android\build.sh` / `android\tools\*` /
> `_verify\*.js` 全搜过；`@font-face` 只指向 `fonts\` 里那份），所以删的是**文档的错觉**，不是功能：
>
> | 删掉的 | 字节 | 说明 |
> |---|---|---|
> | `saki.zip` | 1 928 087 | 09-18 20:00 的打包留档，内容早已落后十几轮 |
> | `fusion-pixel-font-12px-proportional-ttf-v2026.09.01\`（9 个文件） | 35 076 610 | 解压目录；其中 `ja.ttf` 与 `fonts\` 里那份**是同一个 blob**（`41f9db9b…`），纯重复 |
> | `fusion-pixel-font-10px-monospaced-ttf-v2026.09.01\`（9 个文件） | 19 617 028 | 另一套（10px 等宽），从没被引用过 |
> | `fusion-pixel-font-*-v2026.09.01.zip` ×2 | 35 077 884 + 19 618 304 | 上面两套的原始压缩包 |
> | `gemini-code-1789390600262.html` | 22 710 | 早年的外部生成片段，从未进过产品 |
>
> **取回来**：它们都在 `HEAD`（`49741c1`）里，删的只是工作树 ——
> `git show 49741c1:"<路径>" > <输出>`，或者干脆 `git checkout 49741c1 -- "<路径>"`。
> 五个语言变体以后要换字形也走这条路，见 `06` 第二节。

### 源码在 `src/`：拆分与构建（2026-10-28 第三十二轮）

原来改任何一个功能都要在 3.3 万行里 grep 定位。现在按**功能**拆成 161 个模块
（CSS 20 / JS 138 / HTML 3），构建时**纯拼接**回一份单文件。

```
src/
├── manifest.json          ← 拼装顺序（数组顺序 = 拼接顺序）
├── INDEX.md               ← 构建自动生成的模块索引（文件 / 行数 / 标题 / 主要符号）
├── 000-HTML-头-doctype-meta-字体.html
├── style/010…029-*.css    ← 20 块，按 CSS 分区切
├── 100-BODY-页面骨架与静态标记（含 </style> + script 开标签）.html
├── js/200…335-*.js        ← 138 块，按 `// ===== 功能 =====` 横幅切
└── 900-HTML-尾-script-闭标签-body-html.html
```

> ⚠ **样式块的 `</style>` 闭标签住在 `100-BODY` 的**第一行**，不在最后一个 `.css` 里。**
> 第三十三轮加 `029` 时才发现的坑：它原先挂在 `028` 末尾，于是新模块整段掉到样式块**外面** ——
> 页面不报错、控制台不报错、`check.js` 全绿，只有 `getComputedStyle` 能看出来（`display` 是
> `block` 而不是 `none`）。**新增 CSS 直接往 `style/` 组末尾追加就行，别再往最后一个 .css 里塞闭标签。**

**切点怎么定的**（这条比「切成什么样」重要，换人重切要照这个来）：

- JS 的切点必须是**顶层语句边界**。判据不是手写花括号计数器，而是
  **V8 自己的解析器**：把 `<script>` 开头到候选行之前的所有行拼起来喂给
  `new vm.Script(...)`，能编译通过 ⇔ 那里深度为 0。
  ⚠ 手写计数器在 `ST_SHOOTER_SRC` 那段（一个两千多行的模板字面量，里面塞着
  整份 HTML + 它自己的 `<script>`）上**必错**。
- 切点优先取注释横幅，但 boxed banner（上下两条 `// ====` 夹标题）要**回退到
  注释块开头**再切 —— 否则横幅会被劈到上一块里。
- CSS 没有语句，判据是「花括号深度 0 + 在注释行」。⚠ 多行盒子注释
  （`/* ====` / 中间几行不以 `*` 开头 / `===== */`）要单独认，只看行首会把
  块切成 1 行、标题取空。
- 单块超过 620 行就在内部补切（JS 找「注释 + 紧邻顶层声明」，CSS 找「注释 +
  紧邻选择器」）。唯一豁免是 `ST_SHOOTER_SRC` —— 它是一个模板字面量，切不开。

**五条不能违反的**：

1. **顺序就是语义**。JS 顶层 `const` / `let` 不提升，文件末尾还有一段立即执行的
   启动代码（`bindTouchButtonEvents()` / `stInit()` …）。重排 `manifest.json` 会直接坏。
2. **`src/` 存 LF，产物是 CRLF**。构建统一转。`src/` 里出现裸 `\r` 构建会报错。
3. **`saki.html` 是产物**。直接改它，下次构建就没了 —— 构建会拦（见下面「两道闸门」）。
4. **`ST_SHOOTER_SRC` 仍然不许手改**。它现在独占一个模块
   （`js/335-内嵌小游戏-ST_SHOOTER_SRC…js`），改游戏还是走
   `_verify/_mk-shooter-embed.js` 重新生成。
5. **`check.js` 读的是产物**，不是 `src/`。所以「改了 `src/` 忘了构建」会让所有
   套件对着旧产物跑 —— 这正是它新增第 6 项 `BUILD-SYNC` 的原因。

**两道闸门**（都反向测过）：

- `build.js` 自己：`src/.build-stamp.json` 记着上次构建的 sha1。磁盘上的
  `saki.html` 跟它不一致 ⇒ **拒绝构建**并让你确认（`--force` 才覆盖）。
  防的是「绕过 `src/` 手改产物，然后被下一次构建静默冲掉」。
- `check.js` 的 `BUILD-SYNC`：用 `build.js` 导出的 `assemble()` 现场拼一遍，
  跟磁盘上的产物逐字节比。防的是「改了 `src/` 忘了构建，套件对着旧产物给绿灯」。
  ⚠ 判据**复用同一个函数**，不在 `check.js` 里抄第二份拼装逻辑。

**常用命令**：

```bash
node build.js                 # 构建（同时写 index.html）
node build.js --check         # 只校验：src/ 拼出来 == 磁盘上的 saki.html
node build.js --where stBookFind   # 在所有模块里搜关键字，打印 文件:行号
node _verify/_split-once.js   # 重新从单文件切一次（约 20 s；平时用不到）
```

⚠ 拆分**没有改变产物的任何一个字节**：拆完立刻按 manifest 拼回去，
sha1 = `1999e14ecceafade2202fcb29ac0dbc302d2ca79`、1 745 476 B，与原文件**逐字节一致**。
所以这一轮不需要重跑全部断言来「证明没坏」—— 但 `check.js` 仍从 5 项变 6 项，
总数随之变化，见 §7。

### 那六份副本去哪了（2026-09-30）

`saki - 副本.html` / `(2)` … `(6)` 这六份**已于 2026-09-30 删除**（用户指定：只删这一族，
`saki.zip`、字体、两个字体 zip 一律不动）。

> ⚠ **「一律不动」只管到 09-30。** 2026-10-29 用户要求清 README 的无效项，
> `saki.zip`、两套解压目录、两个字体 zip 已经在同一批里删了（明细 + 取回命令见上面 §1
> 文件树下面那张表）。这句话留着，是因为**日志只追加、不回头改写** —— 它在 09-30 是真的。

它们曾经是这份项目里最像「正确文件」的陷阱 —— 项目铁律说「**留两份就一定有一份是错的**」，
这里留了**六份**，而且**没有一份是当前版**（sha1 互不相同）。删之前逐项核过：

- **不是任何脚本的目标** —— `_verify/` 里 `PAGE` / `PAGE_FILE` / `ROOT` 全部指向 `G:/saki/saki.html`；
  全仓库 `grep 'saki - 副本'` 只命中文档（`.gitattributes` 的一条注释、本文件、
  以及 09-20 / 09-21 / 09-23 与 `CHANGELOG` 的**历史记录**），**没有一处是代码**。
- **删除只是「从当前树里拿掉」，不是改写历史** —— 六份都进过仓库（`d4d7d93`「接入 Git 仓库」），
  blob 永远在历史里；`d4d7d93` 是 `main` / `apk` 的**共同祖先**，两边都取得到。

```bash
cd /g/saki
git show d4d7d93:'saki - 副本 (6).html' > /tmp/before.html     # 按需换名字
```

| 名字 | blob（`git ls-tree d4d7d93`） | 字节 |
|---|---|---|
| `saki - 副本.html`     | `63db0c637cbe258ac06ff5bf1bf1966aae640b30` | 1 153 796 |
| `saki - 副本 (2).html` | `e67c27cf7dbd0846fe055083b4ce4a3183ea228c` | 1 198 715 |
| `saki - 副本 (3).html` | `93831c0957fe634a8e84adfcd4e9847f3b086fe7` | 1 275 998 |
| `saki - 副本 (4).html` | `804ebcc69a3f7eddacf84754e82868b56dab6c94` | 1 282 103 |
| `saki - 副本 (5).html` | `c72ba1d4bbb4d64031dcd82c1e480876b62725fd` | 1 297 723 |
| `saki - 副本 (6).html` | `4e53489bacfd7e027747409fdaac04e6d057bb2a` | 1 350 754 |

⚠ 其中 `(6)` 是个**干净的回滚点**：2026-09-21 实测它跟「小游戏那一轮**之前**的真品」逐字节相同。
⚠ **别再往根目录放这一族文件** —— 名字里的序号跟「离真品多近」**没有任何关系**，只能按 `sha1sum` 认。
真要留回滚点，**用 git 标签 / 分支**，别用文件名。
⚠ 本条是**改主意**的记录：`markdown/2026-09-20.md` 与 `CHANGELOG` 里「用户选择保留」那句话
**在当时是真的**，日志只追加、不回头改写。

### 本目录里有两类文件：**文档** 和 **镜像**

上面 `01…06` / `README` / `CHANGELOG` 是文档，直接改。另外六份**不是文档，是镜像** ——
源头在别处，**改这里没有任何效果**（应用不读它们），只会让你以为记忆已经更新了：

| 本目录 | 源头 | 是什么 |
|---|---|---|
| `MEMORY.md` | `.workbuddy-ai/memory/MEMORY.md` | 项目长期笔记。**每次会话自动整份注入**，所以必须短。⚠ **别在文档里写死任何「上限」数字，连「目标大小」也别写**：流传的 `≈16.7 KB` / `15.5 KB 完整` / `18.4 KB 必截` 三个数**来自不同快照、彼此矛盾**（见当日日志「第十五轮」），而且**注入的快照会滞后于磁盘** ⇒ **用「磁盘上多少字节」反推会不会被截是错的**。⚠ 连**本文件自己**曾经写的「目标 ~11 KB」也**已经漂了**（写完两轮内就改了两次、还超了）⇒ **这里不写数**，只守行为：**每轮写完量字节数，涨了就删旧条**（删之前先确认那条没在 `RULES.md` 里重复）。⚠ **加新条前先删旧的**，别只往上堆 |
| `RULES.md` | `.workbuddy-ai/memory/RULES.md` | 同一份笔记的**展开版**（完整来龙去脉 + 函数名），按需读 |
| `YYYY-MM-DD.md` | `.workbuddy-ai/memory/YYYY-MM-DD.md` | 分段工作日志，**只追加** |
| `SKILL.md` | `~/.workbuddy-ai/skills/verify-single-file-html-app/SKILL.md` | 「怎么验证单文件 HTML 应用」的技能原文 |
| `SKILL-git-push.md` | `~/.workbuddy-ai/skills/git-push-existing-github-repo/SKILL.md` | 「把本地文件夹推进一个**已有**仓库」的技能原文（远端可能是在跑的线上站点、用 `reset --soft FETCH_HEAD` 代替 `--force`、转私有会让 Pages 变 404 等） |
| `SKILL-android-apk.md` | `~/.workbuddy-ai/skills/wrap-html-in-android-apk/SKILL.md` | 「把单文件 HTML 页面封成可安装的 Android APK」的技能原文（免 Gradle 手工链路；`file://` 是 opaque origin 会打死 `localStorage`；javac 必须 JDK 11/17，21+ 会让 d8 内部崩） |

放一份在这里是为了**跟着项目走**（`.workbuddy-ai/` 不一定跟仓库一起备份）。
代价是**会漂** —— 改完记忆或技能之后顺手同步一遍，**方向永远是「从源头拷过来」**：

```bash
cd /g/saki
for f in .workbuddy-ai/memory/*.md; do cp "$f" "markdown/$(basename "$f")"; done
cp "C:/Users/YanSaki/.workbuddy-ai/skills/verify-single-file-html-app/SKILL.md" markdown/SKILL.md
cp "C:/Users/YanSaki/.workbuddy-ai/skills/git-push-existing-github-repo/SKILL.md" markdown/SKILL-git-push.md
cp "C:/Users/YanSaki/.workbuddy-ai/skills/wrap-html-in-android-apk/SKILL.md" markdown/SKILL-android-apk.md
```

### 反向：在**新设备**上把技能与记忆装回去（`setup-dev.sh`）

`.workbuddy-ai/` 不进仓库，所以换一台机器 clone 下来之后，**技能和记忆都还没装** ——
而且镜像的**文件名 / 路径跟运行时对不上**（`SKILL-git-push.md` → `git-push-existing-github-repo/SKILL.md`），
手动 `cp` 很容易装错地方或者**装反方向**。仓库根的 `setup-dev.sh` 就干这件事：

```bash
bash setup-dev.sh              # 只看计划（默认，什么都不改）
bash setup-dev.sh --go         # 真装：只补本地没有的，已存在的一律不动
bash setup-dev.sh --go --force # 连已存在的也覆盖（在别的设备上改过、要拉回来时用）
```

⚠ **默认不覆盖是故意的** —— 记忆的真相源是**本地**（`markdown/` 才是副本），
在**写这份记忆的那台机器**上跑，覆盖等于把新内容冲掉。
⚠ 脚本**绝不碰** `.workbuddy-ai/git/credentials`；新设备第一次推送要自己配一次凭据
（见 `SKILL-git-push.md` 第 3 节 —— 凭据文件要放在被 gitignore 掉的目录里）。

### 仓库与发布（2026-09-23 接入）

`G:\saki`（工作副本）→ **push** → `github.com/MuyueJusan/YanSaki`（公开仓库，`main`）→ **GitHub Pages** → `https://yansaki.top/`

| 项 | 值 |
|---|---|
| 远端 | `https://github.com/MuyueJusan/YanSaki` —— **必须公开**，免费版 Pages 不支持私有仓库 |
| 部署 | `build_type = workflow` ⇒ 靠 **`.github/workflows/static.yml`** 把整个仓库根目录发出去 |
| 域名 | 仓库根的 `CNAME` = `yansaki.top`；`https_enforced = true` |
| 发布文件 | **`index.html`**（= `saki.html` 的逐字节副本，在 git 里是同一个 blob） |

⚠⚠ **`CNAME` 和 `static.yml` 都不能删** —— 删了域名断、站点不再更新。
⚠ 另外两条 workflow（`hugo.yml` / `jekyll-gh-pages.yml`）是 GitHub 建 Pages 时自动塞进来的**废件**：
`hugo.yml` **0 成 9 败**、`jekyll-gh-pages.yml` 3 成 5 败，每次 push 都跑、都红。
⚠⚠ **它们不是「纯噪声」—— 会真的把部署掐掉。** 三条 workflow **全部**
`on: push: branches:["main"]`、**全部** `concurrency: { group: "pages", cancel-in-progress: false }`；
而 GitHub 的语义是**新进入同一组的 run 会取消「已在排队（pending）」的那个**
（`cancel-in-progress: false` 只保证不打断**正在跑**的）⇒ 一次 push 同时触发三条 ⇒ **互相取消**，
谁恰好在 pending 谁死（实测两次：`68e9d84` / `4002051`，run 从 created 到 updated 只差 **1 秒**）。
**症状是「推送成功、线上没变」**，很容易误判成 CDN 缓存。
**判据**：被取消的 run `GET /actions/runs/<id>/jobs` 返回 **`total_count: 0`**
（一条 job 都没调度 ⇒ **不是**构建失败），且 `GET /deployments` 里最新那条**还停在更早的 sha**
（排队阶段被取消**根本不会创建 deployment**）。
**解锁**：`POST /actions/workflows/static.yml/dispatches {"ref":"main"}` ——
`workflow_dispatch` 只触发被点的那一条，独占并发组（实测 21 秒、7 个 step 全绿）。
**已处理（2026-09-23）**：两条都**停用**了（`disabled_manually`，用户选的是「停用」而不是「删」）——
不再被 push 触发 ⇒ 并发组不再被抢，而且**历史 run 记录保留着**（hugo.yml 0 成 9 败那些还在）。
想恢复任意一条：`PUT /actions/workflows/<文件名>/enable`。
诊断工具 `_verify/deploy-check.js`（只读）；细节见 `SKILL-git-push.md` §9 与 `RULES.md` 六之二十。

> ⚠⚠ **`git push` 绿 + 远端 blob 一致，只证明「仓库对了」，不证明「站点对了」。**
> 唯一的判据是**线上那个文件的字节算 sha1，跟本地比**：
> `node _verify/deploy-check.js`（线上 `index.html` vs 本地，逐字节；`--runs` 顺带查 Actions / deployment）。
> ⚠ 别用 HEAD 请求比字节数 —— HEAD 的 `content-length` 是压缩后的，要 GET。

**行尾**：`.gitattributes` 写死 `* -text`，**外加**本地 `core.autocrlf=false`，两道都要。
本仓库**混行尾**（`saki.html` / `index.html` 纯 CRLF；`markdown/` / `_verify/` 纯 LF），
而系统级 `core.autocrlf=true` 会把纯 LF 那批检出成 CRLF ⇒ 镜像 `cmp`、`sha1`、字节计数**全崩，
而且症状离现场很远**。判据是 `git ls-files --eol`（该跟磁盘一致），**不是**「我设过 `core.autocrlf=false`」。

**改完怎么发**：`cp saki.html index.html`（⚠ **别忘**，否则线上还是旧的）→ `git add -A` →
`git commit` → `git push`。凭据存在 `.workbuddy-ai/git/credentials`（**已 gitignore，永不入库**）。

⚠ **转私有是一次实测过的坑**：`PATCH {"private":false}` 改回来**不够** —— Pages 配置是被**删掉**的，
得 `POST /pages {build_type:"workflow"}` 重建 + `PUT /pages {cname}` 补域名 + 手动 dispatch 一次
`static.yml`，否则 `yansaki.top` 一直 404。细节见技能 `git-push-existing-github-repo`。

`saki.html` 内部结构（按行号）：

```
1     ~ 6278   <head> + <style>     全部 CSS（6 278 行，含 6278 的 </head>）
6279  ~ 6956   <body> 标记          手机菜单 / 时钟 / 日历 / AI 对话 / 编写器 / 浮层 / 游戏弹窗（678 行）
6957  ~ 35273  <script>              全部 JS（28 317 行）
35274 ~ 35275  </body> </html>
```

规模：**35 275 行 / 1 837 607 字节**（≈ 1 795 KB；单文件，HTML + CSS + JS 全内联）。

> ⚠ **这几个数字会漂。** 要重新取就一条命令，别凭印象写：
> ```bash
> cd /g/saki && wc -l saki.html && grep -n "^ *</head>\|^<body>\|^ *<script>\|^ *</script>\|^ *</body>\|^ *</html>" saki.html
> ```
>
> ⚠⚠ **从第二十四轮起，上面这条命令会多吐出 4 行 —— 它们在内联的游戏源码里面。**
> 第二十四轮把整份 `retro_vector_space_shooter` 内联成了 `ST_SHOOTER_SRC` 常量
> （一个跨 **2 354 行**的模板字面量，`32918 ~ 35271`，见 §7 的 `_mk-shooter-embed.js`），
> 那里面**自己也有** `</head>` / `<script>` / `</body>` / `</html>`。
> 实测现在匹配到 **10 行**，只有 6 行是真的：
>
> | 真（外层文档） | 假（游戏源码里的字符串） |
> |---|---|
> | `6278 </head>` · `6279 <body>` · `6957 <script>` · `35273 </script>` · `35274 </body>` · `35275 </html>` | `33042 </head>` · `33246 <script>` · `35270 </body>` · `35271 </html>\`;` |
>
> 判据：**真的那 6 行行尾没有反引号 / 分号**（`35271` 那行结尾是 `` </html>`; `` —— 那是常量的收尾）。
> 挑错了会**静默**得到一组错的区间（看起来完全正常）。
>
> ⚠ **`wc -l` 只会报 35 274** —— 末行 `</html>` 后面**没有换行**，所以它少算一行。
> 两个数都对（文件里确实有第 35 275 行），**别拿一个去「修」另一个**。
> ⚠ 上面那条命令里 `</head>` / `<script>` 这些**必须带 `^ *`** —— 它们在文件里是**缩进**的，
> 写成 `^</head>` 一条都匹配不到，而命令本身不会报错，只会**安静地少给你几行**。

⚠ **下面两张表里的行号都会漂** —— 往 CSS 里插一段，它后面所有区块的锚点整体后移。
别把行号当坐标用，只当「大概在哪个区间」；真要跳转就 `grep` 注释横幅的原文
（`grep -n "/\* .*<关键词>" saki.html`）。本文件的行号在每次大改之后都需要重新对齐。

---

## 2. body 顶层区块

| 行号 | 区块 | id / 类 |
|---|---|---|
| 6023 / 6023 | **手机比例下的入口菜单**（窄屏 / 极扁窗口才出现） | `#mobile-nav` `.mobile-nav` |
| 6042 / 6042 | 时钟卡片 | `#clock-tz-card` `.clock-container` |
| 6066 | 交互式日历卡片（默认折叠） | `#calendar-card` `.calendar-container.collapsed` |
| 6095 / 6095 | AI 对话区域 | `#ai-card` `.ai-container` |
| 6370 / 6370 | SillyTavern 角色卡编写器（折叠入口卡片） | `#st-card` `.st-container` |
| 6410 → 6411 | 编写器全屏浮层 | `#st-overlay` → `#st-shell` |
| 6437 / 6437 | **🔌 API 全局配置按钮**（在小游戏按钮**上方**） | `#api-global-btn` `.game-entry-btn` |
| 6442 | 小游戏入口按钮 | `#game-entry-btn` |
| 6447 | 贴贴按钮（外链） | `.hug-button` |
| 6452 | 小游戏 Modal | `#gameModal` |
| 6527 | **🔌 API 全局配置 Modal** | `#apiGlobalModal` |

> ⚠ 两个按钮**共用 `.game-entry-btn`** 这个类（就是那条 `margin-top`）——
> 所以 `.game-entry-btn` 这类锚点会指向**第一处**（API 全局配置按钮）。要精确就用 `#` 那个 id。
>
> 小游戏弹窗**里面**的三个锚点（第二十四轮加的，不在上表里 —— 上表只收 body 顶层）：
> `#gameCard` **6453** · `#gameShooterWrap` **6516** · `#gameShooterFrameHost` **6517**。
>
> ⚠⚠ **这一整节的行号在 2026-09-24 整体 +83**（首页内容模块化，往 `<head>` 插了一段
> `.st-mod` 的 CSS）。**别按加法推** —— 那次的位移恰好是 83，但上一次实测过
> 「同一张表里 +20 与 +41 并存」。取真值一律 `grep`，然后跑 `_verify/_audit-anchors.js` 核对。
> ⚠⚠ **2026-09-23（第二十轮：Vertex 列模型 + 完整模式 Key）整张表 +6**
> （`</style>` 从 5574 挪到 **5580**）。这 6 行**全部来自样式块**：把原来逐条补的
> 三条 `[hidden] { display: none }`（`.apig-vertex-box` / `.apig-sa-masked` /
> `.apig-verify-out`）**收敛成一条全局** `[hidden] { display: none !important; }`，
> 连带那段「为什么必须兜底」的注释一起写进去。**正文一行没动** ⇒ 三个弹窗内锚点也是 +6。
> ⚠ 上一轮（第十九轮）是 **+58**、第十八轮是 **+20**、第十七轮是 **+194** ——
> **位移形状每轮都不一样**：这一轮「删 3 条加 1 条」净 **+6**，靠「我插了几行」永远推不出来。
> ⚠ 前几轮的教训照旧：**加在 `<style>` 末尾也不是零位移**（`</style>` 之后的锚点照样整体后移）；
> 产品里那句「放末尾 = 零位移」的注释**是错的**（已改）。
>
> ⚠⚠ **2026-09-28（第二十三轮：世界书关键词标签控件）§3 整张表有两段位移并存** ——
> `<style>` 里插了两处：`.st-tag*` 那组（**+82**，插在 `.st-chip.st-const` 之后）与
> `body.retro-mode .st-tag*` 那组（**再 +27**，插在 `body.retro-mode .st-chip` 之后）
> ⇒ **旧行号 ≥ 4248 的 +109，3868~4247 的 +82，再往前的 +0**。
> 所以 `_fix-anchors.js` 要传**两段**：`node _fix-anchors.js 3868:82,4248:109`
> （⚠ 第二段是**累计**增量；⚠ 断点用**去掉本轮插入之后的旧行号**，拿新行号当旧行号它会报 ❌ —— 这次踩了一次）。
> §2 走审计那套判据直接取值，不受影响。**正文一行没动**，所以三个弹窗内锚点也不动。
> **一律重跑 `_audit-anchors.js`，再拿 `_fix-anchors.js` 逐行核。**

> ⚠⚠ **2026-10-28（第三十轮：人设生成器的「参考素材」）实测：位移法的前提当场失效。**
> 这一轮只往 `<style>` 插了两处（`.st-lore-list` 在 3118 之后 +15、`body.retro-mode .st-lore-list`
> 在 4287 之后再 +12 ⇒ 累计 27），按位移算 §2 应该 5847 → **5874**，
> 但审计说真值是 **5932** —— 差着 **58**。**那 58 行不是这一轮加的**：
> 拿 `git show HEAD:` 把改动**之前**的产品和 README 取出来跑同一个审计，
> 它**照样报 ❌ 50 行对不上** ⇒ **旧值在本轮之前就已经漂了**（第十二轮那次的 +58 只记在备注里，表没跟着改）。
>
> ⇒ **`_fix-anchors.js` 的「旧值 + 位移」隐含一个前提：表里的旧值本来是对的。**
> 这个前提**没有断言盯着**，漂了也不报错，只会在下一次「+位移」时把错值当成新真值抄进去 ——
> 而且**看起来完全正常**（仍然是个横幅，仍然 ✅）。**这跟六之八十七是同一类病：前提失效伪装成产品坏了。**
>
> 前提不成立时改用**名字匹配**：把 CSS 区所有横幅块抽出来，按 §3 表里的名字算中文关键字命中率取最佳，
> 每行打 2~3 个候选**给人核**（`_verify/_tmp-banners.js`，一次性）。这一轮 43 行里
> **只有 5 行匹配不到**（多行大横幅的标题埋在 `/* ====` 的下一行），单独 `grep` 取。
> ⚠ 抄进表之前**逐行回读** `sed -n "<n>p" saki.html`，判据是「那一行是横幅 **且** 名字对得上」——
> 光「是个横幅」不够（见上面第二十四轮那次假绿）。
> ⚠ 表外的两个数字也要一起改：小游戏弹窗内三个锚点（`#gameCard` 等）与 §3 脚注那 5 个横幅行号。

> ⚠ **这 9 个锚点是靠 `id="…"` 定位的，不靠注释横幅** —— 所以可以直接核对：
> `grep -n 'id="mobile-nav"\|id="clock-tz-card"\|id="calendar-card"\|id="ai-card"\|id="st-card"\|id="st-overlay"\|id="st-shell"\|id="gameModal"' saki.html`。
> ⚠ **它们**会**随每次往 `<head>` 里插 CSS 整体后移** —— 2026-09-20 第十八 / 十九轮
> 各往 CSS 里加了 ~20 行，第二十轮（手机菜单）加了 91 行，第二十一轮（手机菜单的复古适配
> + 卡名标注）又加了 ~110 行，第二十二轮（卡名挪进面板）净减 3 行，**第二十三轮（预制块）
> 加了 54 行**，**第二十四轮（小游戏内联 + 战机弹窗）加了 27 行** ⇒ 整张表还得重取一次。
> **别信记忆里的数字，现 `grep`。**
> ⚠ **第二十三轮实测：同一张 §3 表里出现了两种位移** —— 预制块的 CSS 分两处插（功能样式 +
> 复古覆盖），于是 `3614 / 3812` 是 **+43**、`4160` 往下是 **+54**。**按加法推必错。**
> 这一轮是靠 `_audit-anchors.js` 一次性把 17 行全指出来的（§2 九行 + §3 八行）。
> ⚠⚠ **第二十四轮实测：`_audit-anchors.js` 的软提示这次没响，`1890 复古模式覆盖` 是假绿。**
> 新增的 CSS 横幅就落在 1890（原文案里也有「复古」两个字）⇒ 硬判据「那一行是横幅 ✅」
> 照样通过、软提示「共享字 ≥ 2」也被 `复古` 两个字满足了。**真相是整段 §3 尾部
> 集体 +27**（`1917 / 2219 / 2382 / 2471 / 2581 / 2648 / 2840 / 2917 / 3121 / 3641 /
> 3839 / 4187 / 4771 / 4873 / 4890 / 4902 / 4958 / 4986 / 5113`）。
> ⇒ **审计工具报 ✅ 不等于对**，它只保证「那一行是个横幅」。名字跟正文对不上时还是得人看。
>
> ⚠⚠ **同一轮还踩了一次「抄了旧读数」**：文档里引用的 `check.js` 计数
> （`declared` 1019 → 987 / `886 → 859`）是**抽出 `stShooterFocus` 之前**量的 ——
> 那个函数在**内联源码之外**，所以 `function name(` 与 `declared` 两边各 **+1**。
> **那一轮**的真值是 **887 → 860 / declared 1020 → 988 / used 150 → 146**，
> 而且**闸门自己就会把这行打出来**（不用另写探针）：
>
> ```
> 内联游戏源码: 切掉 108651 字节；顶层 `function name(` 887 → 860；declared 1020 → 988；used 150 → 146
> ```
>
> ⇒ **工具的输出也是「当时的读数」，重构一次就作废。** 核文档数字要**重新跑一遍工具**，
> 不能抄上一次的输出 —— 这跟「行号会漂」是同一类病。
> ⚠⚠ **2026-10-28（第三十轮）实测它又作废了一次**：现在是
> `顶层 function name( 1029 → 1002；declared 1173 → 1142；used 183 → 179`
> —— 上面那两个数**当时是对的、现在不是**。**别把「现在真值」四个字写进文档**，
> 要写就写「截至某轮」。
>
> ⚠⚠ **第十二轮（人设生成器折叠）实测：§2 整表 +58，§3 里是两种位移（+55 / +58）。**
> 折叠块的 CSS 插在 2810 附近、retro 补丁插在 3721 附近 ⇒ `2840…3641` 那几行 **+55**，
> `3839` 之后 **+58**。⚠ 同一轮还发现 §3 那串「多行大横幅」里的 `2355` **本来就是错的**
> （真值 2382）—— **这张表不是「算一次就永远对」，而且错的数会被反复抄下去**。
> ⇒ 改完产品**先跑 `_verify/_audit-anchors.js`**（只读），它一次把 §2 / §3 **每一行**都指出来
> （漂了的会报「不是横幅；最近的上一个横幅在 N」，§2 直接给真值）；
> 取真值用 `_verify/_fix-anchors.js`，**别按加法推**。

---

## 3. CSS 分区

CSS 按功能分块，注释横幅可作导航锚点：

| 行号 | 区块 |
|---|---|
| 41 | 全局像素字体设置（`*` 基座） |
| 79 | 顶部控制栏 |
| 109 | 小游戏入口按钮 |
| 429 | 顶部标题 |
| 438 | 毛玻璃卡片基类 `.glass-card` |
| 451 | 时钟容器 |
| 469 / 516 | 时区切换开关 / 时区按钮网格 |
| 581 | 数字时钟 |
| 617 | 日历容器 |
| 854 | **AI 对话区域** |
| 1001 | 模型设置子面板 |
| 1077 | 流式 / 非流式开关 |
| 1112 | **SillyTavern 风格 `{{user}}` 宏设置** |
| 1225 | 系统提示词预设 |
| 1274 | **酒馆模式 · 角色卡 / 世界书** |
| 1328 | 可折叠字段 |
| 1479 / 1481 | 来源细类配色（这条系统消息从哪来）/「第一段」单独配色 |
| 1522 | 世界书全局设置 |
| 1582 | 条目本轮会不会插入 |
| 1606 | 提示词预设：槽位列表 + 排序 / 编辑 |
| 1794 | 温度滑块 |
| 1810 | 聊天界面 |
| 1864 | 消息行：气泡 + 重试按钮 |
| 1960 | 贴贴按钮 |
| 1992 | Modal 弹窗 |
| 2075 / 2124 / 2142 / 2152 | 游戏列表 / Canvas / 触屏按键 / 十字键 |
| 2218 | **复古线框战机**（整页游戏：卡片放宽档 `.game-card--wide` + iframe 容器） |
| 2245 | **复古模式覆盖** |
| 2555 | 酒馆模式 · 复古皮肤 |
| 2718 | **SillyTavern 角色卡编写器**（多行大横幅） |
| 2807 / 2917 / 2984 | 全屏浮层 / 左侧选项卡 / 右侧内容 |
| 3329 | 条目 / 脚本卡片 |
| 3406 | MVU 变量框架 |
| 3610 | MVU 状态栏外观编辑器 |
| 4323 | 浮层复古皮肤 |
| 4591 | 编写器里的 AI 助手 |
| 4939 | **Code（Agent）页**（多行大横幅） |
| 5536 | Code 页 · 复古皮肤 |
| 5638 | **AI 聊天窗口「放大」模式**（多行大横幅） |
| 5655 / 5667 / 5723 | 遮罩 / 撑满高度 / 桌面居中 |
| 5751 | **手机比例下的入口菜单**（多行大横幅） |
| 5878 | **复古模式：手机菜单照 Win98 / Win2000**（多行大横幅） |

> 多行大横幅有好几处（2718 / 4939 / 5638 / 5751 / 5878）—— 它们是**多行**写法
> （`/* ====` 换行再写标题），单行横幅的提取脚本扫不到标题那一行，
> 所以 `_audit-anchors.js` 会取**整块**再找名字。
> 找它们要 `grep -n "SillyTavern 角色卡编写器\|Code（Agent）页\|手机比例下的入口菜单\|照 Win98"`。
> ⚠⚠ **这五个数字就是上表那五行**（同几个横幅）—— 但它们在 2026-09-23 之前**整整落后了一轮**
> （写的是 2576 / 4439 / 5125 / 5238 / 5365，比表里少 20）⇒ **`_audit-anchors.js` 只核表里的行，
> 不核这行注释**，所以它悄悄错了没人知道。**改表的时候顺手看一眼这行。**
> ⚠⚠ 2026-09-24 又漂了一次：首页内容模块化往 `<head>` 插了一段 `.st-mod` 的 CSS，
> **3150 之后的行整体 +83**（2660 之前的不动）⇒ 表里那 11 行与这 5 个数字一起改了。
>
> ⚠ **别靠加法算** —— 插入点分散时每段的偏移量都不同。**2026-09-23（第十九轮）实测这张表
> 是「一段位移」**：`336` 之后**整体 +58**，而最上面三行（41 / 79 / 109）**一行没动**
> —— 因为这一轮加的 CSS 全在它们**之后**。⚠ 拿不准就把分段写成 `1:0,120:58` 喂给
> `_fix-anchors.js`，它逐行核「旧值 + 位移」是不是横幅，不是就**大声报 ❌**。
>
> ⚠ **2026-09-23（第二十轮）实测：`132` 之后整张 +6**（最上面三行照旧不动）。
> 这一轮样式块里**只删 3 条加 1 条**（三条逐类的 `[hidden]` 收敛成一条全局的），
> 净 **+6** —— ⚠ **「删 3 加 1」看着像 -2，实际是 +6**（全局那条带了一整段注释）。
> 分段写成 `1:0,132:6`。**又一次印证：位移只能现量。**
>
> ⚠⚠ **第十七轮（API 全局配置）实测：`113` 之后整张 +194。** 这一轮只在 `.game-entry-btn`
> 那条规则后面插了**一处** CSS（约 194 行：全局配置弹窗 + 「配置来源」开关 + 复古覆盖），
> 所以位移是**统一的**。⚠ 但**别把「这次是统一的」当成规律** —— 上一轮就是两种位移并存。
> ⚠ 取真值的可靠办法：`node _verify/_fix-anchors.js`（一次性工具，只读）——
> 它按 `旧值 + 位移` 逐行核「那一行**是不是横幅**」并把横幅原文打出来，
> **每行都能人工核**。⚠⚠ 别用它早期那版「单调对齐 + 共享字」的启发式：**实测会错**
> （本轮就把「系统提示词预设」对到 1047、「条目本轮会不会插入」对到 1438，
> 而真值是 1091 / 1448）—— 两个都**是横幅**，所以光看「是不是横幅」看不出来。
> **一律重新 `grep`**，或者直接跑 `_verify/_audit-anchors.js`（只读，会指出哪几行对不上）。

---

## 4. 启动流程

`<script>` 末尾（约 25 292 行）：

```js
bindTouchButtonEvents();     // 小游戏触屏按键
renderTimezoneButtons();     // 时区按钮网格
updateClock();               // 立即画一次时钟
renderCalendar();            // 画日历
initAiArea();                // AI 配置回填 + 宏 + 预设 + 酒馆 UI
stInit();                    // 编写器：读草稿 + 首次渲染
setInterval(updateClock, 1000);
```

`initAiArea()` 会依次：

1. 填充供应商下拉框 → `syncAiProviderUI()`
2. 回填 API Key / 流式开关 / 温度 / 最大 Token / 系统提示词
3. **预设认领** —— 老配置没存过 `promptPreset` 时，按内容（`aliases`）把预设认回来，
   并顺手把老版默认提示词升级成带性格描述的完整版
4. `renderPromptPresets()` → `syncPromptPresetUI()` → `renderPromptUI()` → `renderTavernUI()`
5. `fillUserMacroInputs()` → `syncUserMacroUI()`（里面按酒馆模式决定锁不锁「用户人设」）
6. `setAiModelOption(aiConfig.model)`

> 注意：**配置的读取与清洗不在 `initAiArea()` 里**，而是在脚本求值阶段
> （`let aiConfig = { ...AI_DEFAULTS }` 之后紧跟的那几个 IIFE）。所以任何函数运行时
> 看到的 `aiConfig` 都已经是清洗过的。

---

## 5. 持久化

**`localStorage` 共 11 个键**（下表的 10 个 + 末行那个降级标记）：

> ⚠ **skill 正文不在 `localStorage` 里。** 它住在 **IndexedDB**（库 `saki-code`、表 `kv`），
> 只有「IDB 用不了」时才退回 `localStorage`，并顺手打上 `stCodeSkillsLsDirty` 脏标记。
> 见 §6 `stCode` 那一节。

| 键 | 内容 | 写入点 |
|---|---|---|
| `aiChatConfig` | 整个 `aiConfig` 对象（供应商 / 密钥 / 提示词 / 酒馆设置 / 宏设置 / 第一段 / **`followGlobal`** / **`own`**） | `aiPersist()`（唯一入口）、`persistUserMacro()`、`persistSystemPrompt()`、`persistTavern()`、`onTavernSetting()` 等 |
| `apiGlobalCfg` | **API 全局配置**（`apiGlobal`：服务商 / Base URL / Key / 模型 / 模型列表缓存 / 温度 / 上限 / 流式 / 第一段）。⚠ **全站唯一真相源** —— 【ai对话】默认跟随它，【编写器】的「跟随」也指向它 | `apiGlobalPersist()`（改它的只有主页那个弹窗） |
| `clockTimezone` | 选中的时区 | `setClockTimezone()` |
| `stCardDraft` | 编写器草稿（含 `card`、`rawTh`、当前页、折叠态） | `stSaveDraft()` |
| `stCardAvatar` | 编写器头像 data URL（超过 900 KB 不存） | `stSaveDraftInner()` |
| `stAiCfg` | 编写器 AI 助手的**独立**配置（供应商 / 密钥 / 模型 / 温度 / 第一段） | `stAiSave()` |
| `stAiUiCfg` | 编写器 AI 面板的参数（要求 / 氛围 / 条数…，**不含密钥**） | `stAiSaveUi()` |
| `stCodeUi` | Code 页的界面状态（当前会话 id / 思维强度 / 分栏 / 手机端显示哪一栏 / 折叠菜单） | `stCodeSaveUi()` |
| `stCodeSessions` | **Code 页的会话历史**（含消息、工具调用记录、**任务清单 `tasks`**、**自动加载过的 skill 名单 `autoSkills`**；最多留 40 个会话） | `stCodeSaveSessions()` |
| `stCodeSkills` | 导入过的 skill（名字 / 描述 / 正文 / **触发词 `triggers`**）。⚠ **只在降级路里用** —— 主存是 IndexedDB（`saki-code` / `kv`），IDB 写成功后 `stCodeSkillClearLs()` 会把这个键**删掉** | `stCodeSaveSkills()` → `stCodeSkillWrite()` → `stCodeSkillWriteLs()` |
| `stCodeSkillsLsDirty` | 上面那条降级路的**脏标记**（`'1'`）。⚠ 不打的话 IDB 恢复后会读到旧的那份 | `stCodeSkillWriteLs()`（`stCodeSkillClearLs()` 清） |
| `stCodeMemo` | **Code 页的项目记忆**（用户长期要求，一行一条，上限 4000 字） | `stCodeSaveMemo()` |

**注意**：`localStorage` 里存着 API Key 与**完整的会话历史**（含角色卡正文片段）。
这是本地单机应用，不上传，但共用电脑时要留意 —— 尤其 `stCodeSessions` 会越攒越大。

---

## 6. 核心数据模型

> ⚠ **本节不写行号**（2026-09-23 第十八轮改的）：这里原来有几处「`let aiConfig` 在 6795 行」
> 这种数字，实测**早就漂了**（真实值 7549），而且没有任何工具管它们。
> 带着错的数字比不写更坏 ⇒ 要定位一律 `grep` 符号名
> （`let aiConfig = ` / `const API_GLOBAL_FIELDS` / `let stAi = ` …），别照抄数字。

### `aiConfig`（默认值 `AI_DEFAULTS`，实例是 `let aiConfig`）

分五组：

| 组 | 字段 |
|---|---|
| 连接 | `provider` / `baseUrl` / `apiKey` / `model` / `stream` / `temperature` / `maxTokens` |
| 提示词 | `systemPrompt` / `promptPreset` / `customPrompt` / `promptEnabled` / **`firstSeg`**（「第一段」，永远排在发给模型的最前面，空着就不发） |
| 酒馆 | `tavernEnabled` / `tavernCard` / `tavernLore` / `tavernGreetingIndex` / `tavernScanDepth` / `tavernRecursive` / `tavernIncludeNames` / `tavernCaseSensitive` / `tavernMatchWholeWords` / `tavernGroupScoring` / `tavernMinActivations` / `tavernMinActivationsDepthMax` / `tavernMaxRecursionSteps` |
| 作者注释 / 人设 / 预设 | `tavernAnText` / `tavernAnPosition` / `tavernAnDepth` / `tavernAnRole` / `tavernAnInterval`、`tavernPersonaPosition` / `tavernPersonaDepth` / `tavernPersonaRole`、`tavernPresetId` / `tavernPresets` / `tavernTimed` |
| 宏 | `userMacroEnabled` / `userName` / `charName` / `addressStyle` / `addressAffix` / `addressTemplate` / `addressInject` |

### `apiGlobal` / `aiConfig.own`（API 全局配置）

| 对象 | 字段 |
|---|---|
| `apiGlobal`（存 `apiGlobalCfg`） | `provider` / `baseUrl` / `apiKey` / `model` / `models`（拉过的列表缓存）/ `temperature` / `maxTokens` / `stream` / `firstSeg` + **Vertex 四格** `authMode`（`key` / `sa`）/ `project` / `location` / `saJson` —— **全站唯一真相源**，只有主页【🔌 API 全局配置】那个弹窗改它 |
| `aiConfig.followGlobal` | 布尔，默认 `true`。【ai对话】的「配置来源」：`true` = 跟随 `apiGlobal`，`false` = 用 `aiConfig.own` |
| `aiConfig.own` | 【ai对话】切到「独立配置」时自己那一套（字段同 `apiGlobal`，**没有** `models` 缓存）。⚠ 它跟 `apiGlobal` **互不影响**。⚠ 切到独立时是**整份快照**（含 Vertex 那四格），所以独立模式**能**用全局配好的 Vertex 项目 / SA，只是**这个面板改不了**那几格（界面上有一句明说） |

⚠⚠ **`aiConfig` 顶层那 12 个 API 字段是「生效值」，不是真相源。** 全站 40 多个读点
（`aiConfig.apiKey` / `aiConfig.model` …）读的都是它，只在两处刷新：
`initApiGlobal()`（载入时）与 `saveApiGlobal()`（全局面板保存后）—— 都走 `aiApplyEffective()`。
⇒ **别在别的读点改成「按来源取」**：漏一处就是一处静默的旧值。
⚠ **加字段要同时改三处**：`API_GLOBAL_FIELDS`（白名单）/ `API_GLOBAL_DEFAULTS` /
`apiGlobalNormalize()`。漏了白名单 ⇒ `apiGlobalPick` 静默不抄那一格
（症状是「切一次来源那一格就空了」）；漏了归一化 ⇒ 从 localStorage 读回来是脏值。
⚠⚠ **还有第四处：`getAiConfigFromInputs()`**（【ai对话】那个面板）。它返回的是**新对象**，
`aiCommitInputs` 里 `aiConfig = cfg` 会把没列进去的字段**整个抹掉**，接着
`aiSyncOwnFromEffective()` 又拿它去 `apiGlobalPick()` ⇒ 在【ai对话】点一次保存，
独立那份里**没被列进去的字段全被打回默认**。第十八轮就在这里漏了 Vertex 那四格
（画面上没有任何东西会变，只有真去用 Vertex 才发现）。**漏了它比漏前三处更隐蔽。**

⚠ 写 `aiChatConfig` **一律走 `aiPersist()`**（唯一入口）；改 `apiGlobal` 走 `apiGlobalPersist()`。
⚠ 用户**真的在【ai对话】里改了**那几个字段时才调 `aiSyncOwnFromEffective()` 同步 `own`
（它自己带 `followGlobal === false` 的守卫）—— 放进 `aiPersist()` 里无条件跑的话，
跟随模式下改一次系统提示词就会把用户那份独立配置**静默冲掉**。

### `stAi` / `stAiUi`（编写器 AI 助手）

| 对象 | 字段 |
|---|---|
| `stAi`（存 `stAiCfg`） | `mode`（`follow` / `own`）/ `provider` / `proto`（`''` = 跟着服务商）/ `baseUrl` / `apiKey` / `model` / `models` / `temperature` / `maxTokens` / `stream` / `firstSeg`（只在 `own` 下生效，`follow` 时现读 **`apiGlobal.firstSeg`**） |
| `stAiUi`（存 `stAiUiCfg`） | 扩写：`exOpen` / `exReq` / `exReqFree` / `exSource` / `exFree` / `exKeepBook` / `exCount` / `exMood` / `exMoodFree` / `exFormat` / `exDepth`；开场白：`grOpen` / `grCount` / `grMood` / `grMoodFree` / `grLen` / `grExtra` / `grIncOff` / `grTarget` / `grShowInject`；运行时态（**不持久化**）：`exRunning` / `exErr` / `exMsg` / `exRaw` / `exPreview` + `gr*` 同名一套 |

`stAiCfg()` 是**唯一**的取配置入口 —— `mode === 'follow'` 时走 `stAiFollowCfg()`（现读 **`apiGlobal`**），
`own` 时读 `stAi`，返回值统一带上解析好的 `proto` 与 `providerLabel`。

⚠⚠ **`follow` 指向 `apiGlobal`，不是 `aiConfig`。** 第十七轮改的 —— 在那之前它读 `aiConfig`，
而 `aiConfig` 会跟着【ai对话】的「独立配置」一起变，等于编写器**又悄悄跟回了对话**。
`stAiOwnFields()` 里那张「跟随到了什么」的只读表**也必须读 `apiGlobal`**（同一个坑，两处）。

⚠ 这两个对象都**不属于卡片**，不进 `stCardDraft`，也不进导出。

### 互斥关系

`promptEnabled`（原系统提示词）与 `tavernEnabled`（酒馆模式）**互斥**：

- 开酒馆 → `promptEnabled = false`，并清空 + 锁住「用户人设」里除昵称外的所有输入项
- 开原提示词 → `tavernEnabled = false`

---

## 7. 验证体系

`C:\Users\YanSaki\WorkBuddy AI\2026-09-17-00-10-39\_verify\` 下有 **8 层验证**，改完代码必须全绿。

⚠ **这一套要 `jsdom`**，而它装在 managed workspace 里，**不在那个目录下**。
不指 `NODE_PATH` 会直接 `Cannot find module 'jsdom'`。

⚠ **`NODE_PATH` 必须是 Windows 风格的路径。** 写成 Git Bash 那种
`/c/Users/…/node_modules` 的话 Node **不会报「路径不对」**，而是继续
`Cannot find module 'jsdom'` —— 看起来就像「jsdom 没装」，会白白去查半天。
`C:/Users/…` 或 `C:\Users\…` 都行，`/c/Users/…` 不行。

```bash
cd "C:/Users/YanSaki/WorkBuddy AI/2026-09-17-00-10-39/_verify"
N="C:/Users/YanSaki/.workbuddy-ai/binaries/node/versions/22.22.2-3/node.exe"
export NODE_PATH="C:/Users/YanSaki/.workbuddy-ai/binaries/node/workspace/node_modules"
"$N" run-all.js
```

（`run-all.js` **自己也会设 `NODE_PATH`**，所以整跑时这句 `export` 可以不写 ——
它是留给「单独跑某一层」的时候用的。另外 `G:\saki\_verify\` 那 20 套是**零依赖**的，不用 `NODE_PATH`。）

> ⚠⚠ **这一份驱动第二十一轮才修好，之前它一直是「跑不动」的**（不是套件坏了）：
> - 它原来也用 **`spawnSync`** ⇒ 8 层**全部 `0.0s` + 「没有可解析的收尾行」**、合计
>   「0 通过 / 0 失败」。⚠ **`0.0s` 是唯一线索**（真跑过的层不可能 0.0s）。
>   ⇒ 已改异步 `spawn`；⚠ **本地那份早改过了，外部这份漏了** —— 修的时候要问「这件事有几份实现」。
> - 单层上限原来是 **360 s**（项目规矩是 ≥ 900 s）⇒ 已改成 **900 s**。
> - **视觉层的收尾删 profile**原来是 `kill()` → `rmSync(profile, {maxRetries: 8, retryDelay: 150})`，
>   这一句**永不返回**。⚠⚠ 真因是**量的**（猜错两次之后）：
>   **这个 tmpdir 里删一个文件要 ~200 ms**（写只要 6 ms，实测 216 ms vs 6 ms），
>   而一个 Chrome profile 有几百个文件 ⇒ 光删就 100 s 起。
>   ⚠ **跟 Chrome、跟重试次数、跟产品都无关**（把 `maxRetries` 从 8 调到 0 照样卡）。
>   ⚠ 换成 `fs.promises.rm` + 3 秒上限**也不行** —— `process.exit()` **拦不住它**：
>   Node 退出时会等 libuv 线程池里那个正在跑的删除任务做完
>   （实测：汇总行打完 `371/371 通过` 之后进程还活着 30 s+，驱动那边只看到 `TIMEOUT`）。
>   ⚠ 症状：**检查在 108 s 就全跑完了**，然后卡到超时，报 `TIMEOUT`（看着像「这一层跑不完」）。
>   ⇒ 已改成**派一个脱离的子进程去删**（`detached: true` + `unref()`）：
>   父进程立刻能退，子进程自己慢慢删；删不掉也无所谓，`_verify/_purge-tmp.js` 会收。
>   **「收尾干净」和「进程能退」只能选一个 —— 选能退。**
> - ⚠ 驱动现在会**把没通过的层/套件打印尾部输出**（最后 25 行，只打印不落盘）——
>   上面这几条**都是靠它 + 「收尾打时间戳」才看见的**；在那之前只有一行 `0.0s` / `TIMEOUT`。
> - ⚠⚠ **本地那 20 套也各删一次自己的 profile**（`rmSync` + `maxRetries: 8`）。按上面这个
>   ~200 ms/文件的速率，**每套的收尾本身就是几十秒的开销**。它们现在**没有**卡
>   （每套 ~285 s 能跑完），所以**本轮没动**（17 个文件、风险大于收益）——
>   真被咬到时，照上面那个「派后台子进程删」的写法改一行就行。

### jsdom 层（7 个）

| 脚本 | 覆盖 | 断言数 |
|---|---|---|
| `static_check.js` | 静态：id 唯一（**244**）· `getElementById` 字面量引用存在（**169**）· 内联 handler 都有定义（**204**）· 标签配平（HTML 骨架 5 种 + JS 生成物里的 `<details>`）· 大括号配平（script + style）· **style 块提取没错位**（先摘 script 再找 style，见下）· 若干关键 CSS 规则存在 · **`ST_`/`st` 前缀标识符都声明过（890）** | **17 项** |
| `verify_tavern.js` | 酒馆模式整体流程 | 166 |
| `verify_exclusive.js` | 原提示词 / 酒馆模式互斥 | 80 |
| `verify_regression.js` | 通用回归 | 64 |
| `verify_worldinfo.js` | 世界书扫描（激活、递归、分组、黏性冷却、装饰器、`match*`） | 157 |
| `verify_preset.js` | 提示词预设（数据模型、规范化、拼装、注入、面板） | 273 |
| `verify_steditor.js` | 角色卡编写器（草稿模型、序列化、PNG、导入导出、酒馆助手、MVU） | 522 |

> ⚠ **表里那几个括号数字是「实测快照」，不是判据。** `static_check.js` 的计数是**推导**的
> （`共 ${ids.length} 个字面量`），它**不会因为数字变了而红** —— 只会安静地打个新数字出来。
> 于是这几个数**没人对就一直错着**。**已经错过两次**：
>
> | 快照 | id | `getElementById` | handler | `ST_`/`st` 名字 |
> |---|---|---|---|---|
> | README 最初抄的 | 148 | 99 | 163 | 770 |
> | 2026-09-21 实测（第 8 轮后） | **153** | **104** | **171** | **796** |
> | 2026-09-21 实测（第 9 轮后） | **155** | **105** | **173** | **812** |
> | 2026-09-24 实测（第 21 轮后） | **244** | **169** | **204** | **890** |
>
> ⚠ 第 21 轮这一行跨度很大（+89 / +64 / +31 / +78），因为它**积了 12 轮**
> （第 10~21 轮：世界书追加 / API 全局配置 / 服务商扩充 / Vertex 两轮 / 状态栏解析与摆放 /
> 编写器首页 …）—— 中间那些轮**都没回来重取过**这几个数。
> 这恰好印证了上面那句：**「检查是推导的」不等于「文档里抄的那个数是对的」**。
>
> 第 8 轮那次，「`getElementById` 引用」**一个都没加** ⇒ 差的 5 个**全是旧漂移**。
> 第 9 轮这 4 个数的增量（+2 / +1 / +2 / +16）**都能对上本轮真正加的东西**：
> 2 个新 `id`（`st-sb-pf-ai` / `st-sb-pf-ai-btn`）、1 处新 `getElementById`、
> 2 个新内联 handler（`stSbAiDescSet` / `stSbAiPrefabRun`）、16 个新标识符。
> ⇒ **增量对得上，说明这次不是漂移，是真的加了东西。**
>
> ⚠ 这跟「写死清单的断言每次加东西都来收一次红的账」是**互补的两种病**：
> 写死会红（烦人，但看得见）；推导不红（安静，所以更坏）。
> **「检查是推导的」不等于「文档里抄的那个数是对的」** —— 加完功能要**重新取一次**这几个数。
>
> ⚠⚠ **还有一类更坏的：判据依赖「正则切在哪儿」。** 2026-09-21 这个脚本报过
> `style 块 #2 大括号配平 → depth:-1`，而那一轮**没碰 CSS**。数了输入才发现：
> 文件里 `<style` **23 次**、`</style>` 只有 **4 次** —— 多出来的全在 **JS 字符串**里
> （状态栏生成器要拼 `<style>` 出去），非贪婪正则把每个 `<style` 配到**下一个** `</style>`，
> 于是「块 #2 / #3 / #4」其实是**被切了一半的 JS 片段**，而片段没有理由括号配平。
> ⇒ 那个检查的红与绿**取决于两刀切在哪儿**，一直在通过**是运气不是证据**。
> 已修成「**先摘 `<script>` 再找 `<style>`**」并补了一道「提取本身对不对」的闸门
> （script 之外 `<style` / `</style>` 数量要相等且等于块数）⇒ `4 个 style 块` → **`1 个`**。
> **通则：任何「切块再检查」的脚本，都要配一条「切出来的东西对不对」的自检。**

运行方式：

```bash
cd "C:/Users/YanSaki/WorkBuddy AI/2026-09-17-00-10-39/_verify"
N="C:/Users/YanSaki/.workbuddy-ai/binaries/node/versions/22.22.2-3/node.exe"
"$N" run-all.js                    # 全部 8 层（含下面那个 Chrome 层）
"$N" run-all.js verify_preset.js   # 只跑指定的几层
```

**首选 `run-all.js`** —— 跟 `G:\saki\_verify\run-all.js` **同一套思路**（同名不同地，
所以两份各自独立、不互相 import）。**四件事**会让它退出码非 0：某层**没有可解析的收尾行**、
**目录里多出没分类的 `.js`**、任何失败项 > 0、**汇总行算出来是负数或分母为 0**
（`BAD-SUMMARY` —— 那是崩溃输出，不是结果；2026-09-21 加的，见上面 Chrome 层那段）。
⚠ 也**不写死期望总数**（理由同上）。
⚠ **本地那 20 套不需要这第四条**：它们的正则 `N 通过 / M 失败` 要求两边都是数字，
`-1/0 通过` 根本匹配不上 ⇒ 走的是「没有可解析的收尾行」那条硬错误。**格式不同，病也不同。**

> ⚠ 它**自己把 `NODE_PATH` 设好**（环境里已有就沿用，没有就自动指到标准位置并打印用的是哪个）。
> 这几层要 `jsdom`，忘了 export 会得到 `Cannot find module 'jsdom'` ——
> 那个错跟「断言失败」长得完全不一样，而且每次手敲很容易漏。
>
> ⚠ 这个目录的收尾格式跟 `_verify/` 那 20 套**又不一样**：这里是 `166/166 通过`
> （分母就是总数，所以能自己算出失败数），`static_check.js` 则是 `静态检查：全部通过`。
> ⚠ 以前的写法是 `… | tail -1` —— 最后一行确实打出来了，但**没有校验**：
> 崩掉的套件最后一行是一句栈信息，照样打出来，**看着不像失败**。
>
> ⚠ 反向测试在 `_reverse4.js`（注入未分类文件 / 让一层不出收尾，两道闸门都必须红）。

### 真实 Chrome 层（1 个）

`verify_tavern_visual.js` —— 用 CDP 驱动本机 Chrome（`--headless=new --remote-debugging-port`），
验证布局几何、触控尺寸、对比度、复古皮肤配色、移动端断点，并产出截图到 `../shots/`。

- 断言数：**371**（含两条「折叠 / 展开动画真的跑完了」—— 靠 `transitionend` 判定，
  ⚠ **不是** `sleep(350)`。那个固定值原来是照着 `0.22s` 配的，产品改成 `0.35s` 之后
  它正好落在边界上，量到的是**起始宽度** ⇒ 两条断言假红，而产品完全正确。
  换成 `transitionend` 之后，「过渡没跑起来」会走兜底超时**照样红** —— 反向测试验过：
  撤掉 `.st-tabs` 的 `transition`，**恰好这两条**变红，四条宽度断言仍绿）
- ⚠ **手机比例那两节（第 7 / 11 节）的「前提」在 2026-09-20 变过一次** —— 产品加了
  「手机比例下的入口菜单」之后，手机视口下 `#ai-card` 默认是 `display: none`（被收进左上角按钮），
  而**进全屏又会主动把设置 / 高级面板折起来**（`toggleAiMaximize()` 里那句「把高度让给聊天」）。
  折着的面板 `rect` 照旧是 2798 这种真实数字 —— `getBoundingClientRect()` **不受裁切影响** ——
  于是「触控尺寸 >= 32px / >= 44px」两条**假绿**，屏幕上却什么都没有。
  现在那两节走真实路径「进全屏 → 展开设置与高级面板」再量，并补了一道前提闸门
  **「酒馆面板没被折进零高度容器」**。⚠ 反向测试固化在 `_reverse-tv.js`（见 §7）。
- 跑一次约 60 s，**timeout 要放到 300 s**（跟在其他套件后面会被 120 s 掐掉）
- ⚠⚠ **2026-09-21 实测：这一层会「卡在导航」，看起来像产品坏了，其实是网络。**
  它 `Page.navigate` 之后等 `Page.loadEventFired`；而主页有一条 `@import` 拉 Google Fonts
  （3 个字族 → 24 个 `.woff2`），`load` 要等它们全部结束。当前网络下
  `fonts.googleapis.com` **一个请求就要约 4 s** ⇒ 原来的 **15 s** 不够，
  打 `等待事件超时: Page.loadEventFired`、`readyState` 停在 `interactive`（页面本身完全正常）。
  - **已修**：抽出 `NAV_LOAD_TIMEOUT = 60000`（两处导航都用它）。
    ⚠ 这是**网络**超时，不是动画超时 —— 别照动画那套（几百毫秒）配。
  - **先量网络，别先怀疑产品**：
    `curl -s -o /dev/null -w '%{time_total}\n' --max-time 12 'https://fonts.googleapis.com/css2?family=DotGothic16'`
  - **判是不是回归**：拿改动前的副本跑同一个 harness ——
    ⚠ **那六份 `saki - 副本*.html` 已于 2026-09-30 删除**，现在从 git 历史取
    （见 §1「那六份副本去哪了」）：`git show d4d7d93:'saki - 副本 (6).html' > /tmp/before.html`，
    再让 harness 指向那个文件。**目录里已经没有现成的了，别照老办法去 `ls`。**
    两边都卡 = 网络；只有新的卡 = 回归。实测**两边都卡**；修超时之前重试第三次
    **371/371 通过（95.9 s）**。
  - ⚠ **修超时之前，`run-all.js` 会把这次失败骗过去**：崩溃后的收尾行是 `-1/0 通过`，
    被 `(\d+)\s*\/\s*(\d+)\s*通过` 啃成 `1/0`（`-` 不是数字）⇒ 失败数算成 **−1**、
    **照样打「✅ 全部通过」、退出码 0**，合计印成「1261 通过 / -1 失败」。
    ⇒ 已给 runner 加第四道硬错误（`fail < 0` 或分母为 0 ⇒ `BAD-SUMMARY`），见下。
  - 本层的 **371** 是外部合计 `1 631` 的唯一来源：`1 260`（6 个 jsdom 层）+ **371** = `1 631`。

```bash
"$N" verify_tavern_visual.js 2>&1 | tail -5
```

### 编写器专项：`G:\saki\_verify\`（20 个，共 3 172 条）

> ⚠⚠ **当前状态（2026-10-29 第三十七轮）：20 套共 3 172 条。**
> 最近一次整跑报 **3 172 通过 / 0 失败**，全绿 ✓（整跑一轮 ≈ 6 分半）
> （对账：第三十六轮是 3 130 —— 本轮 `persona-verify.js` 从 366 → **408**，
>  新加的 42 条是 D3 段「四份内置模板：逐字 / 切换 / 改动隔离 / 恢复默认 / 名字占用」，
>  其余 19 套逐套数字**一条都没变**）
> ⚠ 这一轮的产物跟上一轮**不同**（`2f48c941714f…` → `7dddd8c9f98d…`）。
> ⚠⚠ **判据永远是这一条：假红必须靠「同一套单跑是绿的」证伪，别先怀疑产品。**
> ⏳ **本轮尚未推送 / 发布**：线上 `index.html` 还是第三十四轮那一版
> （**1 801 573 字节 / sha1 `01a767a87475…`**）。要发布时按 §9 走，
> 判据是**线上字节的 sha1**，不是「`git push` 绿了」。
> 上一轮（第二十九轮）就撞过两次：`sb-verify7.js` 报 4 条 `bodyW:0` 的负载红
> （单跑 **102 passed / 0 failed**），`sb-verify3.js` 更是连汇总行都没打
> （`💥 连不上 CDP`，**1.5 s** 就退，正常要 24~33 s）⇒ `run-all.js` 把它显示成 `—  [无]`。
> 这是本项目最怕的形状：**套件死掉时「0 条红」==「全绿」**。**「跑得快」本身就是信号。**
> ⚠ 那 4 条 `sb-verify7.js` 的红字是**负载相关**的：空载跑 0 红，机器忙时就红，
> 报出来是 `actual={"bodyW":0}`（真机预览那个 OOPIF **从没被布局**，帧的视口真是 0×0）。
> 真因见 `RULES.md` 六之六十与 `CHANGELOG.md` 第十九段；**产品一个字节没动**（根因未定，不乱改）。
> ⚠⚠ **还有一条已知偶发**：`smoke.js` 的 `对照组：退出复古后按钮不再是 Win98 灰`
> —— 移除 `retro-mode` 之后只 `sleep(300)` 就量颜色，机器忙时 CSS 过渡还没开始 ⇒
> 读到的仍是 `#c0c0c0`。**2026-10-03 跑反向测试 R1 时发作过一次，`--only R1` 重跑不复现**；
> 紧接的那次全量整跑里**没有**发作。⇒ 判为偶发，**没有**把它塞进任何 `red` 名单蒙混过去。
> ⚠ **手写的总数没有任何断言盯着**（六之三十六：文档里写死的数字要么改推导式、要么配断言盯着）
> ⇒ 判据只能是**跑一次 `run-all.js`、把逐套数字加一遍**，别抄这一行。

`verify_steditor.js` 覆盖了状态栏的**模型与序列化**，但界面 / 解析 / 渲染那一层要真浏览器才
验得动 —— 所以状态栏的专项套件放在 `saki.html` 旁边，都走 CDP 驱动本机 Chrome：

| 脚本 | 覆盖 | 断言数 |
|---|---|---|
| `check.js` | **静态检查**（零依赖、不开浏览器、runner 里排第一个）：内联 JS 能不能解析（`vm.Script`，等价 `node --check`，**不用先生成 `blk0.js`**）· 内联 handler 引用的函数都声明过（打印 `MISSING:`）· 重复的 `id="st-…"` 字面量 · **`ST_`/`st` 前缀标识符引用过就必须声明过**（打印 `UNDECLARED`；涂掉字符串 / 注释后扫，排除属性访问 —— **推导式，零手写清单**）· **转义闸门**（见下）· **内联游戏源码切掉闸门**（把 `ST_SHOOTER_SRC` 那段从第 1 / 2 / 4 项的文本里切掉，并打印切了多少字节 + 两套计数口径的差 —— 见 §1）· **`BUILD-SYNC`**（第三十二轮加：`saki.html` 现在是 `src/` 的产物，于是多了一种以前不存在的假绿 —— **改了 `src/` 忘了构建，20 套全都对着旧产物跑、一路绿灯**。判据是现场调 `build.js` 导出的 `assemble()` 拼一遍、跟磁盘上的产物逐字节比；⚠ **复用同一个函数，不在这里抄第二份拼装逻辑**；⚠ 没有 `src/manifest.json` 的树（只剩产物的场景）跳过） | 6 |
| `sb-verify.js` | 状态栏外观页：三栏布局、命中框、拖放排序、模板、接管状态机、数值夹紧、窄屏、复古皮肤 | 84 |
| `sb-verify2.js` | 补漏：圆点块结构、转义边界、写回幂等、刷新后接着编辑、移除 MVU 后不装死 | 62 |
| `sb-verify3.js` | **解析卡里已有的状态栏**：自往返、逐元素识别、原样保留、接管后改已有元素、还原 | 99 |
| `sb-verify4.js` | **尽可能按原样解析**：逐字节自往返、12 条自定义声明逐条核对、丢掉某一层、没有外壳的稿子 | 101 |
| `sb-verify5.js` | **按运行时规则解析**：围栏 + `<body></body>`、不合格的原稿照样解析并修好、围栏外原文往返、真机预览 iframe | 62 |
| `sb-verify6.js` | **自由摆放**：零偏移零字节、真指针拖动与实时跟手、Shift 吸附、方向键微调、归位、`left`/`top` 回读与 `static`/`absolute` 边界、挪完仍然按运行时规则解析 | 93 |
| `sb-verify7.js` | **调整大小**：零尺寸零字节、八向把手、拖边只长一个轴、西/北边位置跟着走、Shift 吸附、`Alt`+方向键、尺寸复原与归位互不干扰、`%`/`calc` 不当尺寸、画布宽 == 真机预览宽；**⚠⚠ 真机预览那两条红是「已知未决」**（第二十三轮定性）：`w:0` 有**三种**成因（刚解析没布局 / **整帧从没被布局** / 元素自己 `display:none`），判据是量 `document.body` 的 rect —— 实测整跑时是第二种（帧的视口真是 0×0，预览**一片空白**，截图确认；改写 `srcdoc` 救不回来，切走再切回选项卡才恢复）。⚠ **没有改产品**（根因未定），只在两条宽度断言**前面**各加一条前置断言把真因喊出来 —— 见 `RULES.md` 六之六十 | 102 |
| `sb-verify8.js` | **预制块**（用块库里的原子块拼好的「一整组」，点一下整组进画布）：那一区的分类 / 按钮数 / 提示语、**遍历全部预制块逐个 `build`**（类型都在块库里、没有空分组）、**`extra` 盖不掉绑到的范围**、卡里没变量时走兜底路径 + `warn` 提示、建出变量后**自动绑定且用变量自己的 `min`/`max`**、选中分组就进分组（增量判据 + 对照组）、**复数（多人好感度）三个槽各绑各的、路径互不相同**、**自己攒预制块**（存 / 插 / 同名覆盖 / 取消覆盖 / 删 / 刷新后还在 / 名字格扛得住重绘）、**插入的块 id 全唯一**、边界（空画布 / 单块超 40 KB / localStorage 坏数据逐条跳过）、窄屏（**没有 0 高的**，配「面板可见」作对照）、收尾零报错 | 113 |
| `sb-verify9.js` | **AI 生成预制块**（写一句中文，让模型拼好一组，存进「我的预制块」）：那一行的渲染 + **描述进状态、重绘后还在**（配对照组）、**没配 AI 就不发请求**（配好作对照）、提示词里 9 种块类型一个不少 + **喂了卡里真实的变量路径与范围**（卡里没变量时走兜底话术）、解析容错（围栏 / 寒暄 / 裸数组 / 缺 `blocks` / 全是空块 / 非 JSON / 怪 type / 垃圾数值）、**清洗**（`offX/offY/w/h` + `extra` 四兄弟 + `clsMap/clsOwn` 一律归零，配 9 条「合法外观字段留住了」作对照，递归到子块）、**封顶**（40→24 且顺序不乱；深 5 层摊到 3 且**块一块没少**）、落盘（存 / 刷新后还在 / **同名加编号不覆盖** / 存满拒收）、绑定统计（`1/2` · `0/2` · 一组里没有 `path` 时不提 `N/N`）、失败路径（网络 / 401 / 非 JSON / 空 `blocks`，且失败后还能再生成一次）、收尾零报错 | 123 |
| `game-verify.js` | **小游戏「复古线框战机」**（把整份 `retro_vector_space_shooter` 内联进主页、在弹窗里玩）：**内联的那份跟源文件逐字节一致**（转义写错**不报错**，只会让游戏里某个正则 / 标签悄悄失效 —— 只有逐字节比对抓得住）、菜单第 4 项走**真按钮的 `onclick`** 能打开、iframe 里的游戏真的起来了（文档解析完 / 选机页可见 / **战机卡数 == 源码里的 `SHIP_PRESETS.length`**，推导式）、**焦点真的进了 iframe**（前提断言「页面本身聚焦」+ 真发一个 keydown 看它落到谁那儿 + **父页面没收到**作对照）、点战机卡真的能开局且**时长在涨**（不是静止画面）、**三条卸载路径**（返回菜单 / 切到别的游戏 / 关弹窗）都要把 iframe 摘掉 —— 那个游戏的 `gameLoop` 在非 PLAYING 态**照样 requeue**，所以「藏起来」和「摘掉」在画面上**一模一样**，摘完还要证 **rAF 真的停了**、宽卡片只对战机生效（拿同一个视口量普通小游戏的卡宽作对照）、三个老游戏一条没坏、收尾零报错 | 87 |
| `st-ai.js` | **编写器的 AI 调用**：配置两种来源（**跟随的是 `apiGlobal`，不是【ai对话】** —— 两边**故意设成不同的值**才分辨得出读的是哪一份）、双协议请求形状、四种模型列表形状、两套 SSE 拼接、JSON 抠取边界、批量扩写 / **单条改写** / 开场白落卡、**「第一段」与提示词结构预览**、Key 不进卡、失败路径；**空列表要拒绝**（第二十一轮修：⚠⚠ 这条原来断言的是 `/没返回任何模型/` —— **旧文案**。产品在第十四段把 `stAiFetchModels` 拆出 `stAiFetchModelsOnce` 时顺手把报错改成了「返回里没有模型（字段名对不上？）」，**断言没跟着改** ⇒ 套件一直红、红到第二十一轮整跑才被翻出来。⚠ 旧串在产品里**只剩一处注释**，所以 `grep` 产品会骗人 —— 只能靠「跑一遍看它红」；⚠ 现在拆成两条：① **拒绝**（不静默返回空数组）② 报的错说的是「**没有模型**」这件事。判据故意**不写死整句**，否则下次纯文案微调又要来改，那种「永远在报的检查」最后会被无视） | 344 |
| `apig-verify.js` | **API 全局配置**（第十七轮加：主页【🔌 API 全局配置】弹窗 + 三处「跟随」的指向）：按钮在**小游戏按钮上方**（认 id + `compareDocumentPosition`，不靠 `indexOf` 的下标）、**走真按钮**开弹窗 + **命中测试**（屏幕正中点到弹窗自己）、弹窗字段齐全、填值 → 点**真保存按钮** ⇒ 内存 / `apiGlobalCfg` / 刷新往返都对、**全局配置里不该有 `systemPrompt`**（那不是 API 配置）；**一次性迁移**（老 `aiChatConfig` ⇒ 全局 + `own` 都播种、`followGlobal` 默认 `true`、生效值 == 老配置 ⇒ 外观不变、**已经落盘所以不会二次播种**）+ **二次载入不许把用户改过的全局值盖回去**；【ai对话】的来源开关（跟随时那批 API 控件是**真 `disabled`**（6 个全查）+ 第一段也锁 + 给了「打开全局配置」的出口、切独立 ⇒ 解锁、独立模式下改 Key **走真保存按钮** ⇒ `own` 记下而 `apiGlobal` **一点没动**、切回跟随 ⇒ 生效值回到全局**而 `own` 还留着**、**跟随模式下改系统提示词也不许冲掉 `own`**）；**编写器跟随的是全局**（⚠⚠ 套件里把「对话那套」**故意改成第三组值**，再断言编写器读到的仍是全局 —— 两边写一样的话这条断言等于没写）；**「第一段」两边都从全局取**（⚠ 这句说的是**两边都在跟随模式**时：【ai对话】切到独立之后，**编写器仍在跟随模式**、照样读全局 —— 两者各有各的 `follow` / `own` 开关，**对话切独立不会把编写器拖走**；编写器自己的独立模式取 `stAi.firstSeg`）；**空响应要说得出原因**（第十九轮加：⚠⚠ 这条打的是**接线**不是函数返回值 —— 桩返回一个空响应，走**真请求路径**看 `nonStreamChat` / `stAiChat` 会不会把 `promptFeedback.blockReason` / `content_filter` 抛出来；⚠ **两份实现各测一遍**（【ai对话】一份、编写器一份），只改一处会被抓到；⚠ 配对照组「`finishReason = STOP` 的真空白不算错」—— 没有它的话「见空就抛」也能把上面几条骗绿；⚠ 协议要和桩的**响应形状**配套，喂 OpenAI 形状却把协议设成 gemini 是**测试自己搭错了对象**）；弹窗失败路径（测试连接的网络不通 / 401、获取模型**去重**、三种返回形状、剥 `models/` 前缀、空列表要报错）；**复古皮肤**（先取非复古对照组：不是 Win98 灰、有圆角 ⇒ 加 `retro-mode` 后按钮 / 卡片变 `#c0c0c0`、圆角归零、说明块变白 ⇒ 退出后复原；⚠ 第十九轮把 **SA 掩码条**与**验证结果区**也纳进来 —— 新组件忘了补复古覆盖就会出现「白底黑框的页面里插了一块浅绿毛玻璃」，而那两条是**先把控件显出来再量**的，不是量一个 `display:none` 里的东西）；**【ai对话】的模型框能手输**（INPUT + datalist、手输一个候选里没有的名字也能存进 `own`）+ **独立模式 + Vertex 时那句交代要出现**（跟随时收起）+ **保存不许把 Vertex 四格打回默认**（`getAiConfigFromInputs` 漏带 = 画面上看不出来）；**完整模式下 API Key 那一格必须真的藏住**（第二十轮加：⚠⚠ 这一条是**用户报的 bug** 的回归测试 —— `keyF.hidden = true` 一直在设，但 `#apig-key-field` 是 `.ai-field`，而 `.ai-field { display: flex }` **盖掉了 `hidden` 自带的 `display: none`** ⇒ 属性设对了、**画面上照样看得见**；所以断言读 **computed `display`** 而不是读 `hidden` 属性，配「快速模式 ⇒ 真的显示」作对照；⚠ 同类：`.apig-vertex-box` / `.apig-sa-masked` / `.apig-verify-out` 也都写了 `[hidden]` 兜底，第二十轮把这三条**收敛成一条全局** `[hidden] { display: none !important; }`）；**「获取模型列表」不许要求先有模型名**（第二十轮加：⚠⚠ 也是用户报的 bug —— `apigReadyCheck` 的 Vertex 分支要求 `model` 非空，而 `apigFetchModels` 调它时**没带 `needModel:false`** ⇒ Vertex 下必须先手打一个模型名才能点「获取」，把「获取」这个功能本身废掉了；断言「模型名空着 + 快速模式 Key 齐 ⇒ `apigReadyCheck(cfg, {needModel:false})` 通过」+ 对照组「要模型时照样拦」+ **走真按钮**点一下确认它真的发出请求（不是只测那个函数）+ 列不出来时**退回内置候选且把失败原因说出来**）；**完整模式下切走服务商，Key 那一格必须回来**（第二十六轮加：⚠⚠ 也是用户报的 bug —— `keyF.hidden` 的判据原来只有 `(mode === 'sa')`，**没看「是不是真的是 Vertex」**；而 `authMode` 是**全局那一个下拉**、切服务商时**不会重置** ⇒ 「Vertex 完整模式 → 切到 OpenAI」之后 Key 那一格**再也不出现**，`apigReadyCheck` 却还拦着「请先填写 API Key」⇒ **用户被锁在门外**。⚠⚠ 这一条最值钱的地方是**它为什么躲过了一路全绿**：G3 段里**早就有一条**「（对照）非 Vertex：API Key 那一格显示」，看着正好覆盖这个场景 —— 但它的前置是**先切回 `'key'` 再切服务商**，而用户是**在 `'sa'` 状态下直接切走**的 ⇒ **前置状态不同** ⇒ 它一路绿着放走了 bug（六之二十六：对照组必须真的不同；那一段的注释原来还写着「逻辑一直是对的」，**那句话本身就是一条过时断言**，已一并改掉）。⚠ 同一轮里还有一条「对照②：非 Vertex + 残留 `authMode=sa` ⇒ Key 显示」看着也对，但它盯的是**【ai对话】面板**（`ai-key-field`），不是全局面板（`apig-key-field`）—— 「同一个坑只修踩过的那一处 = 把坑留给隔壁」。⚠ 【ai对话】那一份（`syncAiVertexHint()`）**本来就是对的**（它一直带 `stAiIsVertex`）。新断言：**完整模式下切走**（全程不碰 authMode）⇒ Key 必须回来 + 把「authMode 仍停在 sa」本身也断言掉（否则前置不成立、这条测不到东西）+ **成对断言「可见 ⇔ 被要求」**（只测「可见」的话，一个「藏起来又照样要你填」的实现也能绿）+ Vertex 完整模式**真的**不要求 Key（「忽略」那一半）+ **自定义 + `aiplatform` 域名**时那一格**也**藏起来（判据看 baseUrl，不只下拉框）；⚠ `apigReadyCheck` 的判据也一并从「只看下拉框」收归 `stAiIsVertex()` —— **只改显隐不改它，就会做出「格子藏起来了、却还要求你填」，换个入口原样重现同一个锁死**；收尾零报错 | 182 |
| `vertex-verify.js` | **服务商大扩充 + Vertex AI + 手输模型名**（第十八轮加）：**服务商表**（37 项、`ST_AI_PROVIDERS === AI_PROVIDERS` **同一张表**、分组顺序、`custom` 必须在末位（`stAiProviderOf` 的兜底）、**只有 `custom` 允许不写死 `proto`**（它是「按 URL 猜」）+ 对照「`proto` 这个**键**每项都得有」）；**协议判定**（⚠⚠ 一定要打在 **resolver `stAiProtoOf`** 上，不能只打 `stAiGuessProto` —— 「猜」和「决议」是两步，第十八轮的真 bug 就藏在缝里：预设表给 `custom` 写了 `proto:'openai'` ⇒ resolver 整条跳过 URL ⇒ 粘 Anthropic 域名也按 OpenAI 形状发，而只测「猜」的断言**照样全绿**；另配「空 Base URL」三条，其中只有 `gemini-native` 是真的「只有表能答」—— 另两个名字本身就是关键词、猜也猜得对）；**半成品 cfg 兜底**（`stAiEnsureProto`：全局面板 `apigGather()` 给的对象**没有 `proto`** ⇒ 少了这步 gemini/vertex 会按 openai 发出去）；**gemini URL 三条路**（AI Studio 原生 / Vertex 快速模式**不带** `projects/` / 完整模式带 `projects/{p}/locations/{l}`、`location=global` 时端点**不带地区前缀**、流式必须 `alt=sse`、列模型两条路）；**请求体**（system 抽进 `systemInstruction`、`assistant → model`、contents **非空**且**首条必须是 user**、`generationConfig`）；**Service Account**（坏 JSON / 缺字段 / 完整 JSON 解析、`token_uri` 兜底、**假私钥必须抛错而且要说清是「私钥」读不出来** —— 只查「抛没抛」的话，把 `importKey` 的错误吞掉、后面 `subtle.sign(key=null)` 照样抛，用户看到的是「parameter 2 is not of type CryptoKey」这句天书）；**弹窗 UI**（非 Vertex 时那几格 `hidden` 且 computed `display` 真的是 `none`（`display:flex` 会盖掉 `hidden` 自带的 `none`）、切 Vertex ⇒ 显示、默认快速模式、Base URL 自动填、快速 / 完整两种模式各自的显隐、**模型是 INPUT + datalist 能手输**、服务商下拉有分组）；**`apigReadyCheck` 两种模式各自的必填项**（快速要 Key、完整要 SA JSON + project、都要模型名；⚠⚠ 第十九轮修：**项目 ID 不再要求手填** —— 从 SA JSON 的 `project_id` 派生（酒馆的 `getProjectIdFromServiceAccount()`），两处都没有才拦，而且**要明说是缺项目** —— 否则拼出 `/v1/projects//locations/…` 拿个 404 回来，报错里看不出是「少了项目」）；**`stAiReady` 的 Vertex 分支**（⚠⚠ 第十九轮**补的覆盖缺口**：全局面板那份 `apigReadyCheck` 被测了，编写器 /【ai对话】用的 `stAiReady` **一条断言都没有** —— 而这一轮最硬的 bug 恰好在它里面：完整模式 `apiKey` **本来就是空的**（鉴权走 SA 换的 token），通用那条「没填 Key」检查会把它拦下 ⇒ **完整模式永远跑不起来**，而 105 条全绿的套件里**完全隐身**）；**`safetySettings`**（⚠ 不发它 Gemini 就按**默认策略**拦、角色扮演很容易撞上，而表现是 `candidates` 根本不存在 ⇒ 前端拿到空串、看着像「AI 没说话」；AI Studio 5 条 + Vertex 另 5 条（含 `JAILBREAK`）、阈值全是 `OFF`（照抄酒馆，不是 `BLOCK_NONE`）；⚠ 取元素一律 `(x || [])` —— 注入把整个字段删掉时 `undefined.every` 会抛、套件当场炸掉连汇总行都没有，反向测试那一针就白跑了）；**`stAiWhyEmpty` 的分派**（三种协议字段名不同：gemini `promptFeedback.blockReason` / `finishReason`、anthropic `stop_reason`、openai `finish_reason`；⚠ 配对照「正常 STOP 不算错」）；**SA JSON 掩码态**（存过之后只显示「存的是哪一份」（`client_email · project_id`）、textarea `hidden`；⚠⚠ 掩码态下 `apigGather()` **必须仍拿得到那份 JSON** —— 掩码只是藏起来、value 一直留着，改成「掩码时清空」的话用户打开面板看一眼再点保存密钥就**静默**没了）；**「验证 JSON」分步**（① JSON 语法 → ② 必填字段 → ③ 私钥导入 WebCrypto → ④ 签 JWT（**前四步纯本地、不发一个网络请求**）→ ⑤ 换 access token → ⑥ 列模型；⚠ 每步失败都要说清是哪一步，尤其要把「被 CORS 挡了」和「凭证不对」分开；套件用假私钥验证它**停在 ③ 且不说 ⑤**，证明它没乱发请求）；**主页【ai对话】也走共用协议层**（`aiEffectiveCfg` 认出 gemini）；**README 里「服务商表（N 项」跟表里实际条数必须相等**（这句数字没人管，本轮就漂过：写 38、实际 37）；**列模型是「一串候选」而不是一条 URL**（第二十轮加：⚠⚠ 也是用户报的 bug —— 原来只有一条 `…/v1/projects/{p}/locations/{l}/publishers/google/models`，而 **v1 那条资源根本没有 `list` 方法**（只有 computeTokens / countTokens / embedContent / generateContent / predict / rawPredict / stream*）⇒ 注定 404；`publishers.models.list` 在 **v1beta1**。现在按顺序试：① `v1beta1/publishers/google/models`（**不需要 project**，也是唯一确认有 `list` 的）→ ② `v1beta1/projects/{p}/locations/{l}/publishers/google/models` → ③ `v1/…`（老形状兜底），断言三条的顺序与形状 + 「前两条都是 v1beta1」）；**`stAiModelIds` 要认 `publisherModels` 字段**（第二十轮加：⚠ 就算 URL 修对了，解析层不认这个字段也会得到**空列表** ⇒ 报「这个接口没返回任何模型」，看着像 URL 错、其实是解析错 —— 与 `data` / `models` / 裸数组三种形状并列测）；收尾零报错 | 147 |
| `persona-verify.js` | **人设生成器**（写一句设定 / 要求，AI 按一份模板逐项填好，生成一整份人设）：选项卡在不在 + **紧跟在 `code` 后面**（配一条反向对照：它**不再**挨着「角色描述」）+ **走真按钮**能切过去、面板元素齐全（含**反向对照**：还没生成时结果框与写入 / 追加 / 复制三个按钮**不该在**，空态要说话）、**默认模板逐字**等于用户给的那份（测试里**独立写一遍**，不引用产品常量 —— 拿常量比自己永远相等）+ **项数用另一套写法独立算一遍**（模板里半角 / 全角冒号**混着用**：全角那 9 项要认、`- 风格：` 要认成「风格」而不是「- 风格」、三个重复子项只算一项）、模板可改且**存进 localStorage**、**刷新还在**、**清空 = 回到默认模板（而且是删键不是存空串）**、超长截断、「恢复默认模板」按钮、**面板参数活在状态里**（走**真实 `oninput` 路径** + 重绘之后还在）、提示词里带上**用户原文 + 模板全文 + 这张卡现在的名字**、未配 AI 就不发请求、围栏清洗（**没包围栏的原样留着**作对照，洗多了会吃掉真正的第一行而看不出来）、**「模板 N 项里对上了 M 项」**（漏项 → `warn` 且说出漏了几项，全中 → `ok`）、**写入 / 追加**（空描述直接写、非空描述**必须弹 confirm**，答「不要」卡一点不动 / 答「要」才整个替换、追加不弹窗、描述是纯空白时追加不留空行、没有结果时只给提示不动卡）、复制、**忙态扛得过重绘**（重绘之后按钮还是「⏳ 生成中…」）、失败路径（网络不通 / 401 / 空回复 / 模型回寒暄），收尾零报错；**「模板」默认折叠**（收起时量**外层网格容器**自己 + 做**命中测试**，展开时把同样两样再量一遍 —— ⚠ 因为 `grid-template-rows: 0fr` 的**裁切不影响 `getBoundingClientRect()`**，里面 textarea 的 rect 照样满高，**拿 rect 当判据的话收起 / 展开量出来一模一样**，这条也留成对照断言记着）、**配置行排在模板折叠块下面**（对照组盯的是「两个节点都在顺序表里找到了」，防 `indexOf` 找不到时返回 `-1` 让主断言**天然成立**）、折叠态**从状态渲染**（重绘之后还在，不是只活在 DOM 上）、**生成器的「工作状态」贴在「✨ 生成人设」按钮上方**（第十三轮加：DOM 顺序上排在前 + 默认没字且 `display:none` + `scope='persona'` 时进页内格而**常驻条同时留空**（一条消息只出现一处，两边都写用户会看到两遍）+ 切走 ⇒ 退回常驻条**消息不丢** + 切回 ⇒ 又接住；⚠ 同样配「两个节点都在顺序表里」作对照防 `indexOf` 返回 `-1`）+ **生成结果追加到世界书**（第十四轮加，第十五轮改取名来源：结果区多一个「📖 追加到世界书」，**走真按钮**点一下 ⇒ 卡里的 `bookEntries` 真的多一条、`content` 就是生成结果、默认启用，而 `comment` / `keys` **都取生成结果里「姓名:」后面的字符**；⚠⚠ 套件里**故意**让「姓名:」（艾莉丝）跟卡名（夜乃）**不同** —— 一样的话「取的是 `姓名:`」和「取的是卡名」读出来是同一个字符串、断言根本分不出从哪儿取的；取值函数本身另测半角 / 全角 / 行首装饰 / 整行加粗 / **CRLF**（JS 的 `.` 不匹配 `\r`，不归一化会整行匹配不上）/ 取不到那三种；还有**切到世界书页真的多渲染一条**（不能只活在状态里）；配对照：**原有条目一条都不许动**（备注 / 正文 / 关键词）、**没有结果时点它条目数不变**、**加了新按钮不许挤掉老的那三个**、**没有「姓名:」时回落卡名且提示说明「用的是卡名」**、**两边都没有 ⇒ `keys` 为空 + 备注回落成「人设」+ 提示是 `warn`**）+ **「要不要拿卡名当人物姓名」的勾选框**（第十四轮加：默认勾上 ⇒ 提示词里有「这张卡现在的名字」；**走真勾选框**点掉 ⇒ 状态跟着关、提示词里不再有卡名、重绘之后仍然是关的、**真实请求**里也不带卡名（直接调 `stPersonaUserPrompt` 只证明那个函数写得对，证明不了请求真的走了它）；配对照：关掉的只是**名字**，用户的要求与模板照样在）+ **四个按钮的反馈 +「已经添加过了」三选一弹窗**（第十六轮加：四条提示都带人物名（取「姓名:」、取不到回落卡名；两处都没有就**整段省掉**、不印空引号）；**走真按钮**连点两次 ⇒ 第二次弹三选一，标题写「「艾莉丝」已经添加过了，请选择」；⚠ 弹窗期间**条数 / 备注一样都不许动**（「问」不等于「写」）+ **命中测试**（屏幕正中必须点到弹窗自己 —— ⚠ 量 rect 是量不出「被别的层盖住」的）；**取消** ⇒ 什么都不做（条数不变、原条目正文不动、记账也不动 ⇒ 再点还问）；**追加为新条目** ⇒ 条数 +1、id 与原来那条不同；**覆盖** ⇒ **条数不变、所有 id 都不变、原位改写**，配对照：用户在世界书页改过的启用 / 正则开关**不许被抹掉**；**重新生成一份人设 ⇒ 记账清零**，于是「第一次点直接追加、第二次点才问」；**记账里那条被删了** ⇒ 当新条目处理、而且提示要**说出来**）+ **参考素材 / 世界书**（第三十轮加：面板多一个折叠块「参考素材（世界书）」，两路来源 —— **本卡世界书**多选、**额外导入一本**（只喂这一次生成、**一个字都不进卡**）。断言：折叠块默认收起 / 收起时就报「未选」/ 勾一条 ⇒ 状态里是 **`card:` 前缀键**且折叠头计数跟着变（**不重绘也要变**）/ **勾中的正文进了提示词**（配对照：**另一条真实正文不在**里面 —— 只断言「进去了」的话，「把整本全塞进去」的实现照样全绿）/ 空正文算进 `dropped` 且**点名「正文为空」**、降成 `warn` / **「已选 N 条」只数能喂进去的**（删掉已勾的条目之后不许还报 3 条）/ 导入走**真 `<input>` + `DataTransfer`**（不是直接调函数）⇒ 进会话状态、**⚠ 卡内世界书一条都没多**、`imp:` 前缀键、**移除时连带清掉 `imp:` 勾选**、非世界书报错且**不留半截状态**、新建卡清空）+ **模板库**（第三十六轮加：面板里「模板」折叠块多了下拉 + 名字框 + 另存为 / 改名 / 删除。断言：**另存为**之后库里多一份、选中的是新的、正文就是存之前框里的、**真的落盘**（按存储布局**独立再算一遍**，不调产品函数）、下拉选项与选中项都对得上；**切换**拿**两份内容不同**的模板做对照（切回内置 ⇒ 正文换成内置那份、再切回自定义 ⇒ 换回来 —— ⚠ 只断言「名字变了」的话，切换没生效也照样绿，R16 就是这么证明的）；**改名**只动名字不动正文；**重名被拒绝**（提示含「已经有一份叫」+ `warn` + 数目不变）；**内置那份删不掉、改不了名**（按钮不渲染 + 直接调函数只给一句解释）；**删除要弹 `confirm`**，答「不要」什么都不动 / 答「要」才少一份并回到内置；**刷新之后**选中的还是那份；**老版本迁移**：把存储改成旧形状（只剩 `stPersonaTpl`）→ 刷新 → 内容一字不差、叫「我的模板」、**被选中**、老键还在、**只迁移一次**（⚠ 要**把内存清空再读**才证得了，不清的话读的是同一个数组引用）；收尾把存储收拾回「四份内置 + 都没改过」，后面几段都指望这个前提）+ **四份内置模板**（第三十七轮加 D3 段：内置从一份变四份 —— `默认模板` / `精简人设` / `fate人设` / `另一个模板`。断言：**id / 名字 / 顺序**都对（⚠ 第一份 id 还是裸 `builtin`，老用户的选点不能失效）、**四份正文逐字** —— 每份都量**字符数 / 行数 / 行尾空格行数 / 首行 / 有没有混进 `\r`**（⚠⚠ 少了「行尾空格行数」这一样，「手抄漏了空格」在其余几样上**完全看不出来**，而用户给的三份 .txt 里 `fate人设` 有 66 行、`另一个模板` 有 22 行带行尾空格）、**四份两两不同**（抄成同一份的话这里会红）、**切换**（切到 fate人设 ⇒ 正文跟着换，配「确实不是默认那份」作对照）、**改一份只脏那一份**（覆盖表里只多一个键；`精简人设` 仍是 112 字符、`默认模板` 仍是出厂正文 —— 覆盖表写成「整表替换」时这两条会红）、**「恢复默认」只清当前那份**（先改两份 ⇒ 恢复 `精简人设` ⇒ `fate人设` 的改动还在）、**内置的名字不许被自定义占用**（用「精简人设」另存 ⇒ 被拒 + `warn` + 数目不变）、**切到不存在的 id 回落 `builtin`**）| 408 |
| `st-code.js` | **Code（Agent）页**：工具调用协议（**三套**：OpenAI 兼容 / Anthropic / Gemini·Vertex）、19 个内置工具 + **工具型 skill 注册成工具**的行为与边界、**工具型 skill 的权限白名单**（三层能力、`fetch_url` 永远不给、次数上限、没给 `value` 不许当空串写）、**`fetch_url` 的地址闸门**、Agent 循环与消息序列、skill 四条导入路径（目录 / 选文件 / **从链接** / **拖拽**）+ **触发词自动注入正文**、**`set_tasks` 任务清单**、**项目记忆与 `remember`**、**`read_doc` / `write_doc` 的状态栏与 MVU 往返**、**`read_regex` / `write_regex` / `read_th` / `write_th` 按条目改 + MVU 自己的东西挡住**、**截断标记闸门与 `read_doc` 分段读**、**skill 落盘（IndexedDB + 降级 + 迁移）**、**工具型 skill 的沙盒**（摸不到卡 / 写不了 localStorage / 上不了网 / 超时掐得掉）、**skill 自报进度**（单向通道、没申请就被丢、节流 + 次数上限、返回后收走）、会话历史落盘、窄屏单栏切换、**「第一段」开关**（默认不带 / 打开后必须排在最前 / 空值不发 / 落盘往返）、JSON 只读不写、**记忆输入框写超了当场看得见**（`maxlength` + 计数器变红 + 折叠摘要带字数 —— 不静默丢字）、**Gemini / Vertex 协议下的工具调用真的往返一轮**（打 `:generateContent` + `functionDeclarations` + `toolConfig AUTO`、第二轮把 `functionResponse` 连**模型给的 id** 一起发回去、**原始 parts 原样带上所以 `thoughtSignature` 没丢**、SA 模式的 `needsToken` 会补成 `Authorization`；对照 = 不调工具时只发一次就收尾）（第二十四轮补：**窄屏弹层不许出界** —— 用手机宽度 360 逐个打开工具条上那四个折叠菜单，量 `getBoundingClientRect()` 的左 / 右边缘必须落在 `[0, innerWidth]` 里，并配「桌面下弹层仍贴着按钮右边缘」作对照；⚠ 选择器要用**直接子代** `>`，技能弹层里还嵌着一个没有弹层的 `details`（🧰 工具型 skill 长什么样），用后代选择器会数出 5 个、下标整体错位） | 759 |
| `home-verify.js` | **编写器「首页」选项卡**（第二十一轮加：概览 / 新建 / 导入 / 从别处搬条目）：选项卡**排在最前** + **默认落点**就是它 + **走真按钮**切走再切回；面板元素齐全（含**反向对照**：还没选文件时勾选清单**不该在**）；**概览数字跟着真实数据走**（改卡名 ⇒ 正文字段 `0/8 → 1/8`、加条目 ⇒ 世界书 `0 → 2` 条，**每条都配「真的变了」的对照** —— 少了它「数字写死了」也能全绿）；**两种来源形状都要认**（角色卡 V2 的 `data.character_book` + 独立世界书的 `entries` 是**对象**而非数组）+ 没有 `entries` 时归空且给得出话；导入是**追加**不是替换（原有条目一条不少、内容不变、id 不换）+ **不与来源共享对象**（⚠⚠ 这条**必须先抓住来源对象的引用再导入**（`window.__srcRef`）—— 原来写成「导入后重新 feed 一次再读 `extractSrc.entries[0]`」，而 `parseWorldBook` 会 parse 出**全新对象**，比的是两个不同对象 ⇒ **永真断言**，反向测试 R5 抓出来的）+ 导入后清场；勾选真的管用（全不选 ⇒ 按钮 `disabled` 且一条不进、只勾一条 ⇒ 只进一条）；⚠⚠ **模式不残留**（模拟「点了提取条目又在文件框点取消」—— `change` 根本不触发，模式靠下一次 `stImportPick()` 覆盖掉；另配 `mode=card` 端到端喂卡，确认走的是「换整张卡」而不是弹条目清单）；**首页内容模块化**（第二十一轮同日加：首页不再是「一长条拼起来的字符串」，而是 `ST_HOME_MODULES` 注册表驱动的四个独立模块 —— 断言**顺序按注册表**、**没头像时头像模块整个不渲染**（配「有头像时它出现且排最前」作正反一对）、每个模块都有头 / 箭头 / 内边距层、默认**全部展开**；折叠**走真实点击**，判据是 **computed `grid-template-rows` + 命中测试**（⚠ 收起后 rect 量不出内容，只能问「那个点现在是谁的」）；**收起状态扛得过 `stRerender()`**（状态挂 DOM 上的话会自己弹开）**而且走 `stLoadDraft()` 读得回来**（只读一眼 localStorage 不算数）；⚠ 拆完还要盯住两个老钩子 —— `.st-kv` 还在、整个首页的 `.st-actions` 按钮**合计仍是 4**（外面 `verify_steditor.js` 的 D1c 正是数它）） | 78 |
| `book-verify.js` | **世界书条目的关键词标签控件**（第二十三轮加：`keys` / `secondary_keys` 在界面上是「社交软件那种标签」——一个词一个圆角矩形、回车落一个、点 `×` 删一个）：圆角矩形量的是 **computed `border-radius`**（不是「有没有 `.st-tag` 这个类」）+ 边框 + 底色 + 宽高都 > 0；输入框必须**没有**自己的边框 / 底色 / 圆角（⚠ 这条盯的是**选择器特异性**：`.st-field input` 是 0,1,1，光写 `.st-tags-in`（0,1,0）压不住，会得到一个白底方框塞在圆角框里）；**回车落一个词** + **落词之后输入框还是同一个节点**（不整块重画 ⇒ 光标不会飞）+ **普通字母不落词**（对照）+ 摘要跟着更新；**点 `×` 删的是指定的那一个**（配「另外两个还在」「被删的真没了」两条对照）+ 删到空 + 空态提示语回来；**keys 与 secondaryKeys 用两个不同的词**做对照（两边填同一个词的话，「keys 没被改到」会在「控件接错 path」时照样绿）+ 两个框的 `data-path` 必须不同；**分隔规则**（半角 / 全角逗号照切；⚠⚠ 换行**不能**靠「设 value 再回车」测 —— `<input type=text>` 的 value 会被浏览器按 HTML 规范抹掉 `\r\n`，所以**旧版那句「一行一个」从来没成立过**，多行只能从**粘贴**进来 ⇒ 真 `paste` 事件 + `defaultPrevented` 判「有没有接管」；对照：单个普通词不接管；另配 `stSplitList` 单测）+ 重复词不加（对照：换个新词就得加）+ 空回车不加空词；**中文输入法组字中的回车不落词**（`isComposing`）+「退出组字后回车就落了」正向对照；**空框退格删最后一个** + 「框里有字时不删标签」对照 + 空列表上不炸；**retro-mode 方角**（现代模式圆角作前提 + 摘掉后圆角回来）；**草稿往返**（序列化出来的 raw 里真的有那两个词 + 走 `stLoadDraft` 读回来 + 展开后画面上也是各一个标签）；**世界书多选管理**（第二十四轮加：每条摘要前一个勾选框 + 上面一条批量栏 —— 勾选框在 `<summary>` 里，⚠⚠ **点它不能把条目摊开**（靠 `stopPropagation`，配「点 summary 本身会开合」作对照）；**定向重画**（勾完节点身份不变，不是整页重画 ⇒ 不顶掉正在编辑的输入框）；全选 / 反选 / **半选态 `indeterminate`**（⚠ 它没有 HTML 属性，只能在渲染后补，所以专门有断言盯着）；**批量启停 / 常驻**一律配「只动选中的，没选的那条一点没动」的对照（少了它，「批量」写成「全部」也会全绿）；**批量删除**问不问（`confirm` 拦下来数问话次数）+ 答不要就不删 + ⚠ **删不连续的两条**（从前往后删会下标错位）+ 单条删除不留死 id；**导出为世界书**：⚠⚠ `entries` 必须是**以 uid 为键的对象**（从 ST `world-info.js` 源码核出来的 —— 那边到处是 `data.entries[uid]`）+ 字段名是 ST 世界书那套（`key`/`keysecondary`/`uid`/`disable`）+ `position` 是**数字**（卡内那份才是字符串）+ **往返**（把导出的 JSON 喂回自己的 `parseWorldBook`，备注 / 关键词 / 次关键词一字不差，并配「第 2 条带的是它自己的词」防接错条目）+ 文件名（部分导出带「选中 N 条」，全选不带）；新建卡后选中清空；retro 下方角；**搜索与筛选**（第三十一轮加：条目上方一条筛选栏 = 搜索框 + 四个下拉（状态 / 常驻 / 关键词 / 位置）+ 重置 —— ⚠⚠ **筛掉的卡片只是加 `.st-entry-hide`，DOM 里四条都还在、`bookEntries` 顺序也不变**（卡片按 index 寻址，重排会让「复制 / 上移 / 删除」作用到另一条上且不报错），所以同时断言「`#st-panes .st-entry` 仍是 4 个」「数组长度 4」「备注顺序没变」；⚠ **class 只是标记，真藏没藏起来看 computed `display === 'none'`**，配「命中的那条不是 none」作对照；搜索扫**备注 / 关键词 / 正文**（各配一条只在其中一处出现的用例）+ **大小写不敏感**（正文写 `Alpha`，搜 `alpha` / `ALPHA` 都命中）；四个下拉各自生效；**搜索与筛选是「且」**（配「只留搜索」「只留筛选」两条对照，否则任一路被忽略都能绿）；**重置**要把控件自己的值也退回去（搜索框空 + 四个 `<select>` 回 `all` + 自己变回禁用）；**筛成空集**时专门的空态出现并写明「共 4 条被筛掉」，配「『还没有条目』那个空态不该冒出来」作对照；⚠⚠ **筛选下「全选 / 反选」只动看得见的**（否则一次批量删除会删掉用户没见过的条目）+ 计数补「（命中 K 条，另有 J 条已选被筛掉）」；草稿里既没有 `bookFind` 也没有 `bookSel`（都是会话级）；`bookFind` 字段缺失时回落默认（老草稿不炸）；新建卡清筛选；retro 下筛选栏方角 / 纯白底 / 黑字） | 185 |
| `sb-keep-compare.js` | **渲染级证据**：原稿 vs 产物逐元素比对计算样式 + 500×1100 区域 PNG 逐字节 | 32 |
| `smoke.js` | 全应用冒烟：16 个选项卡、装 MVU → 建变量 → 套模板 → 写进正则一条龙、**两处「展开键」**（全屏浮层顶栏 `≡ 选项卡` + **主页卡片的箭头**：箭头存在 / 有 transform 过渡 / 与参照物同时长 / 折叠态转 180° / 重画后仍在 + 两个展开态对照组）、**手机比例下的入口菜单**（切到 390×844 视口：两卡收起 + 时钟/日历作对照仍绿 / 点按钮展开 / 点「AI 对话」直接全屏 / **全屏时没被 `display:none` 压掉** / 切回桌面三件事复原）、**手机菜单的复古皮肤**（三个非复古对照组：按钮不是 Win98 灰 / 有圆角 / 菜单项不透明 → 加 `retro-mode` 后：按钮 `#c0c0c0` + 圆角归零 + 凸起立体边框、卡名标签 Win98 灰 + 凹陷边框、菜单框 Win98 灰 + 凸起、菜单项自己不带底色 + 圆角归零 → 鼠标移上去是海军蓝底白字 → 移开恢复 → 退出复古后按钮复原）、**「正在编哪张卡」标注**（跟编写器卡片的「当前草稿」是同一份数据：改 `card.name` 标注跟着变 + 改回原名作对照 + **在面板里** + **在「角色卡编写器」那一项下面** + **菜单收起后命中测试摸不到它**（配「展开时摸得到」作对照）+ 两个菜单项等宽）、**日历「今日」按钮**（按钮上显示的是当前日 `N日` + 前提「日历处于日视图」 + 对照组「点 ＜ 之后确实离开了当前月」 + 对照组「翻月之后按钮上的日子没变」 + 点「今日」回到当前月；⚠ 判据**现算** `new Date()`，**没写死日期**；反向测试 `_reverse22.js`）、**世界时间的日期偏移徽标**（时钟右边的 `【D+1】`/`【D-1】`：前提「徽标元素在」+ **覆盖率闸门**「城市表里至少有一个时区此刻跨了天」+ 对照组「本地时间下徽标为空」+ 主断言「跨天的时区与**独立算法**一致（含方向）」+ **位置断言**「徽标在时钟右边（rect 比较，间距 ≥0 且宽 >0）」+ 对照组「切回本地后徽标又变空」+ 前提「时区网格里有格子」+ 「格子上没有多余的 D+/D-」；⚠⚠ 期望值走 `timeZoneName:'longOffset'` 这条**跟产品不同的机制**，探针城市**现扫**不写死 —— 同一个城市上午看是同一天、晚上看就是下一天；⚠ 位置那条量的是**外观**（文案对不对它管不着），所以 R1/R3 也把它算进 `red`；反向测试 `_reverse23.js`，3 针） | 104 |

```bash
cd /g/saki/_verify
N="C:/Users/YanSaki/.workbuddy-ai/binaries/node/versions/22.22.2-3/node.exe"
"$N" run-all.js                # 全部 20 套：逐套打印 + 合计 + 清单对账
"$N" run-all.js st-code.js     # 只跑指定的几套（会大声提示这是部分结果）
```

**首选 `run-all.js`。** 它把「静默少走」变成了**硬错误** —— 下面三件事都会让它退出码非 0：

1. 某个套件**没产出一行能解析的汇总**（空白 = 错，这正是手工 `grep` 会漏掉的那种）；
2. **目录里多出没分类的 `.js`**（清单要跟目录对账 —— 枚举本身不完整时不会红，只会少走）；
3. 任何 `failed > 0`。

> ⚠⚠ **但它抓不到「某个套件只跑了一部分」。** 2026-09-20 实测：本地全套与外部 8 层**并行跑**
> 时，外部 Chrome 层只跑了 **1/371** 条（21.8 s，正常是 93.9 s）、汇总行照样能解析，
> runner 照样打 **「✅ 全部通过」**、退出码 0 —— 本地那套则被 **SIGTERM** 掐在 10 min 上。
> 这是「**故意不写死期望总数**」那条设计决策的**代价**（写死的话每次加断言都要改它，
> 迟早退化成「永远在报的检查」）—— 盲区是真实存在的，别当它不可能。
> ⇒ **两套 harness 一律串行跑**，各自给足 timeout（**≥ 900 s**）。
> ⇒ 跑完**拿逐套数字跟 §7 表里的断言数对一遍** —— 这是那张表除了「给人看」之外的**第二个用途**
> （`smoke.js` 104 / `st-code.js` 676 / 视觉层 371 …，对不上就是少走了）。
>
> ⚠⚠ **而「对得上」也不等于没问题** —— 数字有两种：**写死的**（改了就红，会来收账）和
> **推导出来的**（跟着产品走，**永远不会红**）。`smoke.js` 就是后者：它有一个
> `for (const t of tabs) check('选项卡 ' + t + ' 渲染', …)` —— **每条选项卡一次断言**，
> 所以第二十一轮加了「首页」之后，它是 **90 → 91**，而**没有任何一行代码需要改**。
> 这类数字只能靠**拿实测跟表对**发现（`run-all.js` 打出来的那个数），
> 光看代码是看不出来的。反过来，`st-ai.js` 里那句写死的 `选项卡数量 16` 就会自己红。
> （⚠ 这里原来写的是「`st-ai.js:797`」—— **行号是写死的，加几行注释就漂了**（现在在 810）。
> 文档里的行号跟代码里的数字是同一类东西，能不带就不带。）

> ⚠⚠ **还有一类「跑不了」是 harness 自己的结构缺陷，跟产品无关** —— 第二十一轮整跑实测到两处，
> 都在 `vertex-verify.js` 里，而**它是全 `_verify/` 里唯一一套两样都占的**：
>
> 1. **CDP 端口写死**（`const cdpPort = 9711;`）。其余 16 套都走「先真绑一下、绑得上才算数」；
>    连跑整套时上一轮 Chrome 还没退干净就会占着这个号，症状是「连不上 CDP」。
> 2. **盲等 `await sleep(2500)`** 而不是等 `Page.loadEventFired`。整套连跑时（前面已经起了
>    十几轮 Chrome、主页还要 `@import` 拉 Google Fonts）2500 ms **不够**，页面还没跑完内联脚本
>    ⇒ 紧接着的 `ev('AI_PROVIDERS…')` 抛 `ReferenceError` ⇒ `ev()` 直接 throw。
>
> ⚠⚠ **它的症状极具误导性：`1 通过 / 1 失败`** —— 而那唯一一条**通过**的恰恰是
> `加载后没有未捕获异常`，因为**什么都还没跑**，自然零异常。汇总行完全看不出是「加载没完成」。
> 单跑一次是 **147 / 0**，所以它**不是产品回归**。
> ⚠ 两处都改掉了（端口改成「先真绑一下」，加载改成等真实事件 + `document.fonts.ready`）。
> ⚠ 故意**不留超时回落** —— 回落会把「加载卡住」伪装成「跑过去了」，那种失败更难查。

> ⚠ **为什么需要它**：汇总行**有两种格式** —— `sb-verify.js` / `sb-verify2.js` /
> `sb-verify3.js` / `smoke.js` 打 `N passed, N failed`，其余打 `N 通过 / N 失败`。
> 手工 `grep` 只匹配一种的话，那 4 套会**静默变成一行空白** —— 看起来像「没报错」，
> 实际是**压根没看它们的结果**（实测静默少了 4 套、**272 条**）。
>
> ⚠ 它**故意不写死「期望总数」** —— 写死的话每次加断言都要改它，迟早退化成
> 「永远在报的检查」（那种检查只会被无视）。它只**打印**总数，方便跟上面表里的数对照。
>
> ⚠ **这个 runner 自己也做过反向测试**（`_reverse3.js`）：注入一个未分类的 `.js`、
> 再让某个套件不产出汇总 —— 两道闸门都必须红。**检查本身也是代码，也要能证明它会红。**

这个目录里除了上面 20 套，还有几类**不是回归测试**的文件，别被名字绕进去：

| 文件 | 是什么 |
|---|---|
| `extract.js` | 从 `saki.html` 抽出内联 `<script>` 写成 `blk0.js`（**生成物**，大小跟着 `saki.html` 走 —— 别抄数字，要就现跑）。⚠ **只为临时分析服务** —— 检查已经不走它了（见下）。⚠ **产物用完就删、别留在目录里** —— 两份过期副本已于 2026-09-20 清掉 |
| `run-all.js` | **跑全部 20 套的 runner**，带「清单对账 + 汇总行解析 + 合计」。⚠ 它自己也在清单里（`NOT_A_SUITE`），否则会被自己对账拦下。⚠⚠ **必须用异步 `spawn`** —— 这个环境里 `spawnSync` / `execFileSync` / `execSync` **一律返回 `EBUSY`**（连 `where.exe` / `git` 也一样），只有异步 `spawn` 正常。用同步 API 的话那 20 次调用全失败，打出来是「**0 通过 / 0 失败** + 每套一行 `[无] 0.0s ← 没有可解析的汇总行`」—— ⚠ **那个输出长得像「套件全坏了」**，而坏的是 runner 起不了子进程（`0.0s` 是唯一线索：真跑过的套件不可能 0.0s）。见 `RULES.md` 六之四十六。⚠⚠ 2026-09-24 补：**没通过的套件会把最后 25 行输出打出来** —— 套件自己崩掉时那句 `💥 套件自身出错：<stack>` **只存在于完整输出里**，汇总行只打 `1 通过 / 1 失败`（`vertex-verify.js` 实测），原来只能再花五分钟重跑单套才看得到崩点。⚠ 故意**不落盘成文件**：生成物用完就得删，留两份就一定有一份是错的 —— 需要的只是「为什么红」那一小段，打印出来就够了 |
| `suites.js` | **套件清单 + 汇总行正则的单一真相源**（第二十轮抽出来的）：`SUITES` / `NOT_A_SUITE` / `isScratch` / `summariesIn` / `auditManifest` 全在这里，`run-all.js` 与 `run-all.sh` **`require` 同一份**。⚠ 抄一份必然分叉 —— 「两种汇总格式」那个坑本身就是抄出来的（`grep` 只匹配一种 ⇒ 静默少 4 套 / 272 条） |
| `run-all.sh` | **备用驱动**：bash 起子进程，跑完把输出交给 `suites.js --report` 呈现。⚠ 平时**不用它**（`run-all.js` 是首选）；留着是因为它的子进程不经过 node 的 `child_process`，万一哪天连异步 `spawn` 也出问题，它还能跑。⚠ 逐套**串行**，别并发（撞 profile / 端口时红绿都不可信） |
| `_mk-shooter-embed.js` | **把小游戏源码内联进 `saki.html` 的生成器**（`_` 前缀，跑的是**产品文件本身**）。三档：不带参数 = 干跑（转换 + 往返自检 + 报告，**不写文件**）· `--go` = 真写（幂等，重跑就整段替换）· `--verify` = 只从 `saki.html` 抽出来跟源文件逐字节比。⚠ 内联要同时满足**两个解析器**（JS 的 + HTML 的），五条转义规则各挡一个坑，最阴的是 `\` → `\\`（不转义的话 `/\d+/` 静默变成 `/d+/`，游戏能开、正则全废）和 `<!--` → `<\!--`（HTML 词法器见到它进 escaped 态，此后 `</script` **不再算结束标签**）。⚠ 判据是**往返逐字节一致**，不是「能跑起来」—— 第一版就是靠它抓到 `<\/` 多吐了一个 `/`（`</script` 变成 `<//script`）。⚠ 改了游戏源文件就要重跑 `--go`，否则 `saki.html` 里留的是旧版本，而它**看起来完全正常** |
| `_probe-focus.js` | **「键盘怎么才能真的进 iframe」的一次性探针**：把五种聚焦写法逐个试过去，每种都打印父页面 `activeElement` / 子文档 `hasFocus()`，最后真发一个 `keydown` 看落到谁那儿。⚠ 结论：`contentWindow.focus()` **单独**在 `load` 里调**不生效**（父页面 `activeElement` 还是 `BODY`、子文档 `hasFocus()` 是 false，而游戏画面**看不出任何异常**）；关键是**时机** —— 挂上去（导航之前）就送焦点 |
| `sb-diag*.js` / `sb-zoom*.js` / `sb-shot-color.js` | 状态栏的一次性探针：解析中间态、放大看某个块、取某个元素的实际颜色 |
| `_probe-mobile-nav.js` | **手机菜单的一次性探针**（`_` 前缀，跑的是**产品本身**）：切到 390×844，可选加 `retro-mode`，出 `shots/mnav-<名字>-phone.png` / `-retro.png` 两张图，并打印菜单各层（`.mobile-nav` / 按钮 / `.mobile-nav-panel` / `.mobile-nav-inner` / `.mobile-nav-box` / 两个菜单项）的 `width` / `left` / `right`，以及 `.mobile-nav-box` / 编写器那一项 / 卡名的**纵向** `top` / `bottom`（卡名挪进面板之后，「在不在编写器那一项下面」是个纵向关系）。⚠ 「两个菜单项右边缘为什么是锯齿」就是靠它量出来的 —— 光看截图只能看出「不齐」，量宽度才知道是 `display:flex` 的 `<button>` 按 fit-content 算。⚠ 收尾顺序是 `kill()` → `close()` → `sleep(400)` → 删 profile；而且 `chromeProc` / `httpSrv` 必须挂在**模块作用域** —— `.finally()` 的回调**看不见** async IIFE 里 `const` 出来的变量，越界引用被 `try/catch` 一吞就长得跟「清理成功」一样（2026-09-20 实测漏了 3 个 `cdp-mnav-*`） |
| `run*.log` | 跑批留下的输出，随手可删 |
| `shots/` | **探针 / 套件的产物**：截图（`.png`）与对比用的 HTML（`.html`）。⚠ 现在里面有 **56 个 png + 6 个 html**（现量，2026-10-29；这个数每次重跑都会变，**别当规格**） —— 都**不是输入**，删掉不影响任何检查，重跑对应脚本会再生成。⚠ 别把它当「目录里只有 `.js`」——**一次性探针的产出全在这儿**，找截图先来这儿，别在 `_verify/` 根下 `ls *.png`（那里一个都没有） |
| `_purge-tmp.js` | **数 / 清临时 profile 残留**：`node _purge-tmp.js` 只数，`--go` 才真删（**默认不删是故意的** —— 会删东西的脚本不该把「删」设成默认动作）。⚠ 只认本仓库造过的 **12 个**前缀白名单（`cdp-` / `diag-` / `diagth-` / `font-` / `fontd-` / `fontpx-` / `fontv-` / `fontvar-` / `probe-sb-` / `pbtn-` / `pfnt-` / `dbg-`），且必须是 `os.tmpdir()` 下的目录 —— **绝不递归删 tmpdir 本身**。⚠⚠ 它还会打印**「未收录的前缀」**（tmpdir 里有、但不在白名单里的一律列出来）—— **那一道才是这份脚本真正的防线**：白名单是手写的、一定会漏，而漏掉的后果是**静默少扫一批**（见上面那段「那次全清并不全」） |
| `_audit-counts.js` | **审计「N 个 X」这类计数断言**：挖出全仓文档里「数字 + 量词 + 名词」并按名词归组，**同一名词出现多个数字就打 ⚠**（那些是「至少有一处错」的候选）。⚠ **默认排除 `CHANGELOG.md`** —— 它是历史文本（「当时是 12 个」也是对的），拿它当当前断言会淹掉信号；要一起扫加 `--with-changelog`。⚠ 它只负责**找出候选**，判对错要回源码枚举 —— 静态检查**看不见事实** |
| `api-push.js` | **git-over-HTTPS 被代理挡死时的兜底推送**（⚠ **默认 dry-run**，`--go` 才真推；已登记进 `NOT_A_SUITE`）。手法是**用 Git Data API 复刻一模一样的 commit 元数据**（tree / parent / author / committer / message 全从本地 `git cat-file commit` 原样取出）⇒ 远端算出来的 sha **等于本地 sha** ⇒ **零分叉**。每一步都拿本地 `git rev-parse` 的 sha 当**闸门**，任何一步对不上就退出（此时远端 ref 一个字节没动）；最后一步 `force: false`。⚠ 为什么需要它：本机 git 必须走本地代理（直连 `github.com:443` 不通），而代理会周期性返回 `CONNECT tunnel failed, response 502`（实测连续 11 次 / 4 分钟全败），同时 `api.github.com` 直连正常。⚠ 判据：先 `env -u https_proxy -u HTTPS_PROXY -u http_proxy -u HTTP_PROXY git push` —— 报 `Could not connect to github.com:443` 说明代理是**必须**的，绕不开 |
| `deploy-check.js` | **线上那个页面是不是本地这一份**（只读，⚠ **不是套件** —— 它依赖网络，已登记进 `run-all.js` 的 `NOT_A_SUITE`）：GET 线上 `index.html`，跟本地 `index.html` 比 **字节数 + sha1**，顺带核 `saki.html` 跟它一不一致（⚠ 站点发的是 `index.html`，忘了 `cp` 就会在这行报出来）。加 `--runs` 再查：最近 5 次 `static.yml` 的结论（`cancelled` 会**顺带数 job** —— `total_count: 0` 就是「排队阶段被掐」，见 §1 那段）、最近 3 次 deployment、以及**当前有几条 active workflow**（> 1 就提醒逐个核 `on:` 与 `concurrency:`）。**退出码 0 = 线上与本地逐字节一致。** ⚠ 为什么需要它：`git push` 绿 + 远端 blob 一致 **只证明仓库对了，不证明站点对了**（`RULES.md` 六之二十） |
| `_audit-sections.js` | **抓「节号撞号」**（只读）：同一文件、**同一个父节内**、同一层、同一号出现两次 ⇒ ❌ 并**退出码 1**；「跳号 / 倒序」只打软提示（**不计入失败** —— 顺序异常可能是故意的，`MEMORY.md` 就把 ⑧ 排最前）。⚠⚠ **判据范围是「同一父节内」，不是「同一文件内」** —— 第一版按同文件比，日报 / CHANGELOG 里每个 `## 第 N 段` 各自的 `### ①…⑧` 全被判成撞号，**一个文件报 27 处假撞号、全库 24 处**（假红比不检查更坏：它会让人开始无视这个工具）。认**四种**节号写法：中文数字 `一、`、阿拉伯 `1. `、带圈 `①`、子节 `六之十九`；⚠ `②–⑦` 这种**区间**要显式排除，否则立刻产生假撞号。用法：`node _audit-sections.js [文件名…] [--quiet]` |
| `_selftest-sections.js` | `_audit-sections.js` 的**反向测试**（自包含：备份 → 注入 → 断言 → 还原 → 核 sha1，**14 项**）。它要证明**四件事**：① 基线不注入 ⇒ 绿；② 注入**真撞号** ⇒ **必须红**（否则它是个摆设）；③ 注入**跨父节的同号重复** ⇒ **不能红**（给上面那个范围 bug 立的碑）；④ 注入**跳号** ⇒ 只打 ⚠ 软提示、**退出码仍为 0**（钉住「软提示不计入失败」这条行为断言）。⚠ 没有它，「0 撞号」只能说明**这个检查从来没抓到过东西**。⚠ 收尾那句统计是**数出来的**不是写死的 —— 写死「三项」在加第四项时就过期了 |
| `_audit-anchors.js` | **核对本文件 §2 / §3 那两张行号表**（只读）：§2 断言每个 `id="X"` / 首个 `class="…X…"` **就在**表里那个行号上，§3 断言表里那些行号**必须是注释横幅开头**（漂了就报「最近的上一个横幅在 N」—— 直接给出真值）。⚠ 硬判据**抓不到「漂到了另一个横幅上」**（那种情况照样是横幅 ⇒ 照样 ✅），所以补一道**软提示**：区块名跟横幅正文**共享不到 2 个字** ⇒ 打 ⚠（**不计入失败、不影响退出码**；门槛跟名字长度挂钩，否则「名字里只剩 1 个中文字」会变成永远在报的检查）。⚠ 判据用「共享字」不用「整串包含」—— 表里的名字是**编者概括**，实测「可折叠字段」vs 横幅「可折叠**的**字段（…）」、「浮层复古皮肤」vs「复古皮肤：浮层…」两处都栽在这上面。⚠ **往 `<head>` 插一段 CSS 会让后面所有锚点整体后移，而且同一张表里可能有两种位移**（实测 §3 里 `2424→2444` 是 **+20**、`2580→2621` 是 **+41** 并存）⇒ **别靠加法算，跑它**。⚠ 它只管「行号对不对」，不管「这一节该不该在这儿」——**语义仍要人看** |
| `_fix-anchors.js` | **`_audit-anchors.js` 的取真值搭档**（`_` 前缀，只读）：审计只说「哪几行对不上」，它负责**把真值算出来**。§2 走审计那套判据直接取值；§3 走**可验证的位移**，逐行核「旧值 + 位移」那一行**是不是横幅**（`/*` 开头），不是就打 ❌ 并列出来。⚠ **位移支持多段**：一轮里插了两处 CSS 就是两段，写法 `node _fix-anchors.js 138:13,220:27`（`<旧行号起>:<到这段为止的累计增量>`，升序、增量必须递增；不传参数退回单段 `113:194`）。⚠ 那个「旧行号起」= 插入块在**去掉本轮插入之后**的行号，**别拿新行号当旧行号用**。⚠⚠ 位移**每轮都不一样，而且不等于「我插了多少行」** —— 第十八轮插了两处共 27 行，实测净增只有 **20**（插的同时也删了几行）；拿不准就把位移传错 —— 它会**大声报 ❌**，不会静默给错值。⚠ 早先那版「单调对齐 + 共享字」的启发式**实测会错**（一次错 2 行）⇒ 已弃用。⚠ 它输出里每行都带横幅原文，**要人核一眼**再往 §2 / §3 里抄 |
| `_lint-suites.js` | **改完套件先跑这个**（`_` 前缀）：把本仓库里**要跑起来的 `.js`** 逐个过 `node --check`，语法不通就指名道姓报出来。⚠ **清单从 git 推导**（`git ls-files --cached --others --exclude-standard -- '*.js'`）—— 不写死根目录、也不写死跳过名单，**所以这里故意不写数量**（写了就会随文件增删漂；本轮就踩过一次，见下）。⚠ 为什么值得单开：套件里到处是 `ev(\`…\`)` 这种**模板字符串**，注释里只要出现**一个反引号**（比如写「\`custom\` 那条」），字符串就提前结束，报的是 `SyntaxError: missing ) after argument list` —— **指向的行号是模板字符串开头**，看着跟那句注释毫无关系，人眼扫不出来。⚠ 第十八轮**连踩三次**（`vertex-verify.js` 两次、`apig-verify.js` 一次），所以做成闸门。⚠⚠ **它也必须用异步 `spawn`** —— 用 `spawnSync` 的话会**全红假报**：`❌ 60/60 个文件语法不过`，看着像全仓炸了，其实只是起不了子进程（第二十轮实测，见 `RULES.md` 六之四十六）。⚠⚠ **闸门的作用域会静默小于它的名字**（第二十三轮）：原来只 `readdirSync(_verify/)`，而 `android/` 下还有要跑的 `.js`（`shim/ai-fetch-shim.js` / `tools/release.js` / `tools/test-aiproxy/contract.test.js`）**一个都不在里面** —— 新写的 `tools/release.js` 就是活例子（要跑的脚本，语法检查对它隐身）。⚠⚠ **第一版修法又错了一次**：「递归扫 `android/` + 硬编码跳过 `build/`/`__pycache__`」，跑出来把 `android/assets/ys-ai-shim.js` 也数了进去 —— 而那是 `build.sh` `cp -f` 出来的**副本**（`build.sh` 自己已经对它跑过 `node --check`）⇒ 既重复计数，又让**这个数字取决于「本机构建过没有」**。**一个会随环境变动的数字比没有数字更坏** ⇒ 判据改成「**git 认得、且不被 `.gitignore` 排除**」，并把**被排除的那些打印出来**（白名单式的跳过自己也会漏）。⚠ 探针验过（两个方向）：塞一个**未被忽略**的语法错文件 ⇒ 点名它、退出码 1；塞一个**被 `.gitignore` 排除**的语法错文件 ⇒ **不查**（只出现在「排除」那行）、全绿、退出码 0 |
| `_reverse*.js` | **反向测试族**（`_` 前缀，自包含：备份 → 注入 → 跑套件 → **无论跑成什么样都还原** → 核 sha1）。每加一套新套件就该配一套。⚠ 判据不是「红了」而是**四件事同时成立**：① 注入点在产品里**唯一**；② 注入后**页面还解析得动**（否则那一针打的是语法、不是逻辑 —— 看起来像「所有断言都失败」）；③ **恰好**预期那几条红；④ **对照组一条不红**。⚠ 每条的 `red` / `green` 名单是**手写的**，所以它反过来会抓出套件的洞（第十九轮：`[].every()` 让一条断言**天生为真**、连带红没写进名单、注入点因重构消失）。⚠ 单跑 `node _verify/_reverse16.js` 约 2 分钟；它跑着的时候**别改产品**（见 §8 第 11 条）。⚠ 谁护着谁：`_reverse13` → `persona-verify`（第三十六轮把它的驱动从 `spawnSync` 改成异步 `spawn` —— 本环境同步 spawn 一律 `EBUSY`，而那个坏法**连红都红不出来**：基线抽不到汇总行先红、「预期该红的都红了」因为一条名字都匹配不上反而打 ✅；另支持 `ONLY=R17 node _reverse13.js` 单跑一条，≈ 1.5 分钟；第三十七轮起 18 针 → **20 针**（R19 打「恢复默认清整表」、R20 打「内置名字没占住」），整套 ≈ 23 分钟） · `_reverse14` → `apig-verify`（第二十一轮迁到异步 `spawn`；⚠ 迁的时候发现它 **R4 的 `from` 把产品的报错文案一起写死了**，第十四段改文案后那一针已经**命中 0 次**、静默变成空操作 —— 详见下面那条） · `_reverse15` → `vertex-verify` · `_reverse16` → 第十九轮 Vertex 收口（**同时打 `vertex-verify` 和 `apig-verify` 两套** —— 一条产品逻辑有两份实现时，探针要**逐针点名跑哪一套**，否则另一份实现被改坏了也看不见）· `_reverse17` → 第二十轮（`[hidden]` 全局兜底 / `publisherModels` 分支 / 列模型候选顺序 / 列不出来要退回内置候选 / `needModel:false`，**同样两套都打**）· `_reverse18` → 第二十一轮「首页」（**往 `ST_TABS` 最前面插一个探针选项卡** / 把正文字段数写死 / 改成替换而不是追加 / 不写 `dataset.mode` / 不 clone 来源对象）· **`_reverse19`~`_reverse25` → 第二十二~三十一轮**（各自护着谁、打的是哪一层，见各文件头；`_reverse24` = 第三十轮的「参考素材」，3 针分别打**拼装层**（提示词里不插）/ **语义层**（导入顺手写卡）/ **记账层**（折叠头报数组长度），⚠ 其中 R2 只有**一条**红 —— 不是探针弱，是那个承诺本来就只有一个断言盯着；`_reverse25` = 第三十一轮的「世界书搜索与筛选」，3 针分别打**记账层**（计数报全集 ⇒ 屏幕上 2 条却写「命中 4 / 共 4 条」）/ **安全层**（「全选」无视筛选 ⇒ 一次批量删除会删掉用户没见过的条目）/ **视觉层**（删掉 `.st-entry-hide` 那条 CSS ⇒ class 还在、卡片却照样看得见，**只有 computed `display` 那条抓得住**）；⚠ 三针都**故意选窄** —— 打废整个 `stBookFindMatch` 会红二十多条，那份手写 `red` 名单必然抄错，而名单一错「预期该红的都红了」就成了摆设）。⚠⚠ 它第一版有 **3 处探针缺陷**：① `from` 以 `\n` 收尾而产品是 **CRLF** ⇒ 命中 0 次 ⇒ 注入是**空操作**（表现是和基线**一模一样**的 `60/0`，和「断言太弱」长得一样）；② 「把 `home` 删掉」会让 `#st-tab-home` 变 `null`，而套件里那句 `.click()` 会抛异常、`ev()` 又**直接 throw** ⇒ **整套崩掉、连汇总行都没有**；③ 连带红没列全。⚠⚠ 但那一轮**绝不是白跑**：R5 反过来抓到套件里一条**永真断言**（断言前又 `feedFile` 一次，`parseWorldBook` parse 出的是**全新对象** ⇒ 比的是两个不同对象 ⇒ 删掉 clone 也照样绿）—— 这正是反向测试的价值：**它是唯一能把「注入没效果」和「断言太弱」分开的东西**。见 `RULES.md` 六之四十七 |

> ⚠⚠ **现状（2026-09-24）**：`_reverse2` … `_reverse17` 这批老的**仍然用 `spawnSync`**，
> 而本机现在**同步 API 一律 `EBUSY`**（见 `RULES.md` 六之四十六）⇒ 它们会**假红**：
> 打出来是「基线没跑完 / 预期该红的没红」，看着像产品坏了，其实是起不了子进程。
> `_reverse18` 是**第一套改用异步 `spawn`** 的；**第二十一轮把 `_reverse14` 也迁了**
> （它的 `spawnSync` 只有一处 —— `runSuite()`，两个调用点，主流程包进 async IIFE 就行）。
> 剩下 **14 套**（`_reverse2/3/5/6/7/8/9/10/11/12/13/15/16/17`）还是同步 API。
> 要用老的那些，先把里面的 `spawnSync` 换成异步 `spawn`（`_reverse18.js` 开头那个 `run()`
> 就是现成写法；`_reverse14.js` 现在也是同一形状，可以互相照抄）。
>
> ⚠⚠ **迁 `_reverse14` 的副产品：抓到它 R4 那一针早就死了。** 它的 `from` 把产品的**报错文案**
> 一起写死了（`throw new Error('这个接口没返回任何模型');`），而第十四段把文案改成了
> 「返回里没有模型（字段名对不上？）」⇒ 命中 **0 次** ⇒ 那一针**静默变成空操作**。
> ⚠ 闸门是好的（会报「命中 0 次」，不会伪装成「没注入也全绿」），**但闸门只在有人跑它的时候
> 才起作用** —— 而它用的是 `spawnSync`，本机根本跑不起来，于是漂了整整一轮没人知道。
> ⇒ 教训：**「注入点唯一」这道闸门挡不住「没人跑」**；**写死产品文案的探针尤其脆** ——
> 产品改一句人话，探针就死了，而产品那边看不出任何异常。
>
> ⚠⚠ **外部 harness 那两套也一样**（`…\2026-09-17-00-10-39\_verify\` 里的
> `_reverse-tv.js` 与 `_reverse4.js`，同样 `const { spawnSync } = require('child_process')`）
> —— 第二十一轮**没有改它们**（不属当轮工作流）。要用就先照 `_reverse18.js` 那个 `run()` 改。
> ⚠ 但有一条**本轮核对过、结论是「不影响」**：`_reverse-tv.js` 的 `red`/`green` 名单里
> **没有任何带「选项卡」字样的断言名**，所以本轮改掉的那几条
> （`左侧有 15 个选项卡` → `16` / `默认选中「名字」` → `「首页」` / `15 个选项卡都能切过去` → `16`）
> **不会让它的名单漂掉** —— 这类「改了断言名要回头核反向测试名单」的核对，
> 结论无论是「要改」还是「不用改」都该写下来。
> ⚠ 但有一条**本轮核对过、结论是「不影响」**：`_reverse-tv.js` 的 `red`/`green` 名单里
> **没有任何带「选项卡」字样的断言名**，所以本轮改掉的那几条
> （`左侧有 15 个选项卡` → `16` / `默认选中「名字」` → `「首页」` / `15 个选项卡都能切过去` → `16`）
> **不会让它的名单漂掉** —— 这类「改了断言名要回头核反向测试名单」的核对，
> 结论无论是「要改」还是「不用改」都该写下来。

> ⚠⚠ **历史状态（2026-09-20 审查时）：每一套 CDP 套件都会在系统临时目录里留一个 Chrome profile，
> 而且不删。** 它们都是 `fs.mkdtempSync(path.join(os.tmpdir(), 'cdp-…-'))` 建出来、当
> `--user-data-dir` 用，收尾时**没有** `rmSync`。当时本地 15 套里 14 套走 CDP ⇒
> **每跑一次全量就多 14 个目录**；实测 `cdp-*` 前缀 **873 个目录、约 14.5 GB**。
> ⚠ **这一段记的是当年的现场，不是现在的行为** —— 现况见下面两条 ✅（净增 0）。
> （2026-09-23 加第 16 套时，**没有**把这个旧数字顺手 +1 —— 加套数不等于加泄漏。）
>
> ✅ **已修（2026-09-20）**：本地 25 处 `mkdtempSync` 全部补上收尾清理（11 套 + 7 个一次性探针，
> 之后新加的 `sb-verify8.js` / `sb-verify9.js` 一开始就带着）；
> **外部 7 个文件也一并补了**（见下）。⚠ **`maxRetries` 不能省** —— Windows 上进程刚 kill 掉时
> 目录还锁着，裸 `rmSync` 会 EBUSY 退出，而外面那层 `catch` 把它吞掉 ⇒ **静默失败**。
> 实测：不带重试时 `st-ai.js` 每次全量都漏一个；补齐后**连跑多次全量，`cdp-*` 净增 0**。
> ✅ **复量（2026-09-23）**：16 套全跑一遍（3 m 48 s —— 那次 `apig-verify.js` 还没加，现在是 20 套）
> + 反向测试再跑 6 次，`cdp-*` 前缀
> **新增 0 个**（`_purge-tmp.js` 只剩 2026-09-21 那 7 个旧的）。⇒ **这条不用再当「固定成本」看了。**
> （`smoke.js` / 4 个一次性探针的 `prof` 在 IIFE 里、外面 `.catch` 够不着，
> 所以那几处按**前缀扫**删，不是用变量。）
>
> ⚠ **修正一句上一轮写错的话。** 上一轮这里写的是「外部 6 套**本来就有的**」——
> 实测：外部 harness 是 **7 个文件**（`verify_tavern_visual.js` + 6 个 `diag_*`）有 `mkdtempSync`，
> 而且**每一个都是裸 `rmSync`、一个 `maxRetries` 都没有**。「有清理调用」和「清理生效」是两件事。
> ✅ **已补（2026-09-20 续七）**：7 处全部加上 `maxRetries: 8, retryDelay: 150`，
> 每处都从磁盘回读核对过。⚠ **这不是在修一个正在漏的东西** ——
> 先量了：`cdp-tavern-` 最新一个是 **09-19 22:26**，今天跑了 4 次都没新增；
> 这是在**关掉全仓最后一处同类形状**（`kill()` 之后立刻 `rmSync`、无重试）。
> 那 39 个 `cdp-tavern-` 是历史遗留，不是现在的泄漏率。
>
> ⚠ 已经堆出来的那些目录**要人确认后再删** —— 它们全在系统临时目录下，
> 不是这个仓库的一部分，删除属于破坏性操作。2026-09-20 续七实测：`cdp-*` **933 个**
> （其中 `cdp-tavern-` 39、`cdp-diag-` 4），另有 `diag-` 4 / `font-` 3 / `diagth-` 1 /
> `fontd-` 1 / `fontpx-` 1 —— **合计 943 个目录 / 329 163 个文件 / 13.13 GB**。
> 最旧一个 **2026-09-17 12:22**、最新 **2026-09-20 07:13**。
> ⚠ 数它最稳的是 node 的 `os.tmpdir()`。本机 Git Bash 的 `/tmp` **恰好**挂到同一个目录
> （两边数一致：933 个 `cdp-*`），但那是挂载约定、不是保证 —— 别拿它当跨环境的事实。
>
> ✅ **已清（2026-09-20 续八）**：用户点头后全清 —— `_purge-tmp.js --go` 报
> 「先数 943 → 删除成功 **943 / 943** → 删完再数 **0**」。**清的是历史积压，不是新的泄漏率**：
> 清之前先跑过一次本地全量，`cdp-` 933 → 933（净增 0），所以清完仍然应该净增 0。
>
> ⚠⚠ **但那次「全清」并不全 —— 2026-09-20 第十七轮才发现。** 白名单当时只有 **6 个**前缀，
> 而 tmpdir 里本仓库造出来的其实是 **12 类**。于是
> `probe-sb-` / `pbtn-` / `pfnt-` / `fontv-` / `fontvar-` / `dbg-` 这 **18 个目录 / 212.8 MB**
> （全是 09-17 / 09-19 的）**从头到尾没被看过一眼** ——
> 脚本只数白名单里的东西，**白名单外的不在它的视野里**。
> ⚠ **它不会报错，只会安静地少扫一批**：输出照样是「943 / 943 成功、失败 0、删完再数 0」。
> 这就是那条通则的现场：**枚举不完整时不会红，只会少走。**
> 教训不是「下次仔细点」，是**别让完整性靠人记** —— 修法是给脚本加一道
> **「未收录前缀」报告**（tmpdir 里有、但不在白名单里的前缀一律打印出来）。
> 补完 6 个前缀后实测：脚本看得见 **19 个**（原来只看得见 1 个），
> 而「未收录」那一栏里只剩宿主程序自己的目录（`workbuddy-` / `codebuddy-` / `agent-` / `node-` / `vscode-` / 无前缀）
> ⇒ 白名单**当前是完整的**，而且以后再有缺口会当场显形。
> ✅ **已清（2026-09-20 第十七轮）**：用户点头后 `_purge-tmp.js --go` 报
> 「先数 **19**（`cdp-`1 / `dbg-`1 / `fontv-`2 / `fontvar-`2 / `pbtn-`4 / `pfnt-`2 / `probe-sb-`7）
> → 删除成功 **19 / 19** → 删完再数 **0**」，回收 **212.8 MB**。
> 清完再跑一次前缀普查，确认本仓库的**恰好是那 12 类** ——
> 另外两种快照（`_disk3.txt` 与逐目录清单 `_disk2.txt`；**两份都已在第十七轮删除**，
> 内容已并进本节）**互相印证**，两边都是这 12 类，
> 而 `_disk2.txt` 里多出的 `mozilla-` 是 Firefox 自己的，**不属于本仓库、不进白名单**。
>
> ⚠ **一个预期内的例外：被「杀」掉的跑会留下恰好 1 个。** 2026-09-20 第十五轮实测 ——
> 前台跑超时被 `SIGTERM` 之后，`_purge-tmp.js` 数出 `cdp-=1`（`cdp-stcode-…`）。
> **那不是泄漏**：进程被杀，收尾的 `rmSync` 根本没机会执行。
> **判据不是「数到几个」，是「净增几个」** —— 单跑 `st-code.js`（670/0）前后各数一次，
> **净增 0**，同一个目录名、同一个时间戳自始至终没变。⚠ 先量输入再下结论，
> 别把一个「被杀掉的跑」的副产品记成一次回归。

⚠ **「不启浏览器」的快路径就一条**：`node check.js`。
它自己抽 `saki.html` 的源码、自己解析（`vm.Script`），所以**不用先 `extract.js`**、
也不用先 `node --check` —— 语法错当场就报，`MISSING:` 那份清单比任何运行期测试都早一步
拦住「引用了但没声明」这类加载不报错的 bug。**改完先跑这一条，再上 CDP。**

> ⚠ **为什么不再读 `blk0.js`。** `blk0.js` 是生成物 —— 改了 `saki.html` 却忘了重新 extract，
> 检查会**安安静静地对着旧代码给答案**，而那份答案看起来完全正常
> （`MISSING: (none)` 一样会打出来）。**过时的输入比没有检查更坏。**
> 现在检查当场抽当场查。
> （这条有反向测试：造一份垃圾 `blk0.js`，`check.js` 的输出**逐字不变** —— 见 `_reverse5.js` 探针 A。
> 探针**自己造、自己删**，因为生成物平时不在目录里。）
>
> ⚠ **而且它真的会过时，一次审查当场抓到两处。** 同一份文件在磁盘上有**两份**：
> `_verify/blk0.js` 和**仓库根目录**的 `G:\saki\blk0.js`。审查时实测两份**都不是最新**的 ——
> `_verify/blk0.js` 缺了整个 `progress` 能力（沙盒权限表里还是 `['card.read','card.write']`），
> 根目录那份更旧。**没有任何脚本读根目录那份**，它纯粹是遗留。
> 教训：生成物**要么放一处、要么别留** —— 留两份就一定会有一份是错的，而且看不出是哪一份。
>
> ✅ **已清（2026-09-20）**：两份都删了；`extract.js` 留着（一条命令就能再生，实测
> 1 090 948 字节、`node --check` 通过）。**依赖它的三处也一并改了** —— 只删文件会当场碎掉：
> - `_probe-escape.js` 原来 `readFileSync('blk0.js')` → 改成**直接读 `saki.html` 当场抽**
>   （规则和 `check.js` 第 22~28 行同一套）。它量出来的 29 条裸插值跟 `ESCAPE_ALLOW` 正好对上。
> - `_reverse5.js` 探针 A 原来写的是「备份存在才还原」→ 文件本来不在时会**把垃圾留在目录里**，
>   自己还一个字都不说，下次整跑会卡在「清单对账」那一关、看起来像套件坏了。改成
>   **无条件 `unlinkSync`**；顺手把写死的 `declared functions: 932` 改成**跟基线比**
>   （函数数量每加一个东西就会变，写死等于给自己攒一笔「红」的账）。
> - `run-all.js` 的 `'blk0.js'` 条目**留着**（跑过 `extract.js` 之后它不算「未分类」），
>   但注释改成实话；对账那行改成**从磁盘数**非套件个数，否则 28 个文件会被印成 29。

### 转义闸门（`check.js` 的第 5 项）

**不变量**：`stCode*Html` / `stCodeHighlight` 这些**构建 HTML 字符串**的函数，
凡是把动态值拼进字符串的，都必须先过 `escapeHtml` —— 它们渲染的是模型输出 / skill 输出 /
卡里的内容。

**判据**：把「已经安全的包装」（`escapeHtml` / `stCodeAttr` / `stCodeJsonText`）整段抹白，
剩下的 `+ 变量` 就是候选；候选的**多重集**必须跟 `check.js` 里那张 `ESCAPE_ALLOW` 白名单
**逐字一致**。

⚠ 为什么按「函数名 + 标识符名」而不是行号 / 出现次序：**那两个会漂，这两个不会**。
⚠ 为什么是**多重集**而不是集合：同一个函数里再多一个裸插值，集合看不出来。
⚠ 白名单是**显式**的：新加一个构建函数、或者在老函数里多拼一个变量，都必须来改这里 ——
要么给它套上 `escapeHtml`，要么想清楚为什么不用（数字 / 静态常量表）。
**这正是这条闸门存在的意义：让「又插了一个值」这件事必须被看见一次。**
（当前 **29 条**候选全部是数字、已转义的局部变量、或 `ST_CODE_THINK` / `ST_CODE_TASK_ST`
这类静态常量表的字段。⚠ **别抄这个数** —— 跑一次 `_probe-escape.js` 就现量，
它和 `ESCAPE_ALLOW` 的条目数必须一致。这里原来写的是 **24**，是白名单还只有 11 个函数时的数；
后来加了 `stCodeMemoPopHtml` 的 4 条、`stCodeBarHtml` 也在里面，早就对不上了。）

⚠ 反向测试在 `_reverse5.js`：拆掉一处 `escapeHtml`、新加一个不在白名单里的构建函数，
闸门都必须红。

**Code 页那些「闸门」自己的反向测试在 `_reverse7.js`**（skill 自报进度那一版）：
去掉权限判断 / 去掉节流窗口 / 不撤那句进度 / 把 `progress` 从能力表里拿掉，
四条都必须变红 —— 其中「去掉节流」那条会**只**红一节，因为次数上限是另一道闸，
两条互不代替。⚠ 探针 D 一开始写错了锚点：两个常量里都有 `'progress'`，
改错一个的话红的是「两边是一份」而「进了能力表」照样绿 —— 说明**锚点要选到那一个常量**。

**「展开键」那组的反向测试在 `_reverse8.js`**（自包含：备份 → 注入 → 跑套件 → 还原 → 核字节）。
⚠ **「展开键」在这份代码里有**两个**，探针也就有两组，别把它们当一件事：
- **探针 A / B** 打的是**全屏浮层顶栏那个 `≡ 选项卡`**：A 拆掉箭头 `span` ⇒ **恰好 5 条箭头相关变红、4 条对照组仍绿**；
  B 把 `.st-tabs` 的时长改回 `0.22s ease` ⇒ **只红 1 条**（那条「箭头与左侧栏同时长」）。
- **探针 C** 打的是**主页上那张编写器卡片的箭头**：撤掉 `.st-container.ai-collapsed .st-toggle-icon`
  ⇒ **恰好 1 条红**（「卡片折叠时箭头转到了 180°」），6 条对照仍绿，而且**选项卡那组完全不受影响**。

⚠ 两条探针各自对着**一个不同的病**：A 是「按钮没有状态反馈」，B 是「两边不同步」，C 是「规则整个漏掉」——
**只修其中一个，另一个的断言照样红**，这就是它们必须分开验的理由。
⚠ 另外，外部 Chrome 层那个 `sleep(350)` 也反向测试过（撤掉 `.st-tabs` 的 `transition`
⇒ **恰好两条新断言变红（`timeout`）**，宽度断言全绿）—— 见 §4「真实 Chrome 层」。

**外部 Chrome 层那道「假绿闸门」的反向测试在 `_reverse-tv.js`**（`_` 前缀，自包含：
备份 → 把第 7 / 11 节的「展开设置 + 高级面板」换成 no-op → 跑注入版 → 断言 → 删副本 →
核 sha1 → **再跑原版作对照**；实测 **11 条全绿**）。它要同时证明两件事，少一半都没意义：

1. **闸门变红，而且报出真凶**（`div.ai-adv-inner (h=0.0, overflowY=hidden)`）——
   不是只说一句「红了」；只证明「会红」说明不了它抓的是对的东西。
2. **那两条触控断言在注入版里仍然绿** —— 也就是**假绿被复现了**。
   只证明②说明不了新闸门能抓，只证明①说明不了原来的断言真的会漏。

⚠ **锚点必须是单行。** `verify_tavern_visual.js` 是 **CRLF**（实测 2470 个 CRLF、0 个孤立 LF），
多行锚点用 `'\n'` 拼**永远匹配不到**，而且报出来的是「出现 0 次」这种跟真实原因毫无关系的数 ——
这条坑的老形态是「`$` 锚不到行尾」，这里是「多行字面量锚点」，**同一个根因**。

**`_audit-anchors.js` 自己也反向测试过 —— 而且已固化进 `_reverse9.js`**（`_` 前缀，自包含：
备份 → 注入 → 跑 → 还原 → 核 sha1；实测 **14 条断言全绿** —— A 5 条 + B 4 条 + C 4 条 + 收尾 1 条）。它读的是**文档**，所以注入点也在文档上
（改 `README.md` 一个行号，跑完立刻写回原文）。三组：

- **注入 A**：§2 的 `#st-card` 行号 `5202` → `5203` ⇒ **恰好 1 行红**，报「表里写 5203、**实际 5202**」，
  其余 7 行对照全绿，**exit code = 1**。
- **注入 B**：§3 的 `289` → `290` ⇒ **恰好 1 行红**，报「不是横幅；最近的**上一个**横幅在 289（日历容器…）」——
  **它把「红」变成了可操作的信息**，不用再去 `grep`。
- **注入 C**：§3 的 `289` → `274`（指到**另一个横幅**「数字时钟」上）⇒ 硬判据**照样 ✅**（274 确实是横幅），
  **只有软提示报 ⚠**（共享 0 个字），而 exit code 仍是 **0**。
  ⇒ 这一组专门证明**软提示不是摆设**：它抓的正是硬判据的盲区，而且**没把软的东西偷偷变成硬的**。

⚠ **「跑完 `cmp` 报 DIFF」≠「脚本改坏了文件」。** 第一次核的时候我拿来比的是**几轮编辑之前**的备份，
DIFF 是**备份过时**，不是回归 —— 差点误判成脚本 bug。判据要用**同一时刻**的快照：`cp` 一份 → 跑 → `cmp`，
实测 sha1 **跑前跑后一致**（**不写具体值** —— 它会随 README 每次编辑而变；脚本自己会打印「sha1 X vs 原文 X」）。⚠ 顺带确认：Node 的 `crypto` 算出的 sha1 与 `sha1sum` **一致** ——
两者不同就说明**内容真的不同**，不是「编码口径差异」。

**量「展开键动画」用 `_probe-stcard-anim.js` / `_probe-tabs-anim.js`**（都是 `_` 前缀的一次性探针）。
⚠ 判据是「**`transform` 取值数**」不是「终值对不对」：`_probe-stcard-anim.js` 实测修复前
取值数 = **1**（箭头一动不动）而卡片高度照样是渐变 —— **只看「内容收起来了没有」抓不到这个 bug**。
它还带 `[标签]` 参数，`node _probe-stcard-anim.js broken` 能把「修前 / 修后」两张展开键特写
分别存成 `shots/stcard-<标签>-head-{collapsed,expanded}.png`。

⚠⚠ **反向测试要定期重跑，不是写完那天跑一次。** 它写的当天全绿，六天后重跑时
**基线就已经是 `661 通过 / 2 失败`** —— 它的第一个职责（断言套件是绿的）悄悄烂掉了。
那次捞出一个**真 bug**：`stCodeSkillRun` 的 `finish()` 里注释写着「收尾要把进度那句撤掉」，
而 `stCodeProgressClear(id);` 那一行当时**不在文件里**。
⚠ **但别把它说成「那一行从来没写过」。** E11 那条断言（它前面那条 `prog_yes` 一定会把
`stCode.prog` 设成对象）**没有那行代码不可能通过**，而上一轮 `run-all` 报的正是 `663/0`。
所以准确的说法是「**写进去 → 落盘 → 跑绿 → 之后被静默弄丢**」。
⚠ 当时**没有那一版的文件快照**（`/tmp/saki.bak` 早于这个功能），结论是从**断言的可通行性**
反推的 —— 推理对不等于事实。展开见 `RULES.md` 六之三。
⚠ **语法 / `UNDECLARED` / 转义闸门三个静态检查全都看不见它** —— 函数声明在、别处也在引用，
符号是健康的；**只有行为断言抓得到**。
⚠ 通则：**注释说了什么 ≠ 代码做了什么**（批量 Edit 漏掉**一条语句**时会留下注释，
文件照样解析）。看到「注释承诺了某件事」的地方，值得专门 `grep` 那句话对应的调用**在不在**。

⚠⚠ **改了哪个套件就单跑哪个 —— 汇总总数不能替代单跑。** 实测**同一份产品**：
`run-all.js` 报 `st-code.js 663 通过 / 0 失败`，单跑报 `661 通过 / 2 失败`。
⚠ 这两个数是**那天的快照、不是当下的基线**（现在这个套件已经是 670 条）——
**拿它去对照今天的运行结果，就会得出一个不存在的差异。**
⚠ **第一反应容易是「套件之间串味」**（前面留下的状态恰好让后面那条通过）—— **实测证伪了**。
真因是**两次跑的不是同一份文件**（见上一条：那行代码在两次运行之间被弄丢了）。
`_probe-falsegreen.js` 把 bug 注回产品、两边各跑一遍：`run-all` **如实报红**
（`661/2`、合计 `1662/2`、退出码 1）—— 它**不盖红**。展开见 `RULES.md` 六之四。
⚠ 通则：**两个 runner 结论不一致时，先怀疑「两次跑的不是同一份文件」，再怀疑串味。**

⚠⚠ **2026-09-20 又整跑了一遍全部反向测试 —— 这次抓到的是「探针自己烂了」，
不是产品烂了，所以任何绿灯都不会提示你：**

| 脚本 | 问题 | 后果 |
|---|---|---|
| `_reverse3.js` 探针 B | 锚点写的是 `const SUITES = [\n    'sb-verify.js',`，而 `check.js` 后来被加到了 SUITES **最前面** | 锚点失效 → 打 `NOT FOUND` → `process.exit(1)`。**后面两条断言从来没跑到**，整条探针等于摆设，每天只安静打印一行 NOT FOUND |
| `_reverse2.js` | 设计成「注入，然后自己手动 `--restore`」 | 忘了还原就把**坏产品**留在盘上。实测跑完 `saki.html` 的哈希已经变了，而它只打印一句「跑完用 `--restore` 还原」 |

**修法**：

- 锚点改成 `const SUITES = [` —— **不会因为「清单里加了一项」而失效**。
  通则：**锚点要选「结构性」的那种，别选「清单第一项的名字」**。
  （外部那份 `_reverse4.js` 是同一形状，一并改了。）
- `_reverse2.js` 改成**自包含**（跟 `_reverse5/6/7.js` 一个套路）：备份 → 注入 → 跑套件 →
  断言**恰好那几条**变红 + **对照组仍绿** → 还原 → 核对字节与汇总。`--restore` 只留作逃生口。
  另加一道**守卫**：目录里存在 `_reverse2.bak` 就**拒绝启动**（那个文件的存在本身就说明上次没还原）。
- 顺带修掉 `_reverse3.js` 里写死的 `622 通过`（早漂成 670）→ 改成从输出里现取。

⚠ 通则：**「跑完了」和「每条断言都跑到了」是两件事。** 探针里任何提前 `process.exit()`
都会静默吃掉它后面的断言，而输出看起来仍然「像跑过了」。**重跑反向测试时先数一下
每个探针各跑了几条断言**，别只看有没有 ❌。
⚠ 另：`process.exit()` **不跑 `finally`** —— 锚点检查必须放在 `try` **外面**，
否则临时文件和改过的 runner 会一起留在盘上。

⚠⚠ **量出来的数正好落在阈值上 → 先量输入，别改 CSS。** 外部视觉层报
「移动端顶栏按钮触控高度 >= 32px」`btnH: 31`，**单跑三遍却全是 368/368**。
查出来是**字体时序**：本地那个 7MB 像素字体加载前后，文本行盒 13px → 17px，
按钮高（行盒 + padding 6×2 + border 1×2，border-box）**31 → 32**，而阈值正好 `>= 32`。
**产品完全正确。** 修法是在套件里量之前 `await evaluate("document.fonts.ready.then(() => true)")`。
⚠ `getBoundingClientRect().height` 对带文字的控件 = 行盒 + padding + border ——
它继承**每一次字体切换**；断言余量小于字体行高差的都是掷硬币。
⚠ 判据只能是**重复实验**：「我改的」/「早上还是绿的」**都不能**否定一个闪烁断言。

**`st-ai.js` / `st-code.js` 全程不碰真网络。** 它们把 `window.fetch` 整个换掉
（`Page.addScriptToEvaluateOnNewDocument`，刷新之后桩还在），按 URL 形状判断对方是哪套协议，
再回一份形状正确的假响应 —— 于是「请求发去了哪个 URL、带了什么头、body 长什么样」全都是
**断言到**的，而不是「代码里写了」。想改 AI / Code 那两块，先看这两套。

`st-code.js` 还会**按轮次喂脚本**：第一轮回一个带 `tool_calls` 的响应、第二轮回纯文字，
断言中间那条 `tool` 消息确实带着工具结果发回去了 —— 这是「Agent 循环真的闭环了」的唯一硬证据。

**`sb-keep-compare.js` 是 `sb-verify6.js` / `sb-verify7.js` 的前提。** 自由摆放和调整大小
能加进来，靠的是「**中性值 = 一条声明都不写**」—— 偏移是 `0px`、尺寸是 `0`。只要这条破了，
逐像素对照立刻变红。所以改 `stSbOffCss` / `stSbSizeCss` / `stSbBlockHtml` 之后，这三套要一起看。

⚠ 尺寸这条比偏移更容易踩：偏移的中性值（`left:0`）生成器**从来不会写**，而尺寸的中性值
（`height:1px`）在**分割线**身上生成器本来就写。所以读回尺寸时必须先跟
`stSbSizeBaseline()` 比一遍 —— 否则生成器自己写的那条会被当成用户设的（bug 表 34）。

`sb-keep-compare.js` 跑**两份形态完全不同的手写稿**（`inline` 全内联 / `class` 靠
`<style>` + class），两份都做到像素级逐字节相同。只跑一份会漏掉整整一类 bug。
截图产出在 `_verify/shots/keep-compare-{inline,class}.png`。

### 诊断脚本（`diag_*.js` / `diag_*.py`）

出问题时用的一次性探针，不是回归测试：`diag_layout` / `diag_depth` / `diag_wi` /
`diag_wi_d` / `diag_preview` / `diag_card` / `diag_preset` / `diag_persona` / `diag_stcard` /
`diag_brace` / `diag_thimport` / `diag_font` / `diag_fontdense` / `diag_fontpixel` /
`diag_mvu` / `diag_mvu_adopt` / `diag_glyphdiff.py`。

另有 `mkfixtures.js` —— 生成 `fixtures/` 下那些 PNG 卡（改夹具格式时重跑它）。

### fixtures

`_verify/fixtures/`：`card-v1.json` / `card-v2.json` / `card-v3.json` / `card-v2.png` /
`card-v3-itxt.png` / `card-ztxt.png` / `card-notacard.png` / `lore.json` / `lore-legacy.json` /
`lore-object-entries.json` / `lore-recursion.json`

---

## 8. 改代码时的注意事项

> **第 0 条（2026-10-28 起）：改 `src/` 里那个模块，然后 `node build.js`。**
> `saki.html` 现在是产物，直接改它会在下次构建被覆盖（构建会拦，见 §1「两道闸门」）。
> 不知道在哪个模块：`src/INDEX.md` 或 `node build.js --where 关键字`。
> ⚠ **别凭功能名猜模块** —— 一个功能常常横跨三四个文件（状态 / CSS / 渲染 / 动作），
> 第三十二轮就猜错过一次（「没有匹配的条目」在 `js/304-世界书.js`，不在
> `js/325-世界书搜索与筛选.js`）。

1. **改完必须跑全量 8 层**（再加上 `_verify/` 那 20 套，共 3 069 条）。这套验证不是装饰，历史上有多次「改一处碎三处」都是它抓出来的。
2. **同文件多处编辑不要盲目并行**。已经**五次**被咬（`thScripts: []`、`ST_TH_RAW_KEEP_MAX`、`ST_TABS` 里的 `ai` 选项卡、第一段那批 5 处… —— 都是「声明 / 登记没落地，但引用落地了」，症状离现场很远）。改完逐条 `grep` 确认。
3. **新增「应用填」的槽会让 layout 行数变化**，`verify_tavern.js` 里的下标断言容易碎。新写的断言请用**相对锚点**（找某个哨兵字符串的下标再比较），别写死数字。
4. **CSS 里不能写 `//` 注释**。写了会把紧随其后的那条规则整条吞掉。
5. **CSS 路径必须用正斜杠**。`\fonts\` 里的 `\f` 是转义序列，会被静默吃掉。
6. **静态检查的「引用未声明」扫描**能抓到藏在函数体里、加载不报错的那类 bug。它限定 `ST_*` / `st*` 前缀，误报接近零。
   ⚠ 同一条也适用于**标签配平**：它必须先摘掉 `<script>` / `<style>` 块再数 HTML 骨架
   （JS 里 `'<div' + cls + '>'` 这种拼法数不到、注释里的 `<details>` 会被算进去，
   两条都会让计数永远对不上），JS 那半边另留一条窄检查（只看 `<details>`，先去掉行注释）。
   **永远在报的检查最后只会被无视** —— 一个 20% 误报的检查价值是负的。改检查本身也要做反向测试。
7. **改完跑一遍 `static_check.js` 的最后一项（未声明标识符扫描）** 比跑任何运行期测试都快，能提前拦住最阴的一类问题。
8. **`_verify/` 里的套件不要依赖 CDP 的对话框自动应答**。往页里装 `confirm` 同步桩
   （`Page.addScriptToEvaluateOnNewDocument`），CDP 那条只当保底 —— 实测约 20% 会翻车，
   而且红在一个跟弹窗无关的断言上。另外**任何 `.catch` 都不许空着**，
   这个坑就是被一个空的 `.catch(() => {})` 藏了整整一轮（详见 04 的「测试时的坑」）。
9. ⚠ **加服务商只改 `AI_PROVIDERS` 一张表**（`ST_AI_PROVIDERS` 是它的别名）。
   三条硬规矩：`custom` **必须留末位**（`stAiProviderOf` 的兜底）；
   **除 `custom` 外每项都要写死 `proto`**（它的留空是「按 URL 猜」，不是漏写）；
   新组名要进 `AI_PROVIDER_GROUPS`，否则会排到最后（不会丢，只是难看）。
   ⚠ **别给「端点不固定」的条目写死 `proto`** —— 写死了，resolver 就不再看 URL 了。
10. ⚠⚠ **改套件时先跑 `node _verify/_lint-suites.js`**。它扫的是「**模板字符串里出现反引号**」：
    `ev()` 的参数是模板字符串，注释里写一个 `` `名字` `` 就会把它提前结束，
    报的是**模板字符串开头那一行**的语法错，离现场很远。这个坑一轮之内踩了**三次**。
11. ⚠⚠ **别在反向测试跑着的时候改产品**。`_reverse*.js` 启动时把产品读进内存当基线，
    每个探针跑完从那份内存写回磁盘 ⇒ 你中途的改动会被下一次还原**盖掉**。
    非要改就先停掉它，改完**回读一次**。中途 kill 会留下 `_verify/_reverse*.bak`
    （里面是干净基线）**和一份被注入过的产品** —— 下次启动时套件会拒绝跑（那是对的），
    人工先 `cp` 回来再删 `.bak`。
