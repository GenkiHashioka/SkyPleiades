# #9 Android プロジェクトを作る

作成：2026-11-29

## 目的

アプリを作り始めるための Android プロジェクトを用意し、ビルドして起動できる状態にする。

## やったこと

- Android Studio の Empty Activity のひな形から、Jetpack Compose のプロジェクトを作った（本人）
- `.gitignore` に、Gradle のキャッシュ、ビルドの成果物、`local.properties` などを除外する行を足した（Claude が下書き、本人が書き足した）
- ひな形に入っていた古いライブラリのバージョンを、最新に上げた。新しい Compose に合わせて、`compileSdk` を 37.2 にした（本人）
- Windows のユーザー環境変数 `JAVA_HOME` に、Android Studio に入っている Java を設定した（本人）
- ビルドとテストのコマンドを、`AGENTS.md` の 8 章に書いた（Claude が下書き、本人がレビュー）
- 実機を用意する時期を要件に書き足す件を、別の Issue として起票した（Claude が本文を下書き、本人が起票）

## 決めたこと

- **アプリ ID（`applicationId`）は `dev.genkichi.skypleiades`**：公開したあとは変えられないので、実名を外し、Zenn と同じハンドル `genkichi` とコード名 `skypleiades` にした。`SkyPleiades` は表示名ではなく、ずっとコード名として使う。GitHub では `genkichi` が取られていて `io.github.genkichi` は使えないので、`dev.` で始めた。`com.example` は Google Play が受け付けないので採らなかった
- **`minSdk` は 26（Android 8.0）**：締切の日時を扱う `java.time` と、通知チャンネル（`NotificationChannel`）がそのまま使えるため。Android Studio の初期値の 24 は、`java.time` を補う設定と、古い端末向けの分かれ道が要り、増える端末に見合わない。31 以上にしても、通知の許可（API 33 から）の分かれ道は残るので、楽になる分が小さい
- **`targetSdk` は 37 のまま、`compileSdk` だけ 37.2 に上げた**：新しい Compose が、API 37.1 以上でのビルドを求めたため。37.1 や 37.2 のような小さな更新は API を足すだけで、動き方のルールは変えない
- **`.idea/` は丸ごと外す**：開発するのは本人だけで、共有する相手がいない。Android Studio を更新するたびに中身が変わり、関係のない差分がコミットに混ざりやすい。コードの書き方は `.editorconfig` でそろえている
- **`JAVA_HOME` は、シェルの設定ファイルではなく Windows のユーザー環境変数に設定する**：VSCode のターミナルでも、Claude Code や Codex がコマンドを動かすときでも、同じ Java が使われるようにするため。`PATH` には Java を足していない。プロジェクトでは `gradlew` だけを使い、`java` をじかに打つ場面がないため
- **ライブラリの更新は、最初のコミットに含めた**：自分のコードがない今が、壊れるものがなくいちばん安い。別のコミットに分けるには古いバージョンに戻す必要があり、手間に見合わない
- **Android Studio が新しいファイルを自動で `git add` する設定は切った**：`local.properties` がコミットに入りかけたため。何をコミットに含めるかは、`git status` を見てから自分で選ぶ

## 途中で変えたこと

- **アプリ ID から実名を外した**：Claude は最初、GitHub のユーザー名（実名）を使った `io.github.<ユーザー名>.skypleiades` を推した。本人から実名は外したいと指摘があり、ハンドルを使う形にした
- **実機を用意する時期を、要件に書き足すことにした**：本人の端末は iPhone で、Android の実機がない。要件の「本人が毎日使う」が、エミュレータでは成り立たない。通知は、省電力の仕組み（Doze）による遅れなど、実機でないと確かめにくい。「通知の Issue（#11）を始めるまでに実機を用意する」を要件に書き足すことにし、別の Issue にした

## 学び

- `compileSdk`、`targetSdk`、`minSdk` は、それぞれ別の時点の話をしている。`compileSdk` はビルドするときに使える API、`targetSdk` は端末の Android がどのルールを当てはめるか、`minSdk` はインストールできるいちばん古いバージョン
- `targetSdk` は「どのルールまで知っているか」の宣言で、端末の Android のほうが、それを見て合わせにいく。たとえば Android 13 の端末は、`targetSdk` が 32 以下のアプリには、通知の許可の画面を代わりに出す
- 新しいライブラリが高い `compileSdk` を求めたとき、`targetSdk` を上げずに `compileSdk` だけを上げられる。動き方への対応を、別の時期に回せる
- いちばん上の `build.gradle.kts` の `apply false` は、プラグインを読み込むが、そこでは使わないという意味。消すと、いちばん上のプロジェクトも Android アプリとして扱われ、`compileSdk` がないと失敗する
- AGP 9 からは、Kotlin のコンパイルが AGP に組み込まれた。古いひな形にある `org.jetbrains.kotlin.android` のプラグインは要らない
- `gradlew` は `JAVA_HOME` で、`java` コマンドは `PATH` で Java を探す。`JAVA_HOME` を設定しても、`java --version` は動かない
- ホーム画面も、ほかのアプリの 1 つにすぎない。アプリの中身を知らないので、マニフェストの `MAIN` と `LAUNCHER` の `<intent-filter>` で入口を宣言しないと、アイコンが出ない
- Android 15（API 35）から、`targetSdk` が 35 以上のアプリは、端末の Android が強制的に画面の端まで広げる。`enableEdgeToEdge()` は、Android 14 以下の端末でも見た目をそろえるために残す
- Android Studio は、すでに `.gitignore` があると、自分のひな形の `.gitignore` を書き込まない。Android 用の除外の行は、自分で足す必要がある
- Windows で `core.filemode` が `false` だと、Git は `gradlew` の実行の印を読み取らない。`git add --chmod=+x gradlew` で付ける
- `git ls-files --others` は、まだ追跡していないファイルしか出さない。コミットや PR に入るものを確かめるには、`git diff --name-status main...HEAD` のように、実際に入る差分を見る

## 確認したこと

| 確認 | 結果 | 誰が |
|---|---|---|
| エミュレータで、空の画面のアプリが起動する（完了条件） | 「Hello Android!」が表示された。ライブラリを上げたあとも同じ | 本人が確認、Claude は報告を受けた |
| `./gradlew assembleDebug`、`test`、`connectedAndroidTest` | すべて `BUILD SUCCESSFUL`。ライブラリを上げたあとも同じ | 本人が実行、Claude は報告を受けた |
| `local.properties`、`.idea/`、`.gradle/` がコミットされない | `git check-ignore -v` で、3 つとも `.gitignore` の足した行で除外されていた | 本人が実行、Claude が出力を確認 |
| PR で入るファイルに、秘密情報や端末ごとの設定がない | `git diff --name-status main...HEAD` で、入るファイルを一覧にした。`local.properties`、`.idea/`、`.gradle/` などはなかった。差分の中身を `api key`、`secret`、`token`、`password`、`sdk.dir` で検索し、何も見つからなかった。`gradle.properties` と `gradle-daemon-jvm.properties` の中身も見た | Claude |
| アプリ ID、`namespace`、`minSdk`、`compileSdk` が決めた値になっている | `app/build.gradle.kts` で確かめた | Claude |
| `gradlew` が実行できるファイルとして登録されている | `git ls-files -s gradlew` が `100755` | Claude |
| アプリ ID と `minSdk` を、なぜそう決めたか説明できる（完了条件） | アプリ ID は「実名を避けてハンドルとコード名にした」、`minSdk` は「`java.time` と通知チャンネルを扱えるようにするため」と説明した。実名を避けるのが特に大事なのは公開後に変えられないから、という点は Claude が補った | 本人が説明、Claude が確認 |
| 主なファイルの役割を説明できる（完了条件） | `settings.gradle.kts`、`build.gradle.kts`、`libs.versions.toml`、`app/build.gradle.kts`、`AndroidManifest.xml`、`MainActivity.kt` について、それぞれ質問に答えた。`targetSdk` と `MAIN` / `LAUNCHER` は、Claude が説明し直した | 本人が説明、Claude が確認 |
| `/codex:review --base main` | 指摘 1 件（P2）を採用した。秘密情報の確認を `git ls-files --others` で記録していたが、`git add` 済みのファイルを見落とす方法だった。PR で入る差分で確かめ直し、上の行を直した | 本人が実行、Claude が解説 |
| `apply false` を消すと失敗する | 実際に消して、AGP が `apply false` を勧めるエラーを確かめた | 本人が実行、Claude が出力を解説 |
| `innerPadding` を外すと、文字がステータスバーと重なる | 実際に外して起動し、見比べた | 本人 |

## つまずいたこと

- **VSCode のターミナルで `./gradlew` が `JAVA_HOME is not set` で失敗した**：Android Studio のターミナルでは、Android Studio が Java の場所を渡しているので動いていた。`setx` で Windows のユーザー環境変数に設定し、VSCode を開き直して直した
- **ライブラリを上げたら、`checkDebugAarMetadata` で失敗した**：Compose 1.13.0 が、API 37.1 以上でのビルドを求めた。SDK Manager で `android-37.2` を入れ、`compileSdk` に `minorApiLevel = 2` を足して直した
- **Claude の説明が詰め込みすぎた**：`targetSdk` の説明に、`minSdk` の側の話（`Build.VERSION.SDK_INT` での分かれ道）を混ぜ、分かりにくくなった。3 つを分けて説明し直した

## 残したこと

- 実機を用意する時期を要件に書き足す：別の Issue
- `release` ビルドの `optimization { packageScope = ... }` の細かい意味：公開の準備をするとき（要確認）
- バックアップの設定（`allowBackup`、`backup_rules.xml` など）の見直し：データベースを作るとき
- テストの計画と結果の文書の置き場所：最初にテストを書く Issue（#4 から持ち越し）

## ブログ題材候補

- **`compileSdk` と `targetSdk` は何が違うのか：新しい Compose が compileSdk 37.1 を求めた話**
  - ライブラリの更新で実際に出たエラーを入口に、3 つの SDK のバージョンの役割と、`targetSdk` を据え置いて `compileSdk` だけ上げる理由
- **アプリ ID に実名を入れない：公開後に変えられない値の決め方**
  - 逆ドメイン名の慣例、`io.github` が使えないときの `dev.<ハンドル>`、`com.example` が使えない理由
- **既存のリポジトリに Android プロジェクトを作るときの落とし穴**
  - Android Studio が `.gitignore` を書き込まない、自動の `git add` で `local.properties` が入りかける、Windows で `gradlew` の実行の印が付かない
