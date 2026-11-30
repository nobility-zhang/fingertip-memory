# 雾港来信

`editable/` 是《星灯旅团》第一个完整战役行动日的可编辑权威源，并继续到第二、
第三日。内容包声明行动日、委托、准备走访、分路探索、共享 AP、指令时机、
据点事件与战报，不包含可执行脚本。

剧本采用英语情报与中文帮助：`before / after / until` 改变铃与灯的执行时机，
路线选择改变次日地图与可用委托。角色、场景、台词和数值均为本仓库原创内容。

可编辑文件：

- `manifest.json`：书籍身份、引擎范围与能力。
- `campaign.json`：三日阶段、委托、路线、指令、战报与结局。
- `story.json`：逐句舞台、战斗节点、据点与结局回环。
- `vocabulary.tsv`、`bindings.json`：合法学习目标。
- `cards.json`、`encounters.json`：沿用 `card-battle-v1`。
- `characters.json`：本包不新增角色，使用应用内置莉娅与瑟琳。
- `assets.json`：本包只引用应用内置旅店、桥、营火与海岸场景。

成品包位于 `fog-harbor-1.1.0.fmbook`；`fog-harbor-1.0.0.fmbook` 保留首日
早期版本。`1.1.0` SHA256：
`a43d27c78e774a5f3c1b18017acedcab318653ef7f7c8ae2d467a56b68625ba6`。
修改内容必须递增版本，不能让旧 run 无声换掉当前节点。
发布前用服务端预览校验所有分支、资源、
委托、路线与结局引用；不在客户端补写未知节点。
