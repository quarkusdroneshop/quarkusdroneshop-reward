# 品質ゲートと ArgoCD によるリリース (reward)

品質ゲートを通ったイメージだけを、人の承認なしで、リリースします。通らなかったときは、人が判断して、ArgoCD で Sync します。

| パス | 内容 |
|---|---|
| `deploy/base/` | 本番扱いの `reward` (Deployment・Service・Route)。ArgoCD が管理する |
| `deploy/candidate/` | テスト専用の `reward-candidate`。Pipeline が起動し、DAST・E2E のあとで消す (ArgoCD の管理外) |
| `argocd/application.yaml` | ArgoCD の Application。自動 Sync は、設定しない |
| `argocd/rbac.yaml` | Pipeline が、Application を更新・Sync できるようにする |

## 流れ

1. Pipeline が、イメージを作り、**candidate** を起動して、テスト・DAST・レポートを実行する。
2. `argocd-release` が、品質ゲート (`target/test-report/release-gate.json` の `release_ok`) を読む。
   - 通ったとき: Application に、イメージの digest を設定して、Sync する (人の承認は、不要)。
   - 通らないとき: Application を OutOfSync のまま止める。レポート (注釈 `quarkusdroneshop.io/report-url`) を見て、ArgoCD の画面から Sync する。
3. candidate は、成功・失敗に関わらず、最後に消す。

## candidate の隔離

candidate は、本番の Kafka を**読みません** (すべての受信チャンネルを `-D` で無効にする)。書き込み先は、使い捨てのトピック (`<トピック>-candidate`) に変えます。
実際の注文を横取りして、二重に処理し、本番の下流に誤った結果を流さないためです。

## 導入 (クラスタごとに 1 回。クラスタを変更する作業)

1. OpenShift GitOps が入っていること。
2. `oc apply -f argocd/rbac.yaml`
3. `oc apply -f argocd/application.yaml`

**Application が無いと、`argocd-release` は、リリースをスキップします (アプリは、デプロイされません)。**
