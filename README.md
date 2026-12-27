# RaiseTimeLine

受験生・個人ユーザーが投稿・コメント・いいねを通じてつながる Twitter/X ライクな SNS アプリケーション。  
テキスト投稿（最大 280 字）・画像投稿（最大 4 枚）・フォロー機能を備え、全体タイムラインとフォロー中タイムラインの 2 種類を提供する。

---

## 目次

- [概要](#概要)
- [主な機能](#主な機能)
- [技術スタック](#技術スタック)
- [アーキテクチャ](#アーキテクチャ)
- [開発環境セットアップ](#開発環境セットアップ)
- [プロジェクト構成](#プロジェクト構成)
- [ドキュメント一覧](#ドキュメント一覧)
- [非機能要件](#非機能要件)

---

## 概要

| 項目 | 内容 |
|------|------|
| プロジェクト名 | RaiseTimeLine |
| ステータス | 開発中 |
| バックエンド | Spring Boot 4.1.2 (Java 25) |
| フロントエンド | React 18.3.1 + TypeScript 5.6.3 |
| データベース | PostgreSQL 16 |
| 画像ストレージ | AWS S3 |
| ターゲットユーザー | 受験生・個人ユーザー（複数ユーザー想定） |
| 目的 | 学習用 SNS アプリの設計・実装を通じたフルスタック開発の習得 |

---

## 主な機能

| # | 機能 | 優先度 | 説明 |
|---|------|--------|------|
| F01 | ユーザー登録・認証 | Must | 新規登録・ログイン（JWT）・ログアウト |
| F02 | タイムライン・投稿 | Must | 全体 / フォロー中の 2 種類、投稿作成・編集・削除（280 字制限） |
| F03 | コメント | Must | 投稿へのコメント投稿・削除、コメント数表示 |
| F04 | いいね | Must | トグル式、いいね数・状態（済み/未）の表示 |
| F05 | 画像投稿 | Must | 最大 4 枚添付、AWS S3 保存、タイムラインでのグリッド表示 |
| F06 | プロフィール | Must | 基本情報表示・編集（表示名・自己紹介・プロフィール画像） |
| F07 | フォロー | Must | フォロー追加・解除、フォロー数・フォロワー数表示、一覧表示 |
| F08 | ユーザー検索 | Must | username / 表示名での部分一致検索、投稿からプロフィールへ遷移 |

詳細：[docs/機能一覧.md](docs/機能一覧.md) ｜ [docs/機能定義書/](docs/機能定義書/)

---

## 技術スタック

### フロントエンド

| 技術 | バージョン | 用途 |
|------|-----------|------|
| React | 18.3.1 | UI フレームワーク |
| TypeScript | 5.6.3 | 型安全な開発 |
| Vite | 5.4.11 | ビルドツール・開発サーバー |
| React Router | 6.28.0 | クライアントサイドルーティング |
| TanStack Query | 5.62.3 | サーバー状態管理・API キャッシュ |
| Axios | 1.7.9 | HTTP クライアント |
| Tailwind CSS | 3.4.16 | スタイリング |

### バックエンド

| 技術 | バージョン | 用途 |
|------|-----------|------|
| Java | 25 (LTS) | プログラミング言語 |
| Spring Boot | 4.1.2 | アプリケーションフレームワーク |
| Spring Web | — | REST API |
| Spring Data JPA | — | ORM（Hibernate） |
| Spring Security | — | 認証・認可 |
| JWT（jjwt） | 0.12.x | ステートレストークン認証 |
| Lombok | — | ボイラープレート削減 |
| Gradle | 9.8.2 | ビルドツール |

### データベース・ストレージ・インフラ

| 技術 | バージョン | 用途 |
|------|-----------|------|
| PostgreSQL | 16 (alpine) | リレーショナル DB |
| Flyway | (Spring Boot 管理) | DB マイグレーション |
| AWS S3 | — | 画像ファイル保存（投稿画像・プロフィール画像） |
| AWS SDK for Java v2 | — | Spring Boot から S3 を操作 |
| AWS EC2 (t2.micro) | — | アプリサーバー（本番予定） |
| AWS RDS PostgreSQL 16 (db.t3.micro) | — | データベース（本番予定） |
| AWS ALB | — | ロードバランサー（本番予定） |
| Nginx | — | リバースプロキシ・静的ファイル配信 |
| Docker Compose | — | ローカル開発環境 |
| Terraform | — | インフラ IaC（AWS リソース管理） |

詳細：[docs/技術スタック.md](docs/技術スタック.md)

---

## アーキテクチャ

### 本番環境（AWS）

```
[ブラウザ]
    │ HTTPS (port 443)
    ▼
[ALB (Application Load Balancer)]
    │ HTTP (port 80)
    ▼
[Nginx on EC2 (t2.micro)] ───────────────────────────────────
    │                                                        │
    │ /api/*  (reverse proxy to Spring Boot)                 │ /  (static files)
    ▼                                                        ▼
[Spring Boot (port 8080, systemd)]             [React SPA (dist/)]
    │                                          /opt/app/frontend/
    ├─ JDBC (port 5432, private subnet)
    │       ▼
    │  [RDS PostgreSQL 16]
    │  (db.t3.micro)
    │
    └─ AWS SDK (HTTPS)
            ▼
       [AWS S3]
       画像ファイル保存・Pre-signed URL で配信
```

すべて AWS ap-northeast-1（東京）リージョンで稼働予定（AWS 採用は未確定）。  
詳細：[docs/インフラ構成.md](docs/インフラ構成.md)

### ローカル開発環境

```
[ブラウザ]  →  [React SPA (Vite :5173)]  →  [Spring Boot (:8080)]  →  [PostgreSQL (Docker :5432)]
                                                      │
                                                      └──→  [AWS S3（画像アップロード）]
```

---

## 開発環境セットアップ

### 前提条件

| ツール | バージョン |
|--------|-----------|
| Java | 25 (LTS) |
| Node.js | 20.x 以上 |
| Docker / Docker Compose | 最新安定版 |
| AWS CLI | 最新安定版（S3 利用時） |

### 1. リポジトリのクローン

```bash
git clone https://github.com/HArub14/RaiseTimeLine.git
cd RaiseTimeLine
```

### 2. データベース起動

```bash
docker compose up -d
```

PostgreSQL が `localhost:5432` で起動します。

### 3. バックエンド起動

```bash
cd backend
./gradlew bootRun
```

`http://localhost:8080` で API が起動します。

### 4. フロントエンド起動

```bash
cd frontend
npm install
npm run dev
```

`http://localhost:5173` でアプリが開きます。

---

## API 仕様書

コードから自動生成します（springdoc-openapi）。

| 用途 | 場所 |
|------|------|
| ブラウザで閲覧・試し打ち | `./gradlew bootRun` で起動して http://localhost:8080/swagger-ui.html |
| ファイルで参照 | [docs/api/openapi.yaml](docs/api/openapi.yaml) |

認証が必要な API は、`POST /api/auth/login` で取得した `accessToken` を画面右上の「Authorize」に入力して試します。

API を変更したら仕様書を再生成し、コードと一緒にコミットしてください。

```bash
docker compose up -d        # PostgreSQL が必要
cd backend
./gradlew generateOpenApi   # 8080 番ポートを使うため、bootRun 中なら先に停止する
```

API ドキュメントは `bootRun` のときだけ公開されます。jar で起動する場合は、環境変数 `APP_API_DOCS_ENABLED=true` を指定しない限り公開されません。

---

## プロジェクト構成

```
RaiseTimeLine/
├── backend/                  # Spring Boot アプリ
│   ├── src/
│   │   ├── main/java/        # ソースコード
│   │   │   ├── controller/   # REST コントローラー
│   │   │   ├── service/      # ビジネスロジック
│   │   │   ├── repository/   # JPA リポジトリ
│   │   │   ├── entity/       # JPA エンティティ
│   │   │   ├── dto/          # リクエスト・レスポンス DTO
│   │   │   └── security/     # JWT フィルター・Spring Security 設定
│   │   └── main/resources/
│   │       ├── application.yml
│   │       └── db/migration/ # Flyway マイグレーションファイル
│   └── build.gradle.kts
├── frontend/                 # React SPA
│   ├── src/
│   │   ├── components/       # UI コンポーネント（PostCard, CommentList 等）
│   │   ├── pages/            # ページコンポーネント（Timeline, Profile 等）
│   │   ├── hooks/            # カスタムフック（TanStack Query）
│   │   ├── api/              # Axios インスタンス・API 呼び出し関数
│   │   ├── context/          # 認証コンテキスト（AuthContext）
│   │   └── main.tsx
│   ├── package.json
│   └── vite.config.ts
├── terraform/                # AWS インフラ定義（IaC）
│   ├── main.tf               # プロバイダー設定
│   ├── variables.tf          # 変数定義
│   ├── vpc.tf                # VPC・サブネット
│   ├── security_groups.tf    # セキュリティグループ
│   ├── alb.tf                # ALB・ターゲットグループ
│   ├── ec2.tf                # EC2 インスタンス
│   ├── rds.tf                # RDS PostgreSQL
│   ├── s3.tf                 # S3 バケット
│   ├── outputs.tf            # 出力値
│   └── terraform.tfvars.example  # 変数テンプレート
├── docs/                     # 要件定義・設計ドキュメント
│   ├── 機能一覧.md
│   ├── データベース設計.md
│   ├── 画面設計.md
│   ├── 技術スタック.md
│   ├── インフラ構成.md
│   ├── operations/           # ログ・監視・障害対応の設計書
│   └── 機能定義書/
│       ├── F01_ユーザー登録認証.md
│       ├── F02_タイムライン.md
│       ├── F03_コメント.md
│       ├── F04_いいね.md
│       ├── F05_画像投稿.md
│       ├── F06_プロフィール.md
│       ├── F07_フォロー.md
│       └── F08_ユーザー検索.md
├── .claude/                  # Claude Code 設定・スキル
│   ├── settings.json
│   └── skills/
├── docker-compose.yml        # ローカル PostgreSQL
├── CLAUDE.md                 # Claude Code 開発ルール
└── README.md
```

---

## ドキュメント一覧

| ドキュメント | 内容 |
|------------|------|
| [docs/api/openapi.yaml](docs/api/openapi.yaml) | API 使用書（OpenAPI 形式・自動生成） |
| [docs/機能一覧.md](docs/機能一覧.md) | 全機能の一覧・優先度・機能定義書へのリンク |
| [docs/機能定義書/](docs/機能定義書/) | 各機能の詳細仕様（F01〜F08）・API エンドポイント定義 |
| [docs/画面設計.md](docs/画面設計.md) | 画面一覧（11 画面）・遷移図・各画面の表示要素・操作フロー |
| [docs/データベース設計.md](docs/データベース設計.md) | ER 図・6 テーブル定義・インデックス設計 |
| [docs/技術スタック.md](docs/技術スタック.md) | 使用技術・バージョン・選定理由 |
| [docs/インフラ構成.md](docs/インフラ構成.md) | AWS インフラ構成図・VPC 設計・SG・S3 バケット設計 |
| [docs/operations/ログ設計書.md](docs/operations/ログ設計書.md) | 構造化ログの形式・項目・イベント・出力禁止情報 |
| [docs/operations/監視運用設計書.md](docs/operations/監視運用設計書.md) | SLO・監視項目・アラート・定期作業 |
| [docs/operations/障害対応手順書.md](docs/operations/障害対応手順書.md) | 重要度・対応の流れ・症状別の手順・振り返り |
| [docs/operations/Datadog導入手順.md](docs/operations/Datadog導入手順.md) | Datadog を有効にする手順（未導入） |

---

## 非機能要件

| 項目 | 要件 |
|------|------|
| パフォーマンス | タイムライン表示 2 秒以内 |
| セキュリティ | JWT 認証必須（有効期限 24 時間）、HTTPS 通信、パスワード BCrypt ハッシュ化 |
| 文字数制限 | 投稿・コメント共通 280 字 |
| 画像制限 | 1 投稿につき最大 4 枚、1 枚あたり最大 5 MB、JPEG / PNG / GIF のみ |
| ページネーション | 1 ページ 20 件（タイムライン・検索結果・コメント） |
| 対応ブラウザ | Chrome / Safari 最新 2 バージョン |
| データ整合性 | いいね・フォローの二重登録は DB UNIQUE 制約で防止 |
| 自己フォロー禁止 | `follows` テーブルの CHECK 制約でデータベースレベルで防止 |

---

最終更新：2026-12-10
