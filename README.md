# YouTube Shield (試作版 0.1.0)

Android Studio用の最小構成プロジェクトです。GitHub ActionsでDebug APKを自動ビルドします。

## 機能
- WebViewでYouTubeウェブ版を表示
- 既知の広告・トラッキング用ホストへのリクエストを遮断
- 戻る／YouTubeを開くボタン
- 遮断リクエスト数の表示

## ビルド
GitHubのActionsタブで最新の「Android APK」ワークフローを開き、成功した実行のArtifactsから `YouTubeShield-debug-apk` をダウンロードしてください。

## 制限
広告の完全ブロックは保証しません。YouTubeは広告と動画本編を同じ配信ホストから配信する場合があり、ドメイン遮断では広告だけを安全に識別できません。YouTube公式Androidアプリ内の広告には適用されません。WebViewのログイン・再生互換性やYouTube側の仕様変更により動作が変わる場合があります。

この試作アプリは独自サーバーへ閲覧履歴を送信しません。WebViewのCookieは端末側に保存されます。
