>>>>> lang=en
## Unreleased — 0.9.0 preparation

- Add native and standalone pure editing by textual path or literal segments: source splicing, preserved container forms, minimal readability transitions, comment protection, byte-identical no-op and semantic verification.
- Apply 0.9 source diagnostics and the pinned 412-case conformance corpus, including 72 diagnostic fixtures with raw UTF-8 byte locations and EOF opener spans.
- Native uses the immutable 0.9.0-candidate core pinned to its exact git revision, with C ABI 2; pure remains independent of native binaries. Package versions move to 0.9.0 in this candidate; nothing is published yet.

### Documentation

- Expand README examples for dotted and literal-key paths, mixed arrays, String/Integer identity, multiline unfolding, byte-identical no-op and BOM/CRLF/EOF preservation. Clarify 0.9 byte diagnostics, safe refusal, ABI 2 and standalone pure usage; these additions are part of the 0.9.0 candidate and are not published yet.

>>>>> lang=ru
## Ещё не выпущено — подготовка 0.9.0

- Добавлено редактирование по текстовому пути или буквальным сегментам в native- и самостоятельном pure-backend: source splice, сохранение форм контейнеров, минимальные переходы читаемости, защита комментариев, byte-identical no-op и семантическая проверка.
- Применена диагностика исходника 0.9 и закреплён corpus из 412 фикстур, включая 72 диагностические фикстуры с позициями сырых байтов UTF-8 и EOF spans от opener.
- Native использует immutable ядро кандидата 0.9.0, закреплённое за точной git-ревизией, и C ABI 2; pure не требует native-бинарников. Версии пакетов в этом кандидате переходят к 0.9.0; публикация ещё не выполнена.

### Документация

- Дополнены примеры README: dotted-пути и буквальные ключи, смешанные массивы, различие String/Integer, раскрытие многострочной замены, побайтовый no-op и сохранение BOM/CRLF/EOF. Уточнены байтовая диагностика 0.9, безопасные отказы, ABI 2 и самостоятельный pure-бэкенд; дополнения входят в кандидат 0.9.0 и ещё не опубликованы.

>>>>> lang=zh
## 尚未发布 — 0.9.0 准备

- 新增原生及独立纯实现的路径编辑，支持点分文本或字面路径段：源文本拼接、保留容器形式、最小可读性展开、注释保护、逐字节 no-op 及语义验证。
- 应用 0.9 源诊断及固定的 412 个一致性 fixture，包括 72 个诊断 fixture，检查原始 UTF-8 字节位置及从起始标记到 EOF 的区间。
- 原生后端使用固定到确切 git 修订版的不可变 0.9.0 候选核心及 C ABI 2；纯实现不需要原生二进制。包版本在此候选版本中更新为 0.9.0；尚未发布。

### 文档

- 扩展 README 示例：点分路径与字面键、混合数组、String/Integer 区别、多行展开、逐字节 no-op 及 BOM/CRLF/EOF 保留。明确 0.9 字节诊断、安全拒绝、ABI 2 和独立纯实现用法；这些新增功能属于 0.9.0 候选版本，尚未发布。

