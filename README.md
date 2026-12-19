# MW Parts Lookup

Modern Warfare の銃に付けられるパーツ（スコープ・サプレッサー・マガジンなど）や、パーツを付けられる銃をチャットコマンド /mwparts で調べる。クライアント専用。

| Minecraft | バージョン | ソース |
|---|---|---|
| 1.10.2 | 1.0.0 | `1.10.2/` |

- modid: `mwparts`
- 配布jarのファイル名は常に `mwparts.jar`（Prismで同じMODとして上書きされるよう固定）。バージョンは `mcmod.info` で管理しています。
- 完成したjarは [Releases](../../releases) にあります。タグは `<Minecraftバージョン>-v<MODバージョン>`（例: `1.10.2-v1.0.0`）。

## フォルダ構成

```
<Minecraftバージョン>/
  src/main/java/       … Javaソース
  src/main/resources/  … mcmod.info・テクスチャ・モデル・言語ファイルなど
```

## ビルドについて

現在は Minecraft / Forge から作ったコンパイル用の部品を使って手元でビルドしています。これらは配布できないため、このリポジトリには含めていません。
ソースは Forge の通常のフォルダ構成（`src/main/java`・`src/main/resources`）に合わせてあるので、ForgeGradle のプロジェクトに入れてビルドすることもできます。

全MODの一覧は [dl47s-mods](https://github.com/DoLonaAnd/dl47s-mods) を見てください。

## ライセンス

MIT License
