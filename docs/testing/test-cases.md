# テストケース設計書

テストを「思いつきで書く」のではなく、技法で導いたケースとして管理するための表です。
**ブラックボックス**（仕様から導く）と **ホワイトボックス**（コードの分岐から導く）の両面で確認します。

## 前提

- **開発・本番の DB には書き込まない。** バックエンドのテストはインメモリ H2（PostgreSQL モード、本物の Flyway マイグレーション）だけを使う。PostgreSQL / Docker は不要。
- フロントエンドのテストは API を全てモックする。実サーバーには接続しない。
- E2E テストは行わない。

## 実行方法

| 対象 | コマンド | カバレッジ |
|---|---|---|
| バックエンド | `cd backend && ./gradlew test` | `build/reports/jacoco/test/html/index.html`（ビルドディレクトリは `build.gradle` の `buildDir` 設定に従う） |
| フロントエンド | `cd frontend && npm test` | `npm run test:coverage`（`frontend/coverage/`） |

カバレッジは **計測のみ**。基準値によるビルド失敗は設けず、「未通過の分岐を探す材料」として使う。

## 層ごとの担当と技法

| 層 | 主な技法 | 代表的なテスト |
|---|---|---|
| Controller（MockMvc） | 同値分割・境界値・デシジョンテーブル（認証 × 入力 × 権限） | `*ControllerTest` |
| Service（Mockito） | 分岐網羅・デシジョンテーブル・例外経路 | `*ServiceTest`, `AuthServiceDecisionTableTest` |
| Mapper（MyBatis + H2） | 同値分割・状態遷移・SQL の分岐・制約違反 | `*MapperTest`, `UserMapperSearchEdgeTest` |
| 結合（SpringBootTest + H2） | 状態遷移・シナリオ | `ApplicationIntegrationTest` |
| 入力検証（Bean Validation） | 同値分割・境界値 | `RequestValidationTest` |
| 例外 → HTTP 変換 | 全ハンドラの網羅 | `GlobalExceptionHandlerTest` |
| フロント Hook / API | 状態遷移・エラー推測 | `hooks.test.tsx`, `axiosInstance.test.ts` |
| フロント コンポーネント / ページ | 同値分割・境界値・状態遷移・デシジョンテーブル | `*.test.tsx`, `textInputBoundary.test.tsx` |

## ブラックボックス: ケース表

### 同値分割 + 境界値分析（入力検証）

テスト: `backend/.../validation/RequestValidationTest`（サーバー）、`frontend/src/components/textInputBoundary.test.tsx`（画面）

| 項目 | 有効 | 無効 / 境界 | 確認済み |
|---|---|---|---|
| username | 3〜50 文字、`[a-zA-Z0-9_]` | 2 / 51 文字、`-` 空白 `@` `.`、日本語、全角英数、空、空白のみ、null | ○ |
| displayName（登録） | 1〜100 文字 | 101 文字、空、空白のみ、null | ○ |
| email | 形式が正しい、255 文字まで | `@` なし、ローカル部なし、ドメインなし、空白入り、256 文字、空、null | ○ |
| password（登録） | 8〜128 文字 | 7 / 129 文字、空、空白 8 文字、null | ○ |
| ログイン email / password | 形式が正しい / 空でない | 不正形式、空、空白、null（パスワードは長さを検証しない） | ○ |
| refreshToken | 空でない | 空、空白、null | ○ |
| 投稿 / 投稿更新 / コメント本文 | 1〜280 文字、改行入り | 281 文字、空、半角・全角空白のみ、改行のみ、null | ○ |
| 絵文字を含む本文 | 280 コード単位まで | 絵文字 1 個は 2 と数える（UTF-16）。141 個で超過 | ○（現状の仕様として固定） |
| プロフィール displayName | 1〜100 文字 | 101 文字、空、空白のみ、null | ○ |
| プロフィール bio | null / 空 / 160 文字まで | 161 文字 | ○ |
| 画像 contentType | jpeg / png / gif / webp | svg, bmp, pdf, 大文字、前後空白、パラメータ付き、空、null | ○ |
| 画像 folder | `posts` / `avatars` | 大文字、`../posts`、末尾 `/`、空、null | ○ |
| 画面: 投稿作成・編集・コメント | 1〜280 文字で送信可 | 空・空白のみ・改行のみ・281 文字で送信不可 | ○（編集の空白のみは不具合 #1） |

### デシジョンテーブル

| 機能 | 条件 | 期待結果 | テスト | 確認済み |
|---|---|---|---|---|
| 登録 | username 重複 × email 重複 | 両方重複 → username の 409（先に判定）／ username のみ → 409／ email のみ → 409／ なし → 成功 | `AuthServiceDecisionTableTest`, `AuthServiceTest` | ○ |
| ログイン | email の有無 × パスワード一致 | 不明な email と誤パスワードで同じメッセージ（ユーザーの有無を推測させない）、トークン非発行 | `AuthServiceDecisionTableTest` | ○ |
| 投稿の編集・削除 | 認証 × 存在 × 所有者 | 401 / 404 / 403 / 200（PUT・DELETE とも 401 を確認） | `PostControllerTest`, `PostServiceTest` | ○ |
| フォロー | 自分自身 × 相手の存在 × 既フォロー | 400 / 404 / 409 / 200。解除は未フォローでも例外にならない（冪等） | `FollowControllerTest`, `FollowServiceTest` | ○ |
| いいね | 投稿の存在 × 既にいいね済み | 冪等（二重いいねしても 1 件） | `LikeServiceTest`, `ApplicationIntegrationTest` | ○ |
| Authorization ヘッダー | 形式 × トークン状態 | 正しい Bearer のみ認証。形式不正は未認証のまま、改ざん・別鍵・期限切れは 401 | `AuthorizationHeaderTest` | ○ |

### 状態遷移

| 対象 | 遷移 | テスト |
|---|---|---|
| リフレッシュトークン | 発行 → 使用（ローテーション）→ 旧トークン拒否 / 期限切れ / ログアウト後は拒否 | `RefreshTokenServiceTest`, `ApplicationIntegrationTest` |
| フォロー | 未フォロー → フォロー → 解除 → 再フォロー、件数が連動。相互フォローは独立 | `FollowLikeStateTransitionTest`, `FollowMapperTest`, `ApplicationIntegrationTest` |
| いいね | 未 → いいね → 取り消し → 再いいね、複数ユーザーの分は独立 | `FollowLikeStateTransitionTest`, `LikeMapperTest` |
| 投稿削除 | 投稿とコメント・いいねが CASCADE で消える | `PostMapperTest` |
| フロント 401 | 401 → リフレッシュ → 再試行 → 失敗でログアウト、同時 401 は 1 回にまとめる | `axiosInstance.test.ts` |
| フロント一覧 | 読み込み中 → 成功 / 空 / 次ページあり・なし | 各ページ・コンポーネントのテスト |

### エラー推測

| 入力 | 期待 | テスト |
|---|---|---|
| SQL 特殊文字（`'` `"` `\` `; DROP TABLE`）を検索語に | エラーにならず、データも壊れない | `UserMapperSearchEdgeTest` |
| 絵文字・全角の検索語 | 一致する | `UserMapperSearchEdgeTest` |
| 不正 JSON | 400 | `AuthControllerTest` |
| 内部情報（SQL・例外メッセージ）の漏洩 | 応答に含めない | `GlobalExceptionHandlerTest` |

## ホワイトボックス: カバレッジによる検算

### バックエンド（JaCoCo）

- 命令 93%、行 93%（392 / 422）、分岐 79%（54 / 68）。全 48 クラスが実行済み。
- 未通過の箇所と判断:

| 箇所 | 理由 | 対応 |
|---|---|---|
| `OpenApiConfig` | API 文書の設定で、`test` プロファイルでは無効 | 対象外（`OpenApiExportTest` が別途検証） |
| `SecurityConfig` の `accessDeniedHandler` | ロールによる認可ルールがなく、403 が発生する経路が存在しない（死んだコードの可能性） | 対象外。ロール導入時にテストする |
| `RaiseTimelineApplication.main` | 起動処理 | 対象外 |

- `GlobalExceptionHandler` は全ハンドラ（14 件）+ バリデーションの 3 分岐（通常 / 同一フィールド重複 / メッセージ null）を `GlobalExceptionHandlerTest` で通過。

### フロントエンド（Vitest + v8）

- 文 96.6%、分岐 95.9%、行 96.6%。
- 残りは `axiosInstance` の 1 行、`ProfilePage` の編集モーダル用プレースホルダー、`RegisterPage` の一部。型定義のみのファイルは対象外。

## 見つかった本番コードの不具合

テストでは `@Disabled` / `it.skip` にして理由を明記してある。修正したら有効化する。

| # | 内容 | 該当テスト |
|---|---|---|
| 1 | ~~`EditPostModal` が空白・改行だけの本文で「更新」を押せる（`CreatePostModal` は `trim()` している）。サーバーが 400 で拒否するが、画面にエラーは出ない~~ **修正済み #34** | `textInputBoundary.test.tsx` |
| 2 | ~~検索語の `%` と `_` が LIKE のワイルドカードとして働く~~ **修正済み #33** | `UserMapperSearchEdgeTest.wildcardsAreLiteral` |
| 3 | ~~パスの ID が数値でない場合に 400 ではなく 500 になる~~ **修正済み #32** | `PostControllerTest.updateNonNumericId` |
| 4 | ~~必須クエリ `q` がないと 400 ではなく 500 になる~~ **修正済み #32** | `UserControllerTest.searchMissingQuery` |
| 5 | ~~`CreatePostModal` の画像アップロード失敗、`AppLayout` のログアウト失敗が未処理の Promise 拒否になる~~ **修正済み #34** | `CreatePostModal.test.tsx`, `AppLayout.test.tsx` |
| 6 | ~~`ProfilePage` の投稿編集は非表示の `div` で、何も起こらない~~ **修正済み #35** | `ProfilePage.test.tsx` |
| 7 | ~~`HomePage` のタブで `border` と `borderBottom` を混在させ、React の警告が出る~~ **修正済み #35** | `HomePage.test.tsx` |
| 8 | ~~ログイン / 登録画面で、入力欄とラベルが関連付けられていない~~ **修正済み #35** | `LoginPage.test.tsx`, `RegisterPage.test.tsx` |

## ミューテーション確認（テストが本当に効くか）

本番コードの条件を一時的に壊し、対応するテストが落ちることを確認した（確認後は元に戻した）。

| 壊した箇所 | 結果 |
|---|---|
| username 下限 3→2 | 検出（テストが落ちた） |
| username 上限 50→51 | 検出（テストが落ちた） |
| username 形式を緩める | 検出（テストが落ちた） |
| password 下限 8→7 | 検出（テストが落ちた） |
| 投稿 上限 280→281 | 検出（テストが落ちた） |
| コメント 上限 280→281 | 検出（テストが落ちた） |
| bio 上限 160→161 | 検出（テストが落ちた） |
| folder 正規表現を緩める | 検出（テストが落ちた） |
| MIME に svg を許可 | 検出（テストが落ちた） |
| edited 判定 >1 → >=1 | 検出（テストが落ちた） |
| hasNext 判定 > → >= | 検出（テストが落ちた） |
| offset 計算 page*size | 検出（テストが落ちた） |
| 所有者チェックを外す | 検出（テストが落ちた） |
| 登録: username 重複を見ない | 検出（テストが落ちた） |
| ログイン: パスワード照合を外す | 検出（テストが落ちた） |
| JWT: Bearer 判定を緩める | 検出（テストが落ちた） |
| 検索: エスケープを外す(UserMapper.xml) | 検出（テストが落ちた） |
| 投稿画面 MAX 280→281 | 検出（テストが落ちた） |
| 編集画面 MAX 280→281 | 検出（テストが落ちた） |
| 編集画面 trim を外す | 検出（テストが落ちた） |
| コメント上限 280→281 | 検出（`CommentSection.test.tsx` のカウンタ表示のテストが落ちた） |
| 投稿画面 trim を外す | 検出（テストが落ちた） |
| プロフィール bio 上限 | 検出（テストが落ちた） |
| アップロード失敗の握りつぶしを外す | 検出（テストが落ちた） |

24 件中 24 件を検出した。

- コメント欄の「残り文字数 < 0 で送信不可」の判定は、入力欄の `maxLength=280` が先に超過を防ぐため、画面からは到達できない（保険のコード）。残り文字数の表示は `CommentSection.test.tsx` が確認している。
- フロントの「楽観的更新とロールバック」は実装自体がない（いいね・フォローは API 応答後に再取得する方式）ため、対象外。
