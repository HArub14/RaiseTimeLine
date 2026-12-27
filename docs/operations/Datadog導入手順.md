# Datadog 導入手順

> 関連：[ログ設計書](ログ設計書.md) ｜ [監視運用設計書](監視運用設計書.md)

**状態：未導入**。アプリはメトリクス送信の準備だけ済んでいる。以下の手順は実機で未確認のため、導入時に Datadog の公式ドキュメントと照らして確認する。

## 1. 全体像

| データ | 送り方 | アプリの準備 |
|---|---|---|
| メトリクス（JVM、HTTP、DB 接続プールなど） | アプリが API へ直接送る（Micrometer） | 済。環境変数で有効化 |
| ログ | Datadog Agent がログファイルを読む | JSON 出力は済。Agent の設定が必要 |
| トレース | Java の APM トレーサー | 未対応（必要になったら検討） |

## 2. 事前の確認

- 料金：Micrometer が送るメトリクスはカスタムメトリクスとして課金されうる。ログの取り込みと保持も課金される。最新の料金表を確認する
- サイト：契約したサイト（例：日本は `ap1.datadoghq.com`）を確認する
- 通信：EC2 がプライベートサブネットの場合、外向き 443 の経路（NAT ゲートウェイなど）が必要
- リソース：t2.micro（1GB）で Agent を動かす場合は、メモリの余裕を確認する

## 3. メトリクスを有効にする

`/etc/raise-timeline.env` に設定して再起動する。API キーはリポジトリに書かない。

```
SPRING_PROFILES_ACTIVE=prod
APP_ENV=prod
APP_VERSION=（デプロイする版）
DATADOG_ENABLED=true
DD_API_KEY=（API キー）
DATADOG_API_URI=https://api.ap1.datadoghq.com
```

すべてのメトリクスに `service`・`env`・`version` タグが付く。戻すときは `DATADOG_ENABLED=false` にして再起動する。

## 4. ログを収集する

1. EC2 に Datadog Agent を入れる
2. `/etc/datadog-agent/datadog.yaml` に `logs_enabled: true` と `site` を設定する
3. `/etc/datadog-agent/conf.d/raise-timeline.d/conf.yaml` を作る

```yaml
logs:
  - type: file
    path: /var/log/raise-timeline/app.log
    service: raisetimeline-backend
    source: java
    tags:
      - env:prod
```

4. Agent がログファイルを読めるように権限を付け、再起動する
5. `datadog-agent status` で読み取りを確認する

## 5. Datadog 側の設定

- ファセット：`requestId`、`userId`、`event`、`route`、`status`、`durationMs`。アクセスログの `status`（HTTP）はログの重要度と名前が重なるため、パイプラインで `http.status_code` に付け替える
- 除外フィルターと 1 日の取り込み上限を設定する
- Sensitive Data Scanner を有効にする
- モニター：[監視運用設計書](監視運用設計書.md)の A1〜A9 を移す。`requestId`・`userId` はメトリクスのタグにしない

## 6. 導入後の確認

- [ ] メトリクスが `service:raisetimeline-backend` で見える
- [ ] ログが JSON の項目として解析されている
- [ ] ログにパスワード、トークン、メールアドレスがない
- [ ] テスト用のモニターで通知が届く
