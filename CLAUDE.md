# Claude Code 開発ルール

このファイルに記載されたルールは **すべての作業において厳守** すること。
例外なく、いかなる変更・追加・修正においても以下の手順に従うこと。

---

## 必須ワークフロー

### ステップ 1: Issue を先に作る

**コード変更・機能追加・バグ修正・ドキュメント更新のいかなる作業も、GitHub Issue を先に作成すること。**

```bash
gh issue create --title "[種別] 作業内容" --body "## 背景\n\n## やること\n\n## 受け入れ条件\n- [ ] "
```

Issue 番号を必ず控えること（ブランチ名・PR に使用する）。

---

### ステップ 2: ブランチを作る

**main ブランチへの直接コミット・push は絶対に禁止。**

```bash
git checkout -b {prefix}/{Issue番号}-{内容（英語・ハイフン区切り）}
```

#### ブランチ命名規則

| 種別 | プレフィックス | 例 |
|------|--------------|-----|
| 機能追加 | `feature/` | `feature/42-add-timeline` |
| バグ修正 | `fix/` | `fix/15-fix-login-error` |
| ドキュメント | `docs/` | `docs/8-update-api-spec` |
| リファクタリング | `refactor/` | `refactor/22-extract-post-service` |
| テスト追加 | `test/` | `test/30-add-post-unit-tests` |
| 設定・インフラ | `chore/` | `chore/5-setup-docker` |

---

### ステップ 3: コミットする

Conventional Commits 形式でコミットメッセージを書くこと。

```
{type}: {変更内容の要約}

{詳細（任意）}
```

| type | 用途 |
|------|------|
| `feat` | 機能追加 |
| `fix` | バグ修正 |
| `docs` | ドキュメント |
| `refactor` | リファクタリング |
| `test` | テスト |
| `chore` | 設定・インフラ |

---

### ステップ 4: Pull Request を作る

```bash
git push origin {ブランチ名}
gh pr create --title "{type}: {変更内容の要約} #{Issue番号}" --body "..."
```

**PR に必須の要素：**
- タイトル末尾に `#Issue番号`（例: `feat: タイムライン機能を追加 #42`）
- ボディに `Closes #42`（マージ時に Issue が自動クローズされる）

---

## サーバー起動ルール

### ポート競合時の対処

**サーバーを起動する前にポートが使用中の場合は、必ずそのプロセスを停止してから指定ポートで起動すること。別のポートで代替起動することは禁止。**

#### 指定ポート一覧

| サービス | ポート | 確認・停止コマンド（PowerShell） |
|---------|--------|-------------------------------|
| Backend (Spring Boot) | 8080 | `netstat -ano \| findstr :8080` → `Stop-Process -Id {PID} -Force` |
| Frontend (Vite) | 5173 | `netstat -ano \| findstr :5173` → `Stop-Process -Id {PID} -Force` |
| PostgreSQL (Docker) | 5432 | `docker compose down` してから `docker compose up -d` |

#### 手順

```
1. サーバー起動前に使用ポートを確認する
2. 競合プロセスがあれば Stop-Process で停止する
3. 指定ポートで起動する
4. 別のポート（例：8081, 5174）での起動は絶対に行わない
```

---

## 禁止事項

| 禁止 | 理由 |
|------|------|
| `git push origin main` | main への直接 push 禁止 |
| Issue なしで作業開始 | トレーサビリティの確保 |
| PR なしで main にマージ | レビュープロセスを通すため |
| `git push --force` | 履歴の破壊防止 |

---

## 一連のワークフロー（まとめ）

```
1. gh issue create          # Issue を作成
2. gh issue list            # Issue 番号を確認
3. git checkout -b feature/{番号}-{内容}  # ブランチ作成
4. （実装・コミット）
5. git push origin feature/{番号}-{内容}
6. gh pr create             # PR を作成（Closes #番号 を含める）
7. gh pr merge              # マージ
```

---

## テストの実行

PR・main への push で GitHub Actions（`.github/workflows/test.yml`）が自動でテストを実行する。**PR を出す前に手元でも実行し、全て成功させること。**

| 対象 | コマンド |
|------|---------|
| Backend | `cd backend && ./gradlew test`（H2 のみ使用。PostgreSQL・Docker は不要） |
| Frontend | `cd frontend && npm test`（型チェックを含む確認は `npm run build`） |

- テストは開発・本番の DB に接続しない（Backend は H2、Frontend は API をモック）。
- ケース設計と見つかった不具合は `docs/testing/test-cases.md` を参照。
