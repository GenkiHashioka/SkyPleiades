# 基本設計書

SkyPleiades の、複数の機能にまたがる設計を書く。機能ごとの画面、データ、動きは、[詳細設計書](design/)に書く。何を作るかは[要件](requirements.md)に、なぜそう決めたかは [ADR](decisions/README.md) と journal に書く。

## 1. 層の全体像

Google のアプリ アーキテクチャ ガイド（https://developer.android.com/topic/architecture ）の「Recommended app architecture」に沿い、画面の層（UI layer）とデータの層（Data layer）の 2 つに分ける。ドメイン層（UseCase）は置かない。決めた理由は [ADR 0004](decisions/0004-ui-and-data-layers-with-repository.md)。

```
画面の層     画面（Composable） ⇄ ViewModel
                                    ↓↑
データの層                      Repository
                                    ↓↑
                          Room（DAO → データベース）
```

| 部品 | 責任 |
|---|---|
| 画面（`@Composable` の関数） | ViewModel から受け取った状態を描く。押されたことなどの操作を ViewModel に伝える |
| ViewModel（`ViewModel`） | 画面ごとの状態を持つ。画面の回転などで画面が作り直されても、状態を保つ。操作を受けて、Repository を呼ぶ |
| Repository | データの層の入口。画面の層は、Repository だけを通してデータを読み書きする。受付の保存に伴う処理（通知の予約など）も、ここにまとめる |
| DAO（`@Dao`） | データベースを読み書きする窓口。読み出した値は Flow で返し、データが変わるたびに新しい値を届ける。Repository からだけ呼ぶ |

パッケージは、層ごとに分ける。`data` の中は、まだ分けない。

| パッケージ | 中身 |
|---|---|
| `dev.genkichi.skypleiades.data` | データの層。Entity、型の変換係、DAO、データベース、Repository、Repository が投げる例外 |
| `dev.genkichi.skypleiades.ui` | 画面の層。画面と ViewModel |
| `dev.genkichi.skypleiades.ui.theme` | 色、文字、テーマ |

### 1.1 部品の作り方と渡し方

部品は、使う側が自分で作らず、作られたものを外から受け取る（依存性の注入）。作って渡すのは、手で書いた部品の置き場が受け持つ。決めた理由は [ADR 0008](decisions/0008-manual-dependency-injection.md)。

| クラス | パッケージ | 役割 |
|---|---|---|
| `SkyPleiadesApplication` | `dev.genkichi.skypleiades` | アプリ全体を表すクラス。`Application` を継承する。部品の置き場（`AppContainer`）を 1 つ持つ |
| `AppContainer` | `dev.genkichi.skypleiades` | データベースと Repository を作り、持つ。どれも初めて使われたときに 1 回だけ作る |

`SkyPleiadesApplication` は、次のように作る。

- `AppContainer` を、読み取り専用のプロパティ（`appContainer`）で持つ。初めて使われたときに 1 回だけ作り、外から使えるようにする
- `AppContainer` には、アプリ全体の `Context` として、自分自身を渡す
- `AndroidManifest.xml` の `<application>` の `android:name` に、`.SkyPleiadesApplication` を指定する

`AppContainer` は、次の部品を持つ。

| 部品 | プロパティ | 型 | `AppContainer` の外から使えるか |
|---|---|---|---|
| データベース | `database` | `SkyPleiadesDatabase` | 使えない（`private`） |
| 受付の Repository | `ticketSaleRepository` | `TicketSaleRepository` | 使える |

- `AppContainer` は、コンストラクタでアプリ全体の `Context`（`applicationContext`）を受け取る
- データベースの作り方（ファイルの名前とドライバー）を知っているのは、`AppContainer` だけにする。ドライバーは、省略せずに指定する
- 型の変換係は、データベースのクラス（`SkyPleiadesDatabase`）の `@ColumnTypeConverters` で指定する
- Repository は、コンストラクタで DAO を受け取る

ViewModel は、次のように作る。

- ViewModel は、使う Repository をコンストラクタで受け取る
- アプリが裏で止められても残したい値は、`SavedStateHandle` に預ける。`SavedStateHandle` は、factory の中で `createSavedStateHandle()` で作り、ViewModel のコンストラクタに渡す
- キーボードで打つ文字は、ViewModel の中の `TextFieldState` で持つ。同じ画面で入力する、文字のほかの値は、`mutableStateOf` で持つ
- 画面には、文字は `TextFieldState` のまま、ほかの状態は `StateFlow` で渡す
- ViewModel を作る係（factory。`ViewModelProvider.Factory`）は、各 ViewModel の `companion object` に、`Factory` という名前のプロパティで置く。`viewModelFactory` と `initializer` で書く
- factory は、作るときに使える情報（`CreationExtras`）から、`APPLICATION_KEY` でアプリ全体のオブジェクトを取り出し、`SkyPleiadesApplication` に変換する。その `appContainer` から Repository を取り出し、ViewModel のコンストラクタに渡す
- 作るときに受付の `id` などの値が要る ViewModel では、`Factory` の代わりに、その値を受け取って factory を返す関数（`createFactory`）を `companion object` に置く
- 画面は、`viewModel(factory = <ViewModel のクラス>.Factory)` か `viewModel(factory = <ViewModel のクラス>.createFactory(<値>))` で ViewModel を受け取る。画面の中で、ViewModel のコンストラクタを直接呼ばない

画面は、2 つの `@Composable` の関数に分けて作る。

| 関数 | 名前 | 役割 |
|---|---|---|
| ViewModel とつなぐ関数 | `<画面>Route` | 引数の既定の値で ViewModel を受け取る。ViewModel の状態を `collectAsStateWithLifecycle()` で取り出し、描く関数に渡す |
| 描く関数 | `<画面>Screen` | 引数で受け取った状態を描く。ViewModel を引数に取らない |

- 2 つの関数は、同じファイル（`<画面>Screen.kt`）に置く
- 画面の状態は `<画面>UiState.kt`、ViewModel は `<画面>ViewModel.kt` に置く
- 画面を移るきっかけになる結果（保存できたなど）は、ViewModel の状態で伝える。ViewModel とつなぐ関数が、その状態を `LaunchedEffect` で見て、引数の関数（`onSaved` など）を呼ぶ
- 描く関数は、画面の枠（`Scaffold`）を 1 つ持つ。上のバー、画面の下のボタン、画面の下のメッセージ（Snackbar）は、この枠に入れる
- 枠から渡される余白（`innerPadding`）を、枠の中身に付ける
- `MainActivity` は、テーマ（`SkyPleiadesTheme`）の中で `SkyPleiadesNavigation`（3.1）を呼ぶ。枠は持たない
- 状態を `sealed interface` で表す画面では、`when` で状態ごとに描き分け、`else` を書かない
- 描く関数には、画面に出すものが変わる状態ごとに、プレビュー（`@Preview`）を置く。プレビューは、`<画面>Screen.kt` の中に `private` な関数で置く

### 1.2 守る考え方

- **関心の分離**：描く、状態を持つ、保存する、を別のコードに分ける。画面と ViewModel は、データベースを知らない
- **単一の情報源（Single Source of Truth）**：受付の正しい値は、データベースにだけ置く。画面や ViewModel は、データベースから流れてきた値を表示に使う
- **単方向データフロー（UDF）**：状態は ViewModel から画面へ、操作は画面から ViewModel へ、の一方通行にする。キーボードで打つ文字だけは例外で、画面の欄が、ViewModel の `TextFieldState` を直接書き換える。保存したデータを書き換えるのは、ViewModel から呼ばれた Repository だけにする

## 2. データベースの全体

データは端末の中のデータベースに保存する（要件 4 章）。Room 3 系（`androidx.room3`）を使う。決めた理由は [ADR 0007](decisions/0007-room-3.md)。

### 2.1 データベース

| 項目 | 値 |
|---|---|
| クラス | `SkyPleiadesDatabase`（`RoomDatabase` を継承する） |
| ファイルの名前 | `skypleiades.db` |
| バージョン | 1 |
| 持つ表 | 受付（`TicketSale`） |
| 型の変換係 | `InstantConverter` |
| ドライバー | `AndroidSQLiteDriver` |
| スキーマの書き出し先 | `app/schemas/`。リポジトリにコミットする |

- データベースは、アプリの中に 1 つだけ作る
- 表の形を変えるときは、バージョンを 1 つ上げ、古い形から新しい形へ移す手順（マイグレーション）を用意する

### 2.2 表の一覧

| 表 | 中身 | 詳細 |
|---|---|---|
| 受付（`ticket_sales`） | 受付の 1 件ずつ | [受付の詳細設計書](design/ticket-sale.md) |

### 2.3 表をまたぐ決めごと

- **日時は `kotlin.time.Instant`（時差に左右されない、世界共通の 1 つの時点）で持つ。** Entity、型の変換係、DAO、Repository、ViewModel で使う。今の時刻は `Clock.System.now()`（`kotlin.time.Clock`）で取る。決めた理由は [ADR 0005](decisions/0005-store-datetimes-as-instant.md)
  - データベースには、1970 年からのミリ秒の数値で保存し、Room の型の変換係（`@ColumnTypeConverter`）で変換する
  - 入力は端末のタイムゾーンで受け取って `Instant` に直し、表示するときは端末のタイムゾーンに直す。タイムゾーンの扱いは、画面の側で `java.time` に変換して行う
- **入力の決まり（必須かどうかなど）が条件によって変わる列は、`NULL` を許す。** 条件つきの決まりは、データベースではなく、入力を確かめる処理で守る

## 3. 画面の移り方

Jetpack Navigation 3 を使い、今までに開いた画面の履歴（バックスタック）を、アプリの側で持つリストとして扱う。決めた理由は [ADR 0006](decisions/0006-navigation-3.md)。

```
一覧 ──（受付を押す）──→ 詳細 ──（編集を押す）──→ 入力（編集）
  └──（追加のボタン）──────────────────────→ 入力（登録）
```

| 画面 | 役割 | 詳細 |
|---|---|---|
| 一覧 | 登録した受付を並べる | [受付の詳細設計書](design/ticket-sale.md) |
| 詳細 | 1 件の受付を確かめる。申込 URL を開く、編集に進む、削除する | 同上 |
| 入力 | 受付を登録する、または直す。登録では空から、編集では保存済みの値から始める | 同上 |

- 登録と編集は、同じ入力画面を使う
- 削除は詳細画面から行い、確かめのダイアログを出してから消す

### 3.1 キーと画面

バックスタックには、どの画面かを表すキー（`NavKey`）を、開いた順に入れる。末尾のキーの画面を出す。

| 画面 | キー | キーが持つ値 |
|---|---|---|
| 一覧 | `TicketSaleListKey` | なし |
| 詳細 | `TicketSaleDetailKey` | `ticketSaleId: Long` |
| 入力（登録） | `TicketSaleInputKey` | `ticketSaleId: Long?`。`null` にする |
| 入力（編集） | `TicketSaleInputKey` | `ticketSaleId: Long?`。直す受付の `id` にする |

- キーには `@Serializable` を付ける
- キーと、キーを画面に対応させる関数（`SkyPleiadesNavigation`）は、`ui` パッケージの `SkyPleiadesNavigation.kt` に置く
- バックスタックは、`SkyPleiadesNavigation` の中で `rememberNavBackStack(TicketSaleListKey)` で作る
- 画面には、バックスタックもキーも渡さない。キーが持つ値（`ticketSaleId`）は、値だけを引数で渡す。画面は、押されたことなどを引数の関数（`onTicketSaleClick` など）で伝え、`SkyPleiadesNavigation` がバックスタックを変える

### 3.2 操作と移る先

画面で起きたことごとに、移る先と、バックスタックの変え方を決める。「画面の引数」は、ViewModel とつなぐ関数（`<画面>Route`）の引数を指す。

| 今の画面 | 起きたこと | 移る先 | 画面の引数 | バックスタックの変え方 |
|---|---|---|---|---|
| 一覧 | 受付を押した | 詳細 | `onTicketSaleClick` | 末尾に `TicketSaleDetailKey`（押した受付の `id`）を足す |
| | 追加のボタンを押した | 入力（登録） | `onAddClick` | 末尾に `TicketSaleInputKey`（`null`）を足す |
| 詳細 | 編集を押した | 入力（編集） | `onEditClick` | 末尾に `TicketSaleInputKey`（出している受付の `id`）を足す |
| | 戻るボタンを押した | 一覧 | `onBack` | `navigateBack` を呼ぶ |
| | 受付がデータベースにない | 一覧 | `onNotFound` | `navigateToList` を呼ぶ |
| | 受付を削除した | 一覧 | [受付の詳細設計書](design/ticket-sale.md) の 3.3 | `navigateToList` を呼ぶ |
| 入力（登録） | 保存できた | 一覧 | `onSaved` | `navigateBack` を呼ぶ |
| | 保存せずに戻る | 一覧 | `onBack` | `navigateBack` を呼ぶ |
| 入力（編集） | 保存できた | 詳細 | `onSaved` | `navigateBack` を呼ぶ |
| | 保存せずに戻る | 詳細 | `onBack` | `navigateBack` を呼ぶ |
| | 直す受付がデータベースにない | 一覧 | `onNotFound` | `navigateToList` を呼ぶ |

戻る動きは、`SkyPleiadesNavigation` の中に置く、次の関数で行う。

| 関数 | 動き |
|---|---|
| `navigateBack` | バックスタックの末尾を 1 つ消す。残りが 1 つの場合は、何もしない |
| `navigateToList` | 先頭の `TicketSaleListKey` だけを残し、ほかをすべて消す |

- 端末の戻る操作では、表示係（`NavDisplay`）が末尾を 1 つ消す。一覧では、アプリが閉じる
- バックスタックは、空にしない

### 3.3 ViewModel を持つ範囲

ViewModel は、バックスタックのキーごとに持つ。キーがバックスタックから消えたら、その画面の ViewModel も消す。

表示係（`NavDisplay`）の `entryDecorators` に、次の 2 つをこの順で渡す。

| 順 | 渡すもの | 役割 |
|---|---|---|
| 1 | `rememberSaveableStateHolderNavEntryDecorator()` | `rememberSaveable` の値と、`SavedStateHandle` に預けた値を、キーごとに持つ |
| 2 | `rememberViewModelStoreNavEntryDecorator()` | ViewModel を、キーごとに持つ |
