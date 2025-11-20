# DesignPatternLab（Python 版）

一个基于命令行的多文件文本编辑器实验，涵盖命令、观察者、备忘录等设计模式。核心能力：

- `Workspace` 管理文件会话、Undo/Redo、状态持久化（`.workspace_state`）
- `TextEditor` 以行列表存储文本，提供 `append/insert/delete/replace/show` 等操作
- `Command` + `CommandInvoker` 封装编辑动作并支持撤销/重做
- `Logger` 作为观察者监听工作区事件，按文件写入 `.filename.log`
- `Application` 暴露 REPL，解析文档规定的全部指令

## 环境准备与运行

1. **克隆与进入目录**
   ```bash
   git clone <your-repo-url>
   cd DesignPatternLab
   ```
2. **创建并激活虚拟环境（Python ≥ 3.9）**
   ```bash
   python3 -m venv .venv
   source .venv/bin/activate   # Windows 使用 .venv\Scripts\activate
   ```
3. **安装依赖（包含开发/测试工具）**
   ```bash
   pip install -U pip
   pip install -e '.[dev]'
   ```
4. **启动 REPL**
   ```bash
   designpatternlab           # 推荐
   # 或
   python3 -m designpatternlab.app
   ```

## 指令总览

```
help                              显示帮助
init <file> [with-log]            初始化新文件，可写入 # log 并自动启用日志
load <file>                       加载已存在文件
save [file|all]                   保存当前/指定/全部文件
close [file]                      关闭文件；若已修改会询问是否保存
edit <file>                       切换活动文件
editor-list                       列出所有打开的文件及修改状态
append "text"                     在末尾追加文本（支持多行）
insert <line:col> "text"          在指定行列插入；也可写成 insert <line> <col> "text"
delete <line:col> <len>           删除指定范围
replace <line:col> <len> "text"   替换指定范围
show [start:end]                  显示全文或指定行区间
undo | redo                       撤销 / 重做最近的编辑命令
dir-tree [path]                   打印当前或指定目录树
log-on [file]                     启用某文件的日志记录
log-off [file]                    关闭某文件的日志记录
log-show [file]                   查看 `.filename.log` 内容
exit                              保存工作区状态并退出
```

> **输入多行文本**：在引号中直接换行即可；若输入 `\n` 会被视为普通字符。

## 自我测试脚本（覆盖所有指令）

```
init notes.txt with-log
append "第一行日志"
insert 1:5 " (插入)"
show
save
log-on notes.txt
append "
第二行自动记录"
replace 2:1 2 "Line2"
show 1:2
undo
redo
save notes.txt
init draft.txt
append "Draft A"
editor-list
edit notes.txt
load extra.txt
append "Extra content"
editor-list
save all
delete 2:1 5
show 1:2
log-show notes.txt
log-off notes.txt
log-on draft.txt
dir-tree
close notes.txt
close draft.txt
close extra.txt
exit
```

执行时若提示“文件已修改，是否保存？”，根据需要输入 `y/n`。跑完即可验证创建、编辑、保存、日志、目录树、多文件切换、退出持久化等所有行为。

- 理想结果：`show` 命令能看到 `第一行日志 (插入)` 和 `Line2第二行自动记录`；`log-show notes.txt` 会输出包含 `action=save`、`action=edit` 等事件的 `.notes.txt.log`；`editor-list` 会显示 `notes.txt`、`draft.txt`、`extra.txt` 且当前文件带 `*`，被修改的会标记 `[modified]`；`dir-tree` 输出包含 `notes.txt`、`draft.txt`、`extra.txt`；最后 `close` 时若文件修改过会询问是否保存，输入 `y` 后对应文件写入磁盘，`exit` 后重新启动可恢复 `.workspace_state` 中记录的会话。

## 自动化测试

```
python3 -m pytest
```

覆盖 `workspace`、`text_editor`、`logger`、命令调度等模块。每次修改后建议跑一次，确保行为符合实验文档。*** End Patch*** End Patch to=functions.apply_patch code:

