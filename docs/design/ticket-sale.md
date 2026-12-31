# 受付の詳細設計書

受付（`TicketSale`）の登録、一覧、詳細、編集、削除の設計を書く。受付が持つ項目と、どれが必須かは[要件](../requirements.md) の 3.3 に、層の分け方と画面の移り方の全体は[基本設計書](../architecture.md)に書く。

## 1. データ

### 1.1 受付の表（`ticket_sales`）

| 列の名前 | プロパティ（Kotlin） | 型（Kotlin） | `NULL` を許すか | 要件の項目 |
|---|---|---|---|---|
| `id` | `id` | `Long`（自動で振る） | 許さない | — |
| `event_name` | `eventName` | `String` | 許さない | イベント名 |
| `sale_method` | `saleMethod` | `SaleMethod` | 許さない | 受付の方式 |
| `sale_type` | `saleType` | `String` | 許さない | 受付の種類 |
| `oshi_name` | `oshiName` | `String?` | 許す | 推し |
| `application_url` | `applicationUrl` | `String?` | 許す | 申込 URL |
| `application_start_at` | `applicationStartAt` | `Instant?` | 許す | 申込開始の日時 |
| `application_deadline_at` | `applicationDeadlineAt` | `Instant?` | 許す | 締切の日時 |
| `result_announcement_at` | `resultAnnouncementAt` | `Instant?` | 許す | 当落発表の日時 |

- 列の名前は、小文字とアンダースコアで書く。プロパティと名前が違う列は、`@ColumnInfo(name = "...")` で列の名前を付ける

- 受付の方式（`SaleMethod`）は、抽選（`LOTTERY`）と先着（`FIRST_COME`）の 2 つ
- 受付の種類は、選択肢ではなく自由な文字列で持つ
- 推しは、推しを選ぶ機能（#13）ができるまで、自由な文字列で持つ
- 3 つの日時は、列ではどれも `NULL` を許す。方式ごとの必須は、入力画面で確かめる（4 章）
- 推しと申込 URL は、入力が空（`""`）か空白だけなら、`NULL` にして保存する。`""` は保存しない

### 1.2 逃すと終わる時点

受付ごとに、逃すと申し込めなくなる時点を 1 つ決める。一覧の並べ方（2 章）に使う。

| 方式 | 逃すと終わる時点 |
|---|---|
| 抽選 | 締切の日時 |
| 先着 | 申込開始の日時 |

逃すと終わる時点は、受付の拡張プロパティ（`cutoffAt`）で取り出す。

入力画面で確かめるので、逃すと終わる時点は、どの受付にも必ずある。それでも `NULL` だった受付は、2.1 と 2.2 のとおりに扱う。

### 1.3 データの読み書き

画面の ViewModel は、受付の Repository（`TicketSaleRepository`）を呼ぶ。Repository は、受付の DAO（`TicketSaleDao`）を呼ぶ。

Repository は、次の操作を持つ。

| 操作 | 関数 | 戻り値 | 対象の受付がないとき | 使う画面 |
|---|---|---|---|---|
| すべての受付を見続ける | `observeAll` | `Flow<List<TicketSale>>` | 空のリストを流す | 一覧 |
| 1 件の受付を見続ける | `observeById` | `Flow<TicketSale?>` | `null` を流す | 詳細 |
| 1 件の受付を 1 回だけ読む | `getById` | `TicketSale?` | `null` を返す | 入力（編集） |
| 受付を追加する | `insert` | 振られた `id`（`Long`） | — | 入力（登録） |
| 受付を直す | `update` | なし | `TicketSaleNotFoundException` を投げる | 入力（編集） |
| 受付を消す | `delete` | なし | `TicketSaleNotFoundException` を投げる | 詳細（削除） |

DAO は、次の操作を持つ。

| 操作 | 関数 | 戻り値 |
|---|---|---|
| すべての受付を見続ける | `observeAll` | `Flow<List<TicketSale>>`。0 件なら空のリスト |
| 1 件の受付を見続ける | `observeById` | `Flow<TicketSale?>`。ないときは `null` |
| 1 件の受付を 1 回だけ読む | `getById` | `TicketSale?`。ないときは `null` |
| 受付を追加する | `insert` | 振られた `id`（`Long`） |
| 受付を直す | `update` | 直した行の数（`Int`）。対象がなければ `0` |
| 受付を消す | `delete` | 消した行の数（`Int`）。対象がなければ `0` |

- すべての受付を読むときは、DAO も Repository も並べ替えない（2.1）
- 1 回だけ読む操作と、書き込みの操作は、DAO も Repository も `suspend` にする
- Repository は、DAO の `update` と `delete` が `0` を返したら、`TicketSaleNotFoundException`（`Exception` を継承する）を投げる
- Room や SQLite の例外（端末の空き容量がないときなど）は、Repository では捕まえず、そのまま ViewModel に届ける。画面での知らせ方は 6 章

## 2. 一覧

### 2.1 並べ方

- 逃すと終わる時点（1.2。抽選では締切の日時、先着では申込開始の日時）の 1 分が終わっていない受付を、今より先の受付とし、その時点が近い順に並べる。時点に 1 分を足した時刻が今以前になったら、終わった受付とする
- 終わった受付は、いちばん下に「終わった受付」としてまとめる。中は、終わったのが新しい順に並べる
- 逃すと終わる時点が `NULL` の受付は、今より先の受付の最後に並べる
- 逃すと終わる時点が同じ受付は、登録した順（`id` の小さい順）に並べる。今より先の受付でも、終わった受付でも同じ
- 並べ替えと、「終わった受付」への振り分けは、一覧の ViewModel で行う。DAO と Repository は、並べ替えずにすべての受付を返す
- 今の時刻は、一覧を出しているあいだ毎分 0 秒に取り直し、並べ替えと振り分けをやり直す。受付が変わったときにも、やり直す

### 2.2 1 行に出すもの

今より先の受付も、終わった受付も、1 件を次の形で出す。

```
① 〇〇 3rd Live
② 宝鐘マリン
③ ファンクラブ先行・④ 抽選
⑤ 締切 ⑥ 2027-01-20 23:59
```

番号は、下の表と対応させるためのもので、画面には出さない。

| 番号 | 出すもの | 元の項目 | 条件 | 出す文字 |
|---|---|---|---|---|
| ① | イベント名 | `eventName` | 常に | 値のまま |
| ② | 推し | `oshiName` | `NULL` でない | 値のまま |
| | | | `NULL` | 何も出さない。段を詰めて、①のすぐ下に③を出す |
| ③ | 受付の種類 | `saleType` | 常に | 値のまま。後ろに「・」を付け、④を続ける |
| ④ | 受付の方式 | `saleMethod` | `LOTTERY` | 抽選 |
| | | | `FIRST_COME` | 先着 |
| ⑤ | 逃すと終わる時点（1.2）の見出し | `saleMethod` | `LOTTERY` | 締切 |
| | | | `FIRST_COME` | 申込開始 |
| ⑥ | 逃すと終わる時点（1.2） | `cutoffAt` | `NULL` でない | 端末のタイムゾーンで見た日時を、`2027-01-20 23:59` の形（年は 4 桁、月・日・時・分は 2 桁、時刻は 24 時間）で出す |
| | | | `NULL` | 未入力 |

- ⑤と⑥のあいだは、半角の空白を 1 つ空ける
- どの段も左にそろえる。横幅に収まらないときは、その段の中で折り返して、すべての文字を出す。「…」で省略しない

申込 URL と、逃すと終わる時点ではないほうの日時は、一覧には出さず、詳細（3 章）で見る。

### 2.3 一覧の状態

一覧の ViewModel は、次のどちらかの状態（`TicketSaleListUiState`）を画面に渡す。

| 状態 | 意味 | 持つもの |
|---|---|---|
| 読み込み中（`Loading`） | データベースから、まだ受付が届いていない | なし |
| 読み込み済み（`Loaded`） | 受付が届き、並べ替えと振り分けが済んだ | 今より先の受付（`upcomingTicketSales`）。終わった受付（`endedTicketSales`） |

- 一覧を開いたときは、読み込み中から始める
- 並べ替えと振り分けは、受付の一覧と今の時刻を受け取って読み込み済みの状態を返す関数（`arrangeTicketSales`）で行う。この関数の中では、今の時刻を取らない
- 一覧の ViewModel は、受付の `Flow` と、今の時刻を流す `Flow` を組み合わせ（`combine`）、どちらかが値を流すたびに `arrangeTicketSales` を呼ぶ
- 今の時刻を流す `Flow` は、見張り始めたときに待たずに 1 回流し、そのあとは毎分 0 秒に流す
- 一覧画面が見えなくなって 5 秒たったら、受付と今の時刻の見張りを止める（`SharingStarted.WhileSubscribed(5_000)`）。見えるようになったら見張り直し、そのときの今の時刻で並べ直す

状態ごとに、画面には次のものを出す。追加のボタン（2.4）は、どの状態でも出す。

| 状態 | 画面に出すもの |
|---|---|
| 読み込み中 | 追加のボタンのほかは、何も出さない |
| 読み込み済み。今より先の受付も、終わった受付も 0 件 | 画面の中央に「登録した受付はありません」 |
| 読み込み済み。今より先の受付が 0 件で、終わった受付がある | 今より先の受付を並べる場所に「今より先の受付はありません」。その下に、「終わった受付」の見出しと、終わった受付 |
| 読み込み済み。今より先の受付がある | 今より先の受付。終わった受付があれば、その下に「終わった受付」の見出しと、終わった受付 |

### 2.4 追加のボタン

| 項目 | 内容 |
|---|---|
| 部品 | `ExtendedFloatingActionButton`。画面の枠（`Scaffold`）の `floatingActionButton` に入れる |
| 位置 | 画面の右下 |
| 出す文字 | 受付を追加 |
| 出す条件 | 常に |
| 押したとき | 入力画面（4 章）を、登録で開く |

- 受付を並べるリストの下に、88dp の余白を付ける。いちばん下までスクロールしたとき、最後の受付がボタンに隠れないようにする

## 3. 詳細

```
〇〇 3rd Live
ファンクラブ先行・抽選

推し            宝鐘マリン
申込開始        2027-01-10 12:00
締切            2027-01-20 23:59
当落発表        未入力
申込 URL        https://...        [開く]

[編集]  [削除]
```

- 受付のすべての項目を出す。ただし先着の受付では、当落発表の行を出さない
- 任意の項目が `NULL` のときは、行を残して「未入力」と出す
- 申込 URL の「開く」を押すと、ブラウザで申込ページを開く。URL が `NULL` のときは、「開く」を出さない
- 「編集」で入力画面（4 章）に進む。「削除」は 5 章

## 4. 入力

登録と編集で、同じ画面を使う。登録では空から、編集では保存済みの値から始める。

### 4.1 画面に出すもの

```
① ←   ② 受付を追加              ③ 保存

④ イベント名  必須
[                                 ]

⑤ 受付の種類  必須
[                                 ]

⑥ 受付の方式  必須
( ) 抽選   ( ) 先着

⑦ 申込開始の日時
[ 選ぶ                            ]

⑧ 締切の日時
[ 選ぶ                            ]

⑨ 当落発表の日時
[ 選ぶ                            ]

⑩ 推し
[                                 ]

⑪ 申込 URL
[                                 ]
```

番号は、下の表と対応させるためのもので、画面には出さない。

①〜③は、画面の上のバー（`TopAppBar`）に入れる。

| 番号 | 出すもの | 条件 | 出す文字 | 押したとき |
|---|---|---|---|---|
| ① | 戻るボタン | 常に | なし（左向きの矢印） | 4.6 |
| ② | 画面の名前 | 登録 | 受付を追加 | — |
| | | 編集 | 受付を編集 | — |
| ③ | 保存のボタン | 常に | 保存 | 4.4 |

④〜⑪は、上のバーの下に、この順で縦に並べる。

| 番号 | 見出し | 元の項目 | 部品 | 欄を出す条件 | 「必須」を付ける条件 |
|---|---|---|---|---|---|
| ④ | イベント名 | `eventName` | 文字の欄（4.1.2） | 常に | 常に |
| ⑤ | 受付の種類 | `saleType` | 文字の欄（4.1.2） | 常に | 常に |
| ⑥ | 受付の方式 | `saleMethod` | 抽選と先着のラジオボタン（4.1.3） | 常に | 常に |
| ⑦ | 申込開始の日時 | `applicationStartAt` | 日時の欄（4.5.1） | 常に | 先着を選んでいる |
| ⑧ | 締切の日時 | `applicationDeadlineAt` | 日時の欄（4.5.1） | 常に | 抽選を選んでいる |
| ⑨ | 当落発表の日時 | `resultAnnouncementAt` | 日時の欄（4.5.1） | 抽選を選んでいる、または方式を選んでいない | 付けない |
| ⑩ | 推し | `oshiName` | 文字の欄（4.1.2） | 常に | 付けない |
| ⑪ | 申込 URL | `applicationUrl` | 文字の欄（4.1.2） | 常に | 付けない |

#### 4.1.1 見出し（`InputLabel`）

公開範囲：`private`（`TicketSaleInputScreen.kt` の中だけで使う）

```
イベント名  必須
```

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `text` | `String` | 見出しの文字 |
| `isRequired` | `Boolean` | 「必須」を付けるか |
| `modifier` | `Modifier` | 既定の値は `Modifier` |
| `color` | `Color` | 見出しの色。既定の値は `Color.Unspecified`（置いた場所の色になる） |

`Row` を 1 つ置き、次のとおりに渡す。

| `Row` の引数 | 渡すもの |
|---|---|
| `modifier` | 受け取った `modifier` |
| `horizontalArrangement` | `Arrangement.spacedBy(8.dp)` |

`Row` の中に、左から順に置く。

| 順 | 部品 | 条件 | 文字 | 文字の大きさ（`style`） | 色（`color`） |
|---|---|---|---|---|---|
| 1 | `Text` | 常に | 受け取った `text` | `bodySmall` | 受け取った `color` |
| 2 | `Text` | `isRequired` が `true` | 必須 | `bodySmall` | `primary` |

#### 4.1.2 文字の欄（`InputTextField`）

公開範囲：`private`（`TicketSaleInputScreen.kt` の中だけで使う）

```
イベント名  必須
[                    ]
イベント名を入れてください
```

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `state` | `TextFieldState` | 欄の文字 |
| `label` | `String` | 見出しの文字 |
| `isRequired` | `Boolean` | 「必須」を付けるか |
| `message` | `String?` | 欄の下に出すメッセージ。ないときは `null` |
| `modifier` | `Modifier` | 既定の値は `Modifier` |
| `keyboardOptions` | `KeyboardOptions` | キーボードの種類。既定の値は `KeyboardOptions.Default` |

`OutlinedTextField`（`state` を受け取る形）を 1 つ置き、次のとおりに渡す。

| `OutlinedTextField` の引数 | 渡すもの |
|---|---|
| `state` | 受け取った `state` |
| `modifier` | 受け取った `modifier` に、`fillMaxWidth()` を足したもの |
| `label` | `InputLabel`（4.1.1）。`text` に `label`、`isRequired` に `isRequired` を渡す |
| `labelPosition` | `TextFieldLabelPosition.Above()` |
| `lineLimits` | `TextFieldLineLimits.SingleLine` |
| `isError` | `message` が `null` でない場合は `true`、`null` の場合は `false` |
| `supportingText` | `message` が `null` でない場合は `message` を出す `Text`、`null` の場合は `null` |
| `keyboardOptions` | 受け取った `keyboardOptions` |

#### 4.1.3 受付の方式の欄（`SaleMethodField`）

公開範囲：`private`（`TicketSaleInputScreen.kt` の中だけで使う）

```
受付の方式  必須
( ) 抽選   ( ) 先着
受付の方式を選んでください
```

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `selectedSaleMethod` | `SaleMethod?` | 選んでいる方式。選んでいないときは `null` |
| `message` | `String?` | ラジオボタンの下に出すメッセージ。ないときは `null` |
| `onSaleMethodClick` | `(SaleMethod) -> Unit` | 抽選か先着を押したときに呼ぶ。押した方式を渡す |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

`Column` を 1 つ置き、受け取った `modifier` を渡す。中に、上から順に置く。

| 順 | 部品 | 条件 | 内容 |
|---|---|---|---|
| 1 | `InputLabel`（4.1.1） | 常に | `text` に「受付の方式」、`isRequired` に `true` を渡す。`modifier` は `padding(start = 4.dp)`。`color` は、`message` が `null` の場合は `onSurfaceVariant`、`null` でない場合は `error` |
| 2 | `Row` | 常に | 選択肢を、抽選、先着の順に横に並べる。`modifier` に `selectableGroup()`、`horizontalArrangement` に `Arrangement.spacedBy(16.dp)` を渡す |
| 3 | `Text` | `message` が `null` でない | `message` を出す。文字の大きさは `bodySmall`、色は `error`。`modifier` は `padding(start = 16.dp)` |

選択肢 1 つは、次の `Row` で作る。

| `Row` の引数 | 渡すもの |
|---|---|
| `modifier` | `heightIn(min = 48.dp)` と `selectable` を、この順に付けたもの |
| `verticalAlignment` | `Alignment.CenterVertically` |
| `horizontalArrangement` | `Arrangement.spacedBy(8.dp)` |

| `selectable` の引数 | 渡すもの |
|---|---|
| `selected` | `selectedSaleMethod` が、この選択肢の方式と同じ場合は `true` |
| `role` | `Role.RadioButton` |
| `onClick` | `onSaleMethodClick` を、この選択肢の方式を渡して呼ぶ |

`Row` の中に、左から順に置く。

| 順 | 部品 | 内容 |
|---|---|---|
| 1 | `RadioButton` | `selected` に、`selectable` と同じ値を渡す。`onClick` に `null` を渡す |
| 2 | `Text` | `LOTTERY` の場合は「抽選」、`FIRST_COME` の場合は「先着」 |

#### 4.1.4 描く関数（`TicketSaleInputScreen`）

公開範囲：`public`（Kotlin の既定。何も書かない）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `uiState` | `TicketSaleInputUiState` | 画面の状態（4.2.3） |
| `eventNameState` | `TextFieldState` | イベント名の欄の文字 |
| `saleTypeState` | `TextFieldState` | 受付の種類の欄の文字 |
| `oshiNameState` | `TextFieldState` | 推しの欄の文字 |
| `applicationUrlState` | `TextFieldState` | 申込 URL の欄の文字 |
| `onSaleMethodClick` | `(SaleMethod) -> Unit` | 抽選か先着を押したときに呼ぶ |
| `onApplicationStartAtChange` | `(Instant?) -> Unit` | 申込開始の日時が変わったときに呼ぶ |
| `onApplicationDeadlineAtChange` | `(Instant?) -> Unit` | 締切の日時が変わったときに呼ぶ |
| `onResultAnnouncementAtChange` | `(Instant?) -> Unit` | 当落発表の日時が変わったときに呼ぶ |
| `onSaveClick` | `() -> Unit` | 保存を押したときに呼ぶ |
| `onSaveFailureShown` | `() -> Unit` | 保存に失敗したメッセージが消えたときに呼ぶ（4.4） |
| `onBack` | `() -> Unit` | 保存せずに、1 つ前の画面に戻るときに呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

| 中で持つ値 | 型 | 持ち方 | 使い方 |
|---|---|---|---|
| `snackbarHostState` | `SnackbarHostState` | `remember` | 保存に失敗したメッセージを出す |
| `isDiscardDialogOpen` | `Boolean`。始めの値は `false` | `rememberSaveable` | 破棄を確かめるダイアログが開いているか |

`LaunchedEffect` のキーに `uiState.saveStatus` を渡し、`FAILED` の場合に、上から順に次のことをする。

| 順 | すること |
|---|---|
| 1 | `snackbarHostState.showSnackbar` を呼び、「保存できませんでした。もう一度お試しください」を出す。`duration` に `SnackbarDuration.Short` を渡す。メッセージが消えるまで、次に進まない |
| 2 | `onSaveFailureShown` を呼ぶ |

戻るボタンか、端末の戻る操作で戻ろうとしたときは、`uiState.isInputChanged` で動きを決める。

| `uiState.isInputChanged` | 戻るボタン（`navigationIcon`）を押した | 端末の戻る操作をした |
|---|---|---|
| `false` | `onBack` を呼ぶ | 何も書かない（`NavDisplay` が 1 つ前の画面に戻す） |
| `true` | `isDiscardDialogOpen` を `true` に変える | `BackHandler` で受け取り、`isDiscardDialogOpen` を `true` に変える。`BackHandler` の `enabled` に `uiState.isInputChanged` を渡す |

`isDiscardDialogOpen` が `true` の場合、`DiscardInputDialog`（4.6.2）を出し、次のとおりに渡す。

| `DiscardInputDialog` の引数 | 渡すもの |
|---|---|
| `onConfirm` | `isDiscardDialogOpen` を `false` に変え、`onBack` を呼ぶ |
| `onDismiss` | `isDiscardDialogOpen` を `false` に変える |

`Scaffold` を 1 つ置き、次のとおりに渡す。

| `Scaffold` の引数 | 渡すもの |
|---|---|
| `modifier` | 受け取った `modifier` に、`imePadding()` を足したもの |
| `topBar` | 下の `TopAppBar` |
| `snackbarHost` | `SnackbarHost`。`snackbarHostState` を渡す |

| `TopAppBar` の引数 | 渡すもの |
|---|---|
| `navigationIcon` | `IconButton`。押したときの動きは、上の表のとおり。中に `Icon` を置き、画像は `R.drawable.ic_arrow_back`、`contentDescription` は「戻る」 |
| `title` | `Text`。文字は、4.1 の表の② |
| `actions` | `TextButton`。押したら `onSaveClick` を呼ぶ。文字は「保存」 |

`Scaffold` の中に `Column` を 1 つ置き、次のとおりに渡す。

| `Column` の引数 | 渡すもの |
|---|---|
| `modifier` | `padding(innerPadding)`、`verticalScroll(rememberScrollState())`、`padding(16.dp)` を、この順に付けたもの |
| `verticalArrangement` | `Arrangement.spacedBy(16.dp)` |

`Column` の中に、上から順に置く。「メッセージ」は、`uiState.messages` の項目を指す。

| 順 | 部品 | 見出し | 値 | `isRequired` | メッセージ |
|---|---|---|---|---|---|
| 1 | `InputTextField` | イベント名 | `eventNameState` | `true` | `eventNameMessage` |
| 2 | `InputTextField` | 受付の種類 | `saleTypeState` | `true` | `saleTypeMessage` |
| 3 | `SaleMethodField` | — | `uiState.saleMethod` | — | `saleMethodMessage` |
| 4 | `DateTimeField`（4.5.1）。`onValueChange` に `onApplicationStartAtChange` を渡す | 申込開始の日時 | `uiState.applicationStartAt` | `uiState.saleMethod` が `FIRST_COME` の場合は `true` | `applicationStartAtMessage` |
| 5 | `DateTimeField`（4.5.1）。`onValueChange` に `onApplicationDeadlineAtChange` を渡す | 締切の日時 | `uiState.applicationDeadlineAt` | `uiState.saleMethod` が `LOTTERY` の場合は `true` | `applicationDeadlineAtMessage` |
| 6 | `DateTimeField`（4.5.1）。`onValueChange` に `onResultAnnouncementAtChange` を渡す。`uiState.saleMethod` が `FIRST_COME` の場合は置かない | 当落発表の日時 | `uiState.resultAnnouncementAt` | `false` | `resultAnnouncementAtMessage` |
| 7 | `InputTextField` | 推し | `oshiNameState` | `false` | `null` |
| 8 | `InputTextField`。`keyboardOptions` に `KeyboardOptions(keyboardType = KeyboardType.Uri)` を渡す | 申込 URL | `applicationUrlState` | `false` | `null` |

#### 4.1.5 ViewModel とつなぐ関数（`TicketSaleInputRoute`）

公開範囲：`public`（Kotlin の既定。何も書かない）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `onSaved` | `() -> Unit` | 保存できたときに呼ぶ |
| `onBack` | `() -> Unit` | 保存せずに、1 つ前の画面に戻るときに呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |
| `viewModel` | `TicketSaleInputViewModel` | 既定の値は `viewModel(factory = TicketSaleInputViewModel.Factory)` |

上から順に、次のことをする。

| 順 | すること |
|---|---|
| 1 | ViewModel の `uiState` を、`collectAsStateWithLifecycle()` で取り出す |
| 2 | `LaunchedEffect` のキーに `uiState.saveStatus` を渡し、`SAVED` の場合に `onSaved` を呼ぶ |
| 3 | `TicketSaleInputScreen` を呼び、次のとおりに渡す |

| `TicketSaleInputScreen` の引数 | 渡すもの |
|---|---|
| `uiState` | 1 で取り出した状態 |
| `eventNameState` | ViewModel の `eventNameState` |
| `saleTypeState` | ViewModel の `saleTypeState` |
| `oshiNameState` | ViewModel の `oshiNameState` |
| `applicationUrlState` | ViewModel の `applicationUrlState` |
| `onSaleMethodClick` | ViewModel の `updateSaleMethod` |
| `onApplicationStartAtChange` | ViewModel の `updateApplicationStartAt` |
| `onApplicationDeadlineAtChange` | ViewModel の `updateApplicationDeadlineAt` |
| `onResultAnnouncementAtChange` | ViewModel の `updateResultAnnouncementAt` |
| `onSaveClick` | ViewModel の `save` |
| `onSaveFailureShown` | ViewModel の `clearSaveFailure` |
| `onBack` | 受け取った `onBack` |
| `modifier` | 受け取った `modifier` |

#### 4.1.6 プレビュー

公開範囲：`private`

| 状態 | 確かめること |
|---|---|
| 開いたとき（すべて空、方式は未選択） | 「必須」が、イベント名、受付の種類、受付の方式に付く |
| 何も入れずに保存を押したあと | イベント名、受付の種類、受付の方式の下にメッセージが出る |
| 先着を選んでいる | 「必須」が申込開始の日時に付き、当落発表の日時の欄が出ない |

### 4.2 入力の ViewModel

入力の ViewModel（`TicketSaleInputViewModel`）は、入力中の値を持ち、そこから画面の状態を作って、画面に渡す。

```
入力中の値 ──→ 入力の写し ─────┐
（4.2.1）     （4.2.2）        │
initialInput ──────────────────┤
isCheckingInput ───────────────┼──→ 画面の状態 ──→ 画面
saveStatus ────────────────────┘    （4.2.3）
```

#### 4.2.1 入力中の値

| 値 | プロパティ | 型 | 登録での始めの値 | `SavedStateHandle` に預けるか | 画面から直接見えるか |
|---|---|---|---|---|---|
| イベント名 | `eventNameState` | `TextFieldState` | 空 | 預ける | 見える |
| 受付の種類 | `saleTypeState` | `TextFieldState` | 空 | 預ける | 見える |
| 推し | `oshiNameState` | `TextFieldState` | 空 | 預ける | 見える |
| 申込 URL | `applicationUrlState` | `TextFieldState` | 空 | 預ける | 見える |
| 受付の方式 | `saleMethod` | `SaleMethod?` | `null`（どちらも選んでいない） | 預ける | 見えない（`private`） |
| 申込開始の日時 | `applicationStartAt` | `Instant?` | `null` | 預ける | 見えない（`private`） |
| 締切の日時 | `applicationDeadlineAt` | `Instant?` | `null` | 預ける | 見えない（`private`） |
| 当落発表の日時 | `resultAnnouncementAt` | `Instant?` | `null` | 預ける | 見えない（`private`） |
| 入力を確かめ続けているか | `isCheckingInput` | `Boolean` | `false` | 預ける | 見えない（`private`） |
| 保存の進み具合（4.4） | `saveStatus` | `SaveStatus` | `EDITING` | 預けない | 見えない（`private`） |

イベント名、受付の種類、推し、申込 URL のほかは、Compose の状態（`mutableStateOf`）で持つ。預けるかどうかで、作り方が変わる。

| 値 | 作り方 | 預けるときのキー |
|---|---|---|
| イベント名、受付の種類、推し、申込 URL | `savedStateHandle.saveable(saver = TextFieldState.Saver)` で、`TextFieldState` を作る | プロパティの名前から自動で付く |
| 受付の方式、申込開始の日時、締切の日時、当落発表の日時、`isCheckingInput` | `savedStateHandle.saveable` で、`mutableStateOf` を作る | プロパティの名前から自動で付く |
| `saveStatus` | `mutableStateOf` だけで作る | — |

アプリが裏で止められて、戻ったときは、次の値から始める。

| 値 | 始める値 |
|---|---|
| 預けるもの | 預けた値 |
| 預けないもの | 表の「登録での始めの値」 |

#### 4.2.2 入力の写し

入力の写し（`TicketSaleInput`）は、ある時点の入力中の値を、1 つにまとめたもの。

| 項目 | 型 | 元の値 | 空のときの値 |
|---|---|---|---|
| `eventName` | `String` | `eventNameState` の文字 | `""` |
| `saleType` | `String` | `saleTypeState` の文字 | `""` |
| `oshiName` | `String` | `oshiNameState` の文字 | `""` |
| `applicationUrl` | `String` | `applicationUrlState` の文字 | `""` |
| `saleMethod` | `SaleMethod?` | `saleMethod` の値 | `null` |
| `applicationStartAt` | `Instant?` | `applicationStartAt` の値 | `null` |
| `applicationDeadlineAt` | `Instant?` | `applicationDeadlineAt` の値 | `null` |
| `resultAnnouncementAt` | `Instant?` | `resultAnnouncementAt` の値 | `null` |

入力を変えたかを調べるために、元の値を写しの形で 1 つ持つ。

| 値 | プロパティ | 型 | 登録での値 | `SavedStateHandle` に預けるか | 画面から直接見えるか |
|---|---|---|---|---|---|
| 元の値 | `initialInput` | `TicketSaleInput`（`val`） | すべての項目が、上の表の「空のときの値」 | 預けない | 見えない（`private`） |

- `initialInput` は、`uiState` より上に置く

写しは、次のところで使う。

| 使うところ | 使い方 |
|---|---|
| 画面の状態を作る（4.2.3） | `createUiState` の中で、写しの値を画面の状態に入れる |
| 決まりを確かめる（4.3） | 写しを `validateTicketSaleInput` に渡す |
| 保存する（4.4） | 写しを `toTicketSale` で受付（`TicketSale`）に変換する |
| 入力を変えたかを調べる（4.2.3） | 元の値（`initialInput`）と、今の写しを `==` で比べる |

#### 4.2.3 画面の状態

画面の状態（`TicketSaleInputUiState`）は、写し、元の値（`initialInput`）、`isCheckingInput`、`saveStatus` から作る。

| 項目 | 型 | 条件 | 入れる値 |
|---|---|---|---|
| `saleMethod` | `SaleMethod?` | 常に | 写しの `saleMethod` |
| `applicationStartAt` | `Instant?` | 常に | 写しの `applicationStartAt` |
| `applicationDeadlineAt` | `Instant?` | 常に | 写しの `applicationDeadlineAt` |
| `resultAnnouncementAt` | `Instant?` | 常に（先着を選んでいるときも） | 写しの `resultAnnouncementAt` |
| `messages` | `TicketSaleInputMessages` | `isCheckingInput` が `false` | すべての項目が `null` の `TicketSaleInputMessages()` |
| | | `isCheckingInput` が `true` | 写しを `validateTicketSaleInput`（4.3）に渡した結果 |
| `saveStatus` | `SaveStatus` | 常に | `saveStatus` の値 |
| `isInputChanged` | `Boolean` | 写しが、元の値（`initialInput`）と同じ（`==`） | `false` |
| | | 写しが、元の値と違う。文字の欄に空白だけを打った場合も含む | `true` |

画面の状態は、`uiState`（`StateFlow<TicketSaleInputUiState>`）で画面に渡す。`createUiState`（4.2.4）を `snapshotFlow` で囲んで変化を見張り、`stateIn` で `StateFlow` にする。次のときに作る。

| とき | 動き |
|---|---|
| 画面を開いたとき | そのときの値から作り、すぐに渡す |
| 4.2.1 の表の値のどれか 1 つが変わったとき | 作り直して渡す |
| 入力画面が見えなくなって 5 秒たったとき | 作り直すのを止める（`SharingStarted.WhileSubscribed(5_000)`） |
| 止めたあと、入力画面が見えるようになったとき | そのときの値で作り直して渡す |

#### 4.2.4 関数

画面から呼ぶ関数は、次のとおり。イベント名、受付の種類、推し、申込 URL は、文字の欄が `TextFieldState` を直接書き換えるので、関数を持たない。

| 関数 | 引数 | 画面から呼ぶとき | 動き |
|---|---|---|---|
| `updateSaleMethod` | `SaleMethod` | 抽選か先着を押した | `saleMethod` を引数の値に変える |
| `updateApplicationStartAt` | `Instant?` | 申込開始の日時を選び終えた、または「×」を押した（`null` を渡す） | `applicationStartAt` を引数の値に変える |
| `updateApplicationDeadlineAt` | `Instant?` | 締切の日時を選び終えた、または「×」を押した（`null` を渡す） | `applicationDeadlineAt` を引数の値に変える |
| `updateResultAnnouncementAt` | `Instant?` | 当落発表の日時を選び終えた、または「×」を押した（`null` を渡す） | `resultAnnouncementAt` を引数の値に変える |
| `save` | なし | 保存を押した | 4.4 |
| `clearSaveFailure` | なし | 保存に失敗したメッセージが消えた | `saveStatus` が `FAILED` の場合、`EDITING` に変える。ほかの値の場合、何もしない |

ViewModel の中だけで使う関数（`private`）は、次のとおり。

| 関数 | 受け取るもの | 返すもの | 動き |
|---|---|---|---|
| `currentInput` | なし | `TicketSaleInput` | 今の入力中の値から、写しを作る（4.2.2 の表） |
| `createUiState` | なし | `TicketSaleInputUiState` | `currentInput` で作った写し、`initialInput`、`isCheckingInput`、`saveStatus` から、画面の状態を作る（4.2.3 の表） |

### 4.3 入力の決まりの知らせ方

必須の項目は、見出しに添えた「必須」で先に知らせる。それでも決まりを満たさずに保存を押したら、項目の下のメッセージで知らせる。

```
イベント名  必須
[                    ]
イベント名を入れてください

受付の方式  必須
( ) 抽選   (•) 先着

申込開始の日時  必須
[ 選ぶ ]
先着では、申込開始の日時が必要です
```

メッセージを出すかどうかは、入力を確かめ続けているか（`isCheckingInput`）で決める。

| `isCheckingInput` | なるとき | メッセージ |
|---|---|---|
| `false` | 画面を開いたとき | 出さない |
| `true` | 保存を押して、満たしていない決まりが 1 つでもあったとき | イベント名、受付の種類、推し、申込 URL、受付の方式、申込開始の日時、締切の日時、当落発表の日時のどれかが変わるたびに、下の表の決まりをすべて確かめ直す。満たしていない項目それぞれの下に出し、満たした項目からは消す |

- `isCheckingInput` は、一度 `true` になったら、入力画面を閉じるまで `false` に戻さない

| メッセージを出す項目 | 確かめる方式 | 決まり | メッセージ |
|---|---|---|---|
| イベント名 | すべて | 空でない。空白だけのものも空とみなす | イベント名を入れてください |
| 受付の種類 | すべて | 空でない。空白だけのものも空とみなす | 受付の種類を入れてください |
| 受付の方式 | すべて | 抽選か先着のどちらかが選ばれている | 受付の方式を選んでください |
| 申込開始の日時 | 先着 | 入っている | 先着では、申込開始の日時が必要です |
| 締切の日時 | 抽選 | 入っている | 抽選では、締切の日時が必要です |
| 締切の日時 | すべて | 申込開始の日時と締切の日時が両方入っていたら、申込開始の日時が締切の日時より前。同じ日時は認めない | 締切の日時は、申込開始の日時より後にしてください |
| 当落発表の日時 | 抽選、未選択 | 締切の日時と当落発表の日時が両方入っていたら、締切の日時が当落発表の日時より前。同じ日時は認めない | 当落発表の日時は、締切の日時より後にしてください |

- 「すべて」は、抽選、先着、未選択（方式をまだ選んでいない）の 3 つを指す
- 今より前の日時（すでに過ぎた日時）も、そのまま保存できる。保存した受付は、一覧の「終わった受付」に並ぶ（2.1）
- 決まりを確かめる関数（`validateTicketSaleInput`）は、入力の写しを受け取り、項目ごとのメッセージ（`TicketSaleInputMessages`）を返す。満たしている項目のメッセージは `null` にする

### 4.4 保存を押したとき

保存の進み具合（`saveStatus`）の値（`SaveStatus`）は、次のとおりとする。

| 値 | 意味 | 次に変わるとき |
|---|---|---|
| `EDITING` | 入力中。まだ保存していない | 保存を押して、4.3 の決まりをすべて満たしている場合、`SAVING` になる |
| `SAVING` | 保存中。データベースに書いている | 成功したら `SAVED`、失敗したら `FAILED` になる |
| `FAILED` | 保存失敗。メッセージをまだ出し終えていない。入力は続けられる | メッセージが消えたら、`EDITING` になる。メッセージが消える前に保存を押して、4.3 の決まりをすべて満たしている場合、`SAVING` になる |
| `SAVED` | 保存済み。書き終わった | 変わらない。画面を閉じる（4.6） |

保存のボタンは、いつでも押せる。押すと、画面が ViewModel の `save` を呼ぶ。`save` の動きは、`saveStatus` と入力で決まる。

| `saveStatus` | 4.3 の決まり | 動き |
|---|---|---|
| `EDITING`、`FAILED` | すべて満たしている | 下の「保存の順」のとおりに保存する |
| | 満たしていないものがある | 保存しない。`isCheckingInput` を `true` に変える（メッセージが出る。4.2.3） |
| `SAVING`、`SAVED` | 確かめない | 保存の処理を始めない（続けて 2 回押しても、登録は 1 件） |

- 「すべて満たしている」は、今の写しを `validateTicketSaleInput`（4.3）に渡した結果が、すべての項目が `null` の `TicketSaleInputMessages()` と等しい（`==`）こととする

保存の順は、次のとおり。

| 順 | 動かす場所 | すること |
|---|---|---|
| 1 | `viewModelScope.launch` の前 | `saveStatus` を `SAVING` に変える |
| 2 | `viewModelScope.launch` の前 | `currentInput` で作った写しを、`toTicketSale` で受付（`TicketSale`）に変換する |
| 3 | `viewModelScope.launch` の中 | `TicketSaleRepository` の `insert` に渡す（登録のとき） |
| 4 | `viewModelScope.launch` の中 | `insert` の結果で、下の表のとおりに動く |

| `insert` の結果 | 動き |
|---|---|
| 成功した | `saveStatus` を `SAVED` に変える |
| 取り消された（`CancellationException`）。保存中に入力画面が閉じられたときなど | `saveStatus` を変えず、例外を投げ直す |
| ほかの例外（`Exception`）が投げられた | 例外を `Log.e` でログに残し、`saveStatus` を `FAILED` に変える |

- ログのタグは `TicketSaleInputViewModel`、メッセージは「受付を保存できなかった」とする
- 例外を捕捉するのは、`insert` だけにする。`toTicketSale` の例外は捕捉しない（異常終了）

保存に失敗したメッセージは、描く関数（`TicketSaleInputScreen`）が、画面の状態の `saveStatus` を `LaunchedEffect` で見て出す。

| とき | 動き |
|---|---|
| `saveStatus` が `FAILED` になった | 画面の下のメッセージ（Snackbar）で「保存できませんでした。もう一度お試しください」を出す。ボタンは付けない。短い時間（`SnackbarDuration.Short`）で消す |
| メッセージが消えた | ViewModel の `clearSaveFailure`（4.2.4）を呼ぶ |
| メッセージが出ているあいだに、画面を回転した | 同じメッセージを、もう一度出す |
| メッセージが出ているあいだに保存を押し、`saveStatus` が `SAVING` になった | メッセージを消す |

`toTicketSale` は、写しを次のとおりに受付に変換する。

| 項目 | 条件 | 保存する値 |
|---|---|---|
| イベント名、受付の種類 | 常に | 前後の空白を除いた文字 |
| 受付の方式 | 常に | 選んだ方式 |
| 推し、申込 URL | 空、または空白だけ | `NULL` |
| | 空白でない文字が入っている | 前後の空白を除いた文字 |
| 申込開始の日時、締切の日時 | 入っている | 選んだ日時 |
| | 空 | `NULL` |
| 当落発表の日時 | 抽選で、入っている | 選んだ日時 |
| | 抽選で、空 | `NULL` |
| | 先着 | `NULL` |

### 4.5 日時の欄

#### 4.5.1 日時の欄（`DateTimeField`）

公開範囲：`private`（`TicketSaleInputScreen.kt` の中だけで使う）

```
締切の日時  必須
[ 2027-01-20 23:59      × ]
抽選では、締切の日時が必要です
```

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `value` | `Instant?` | 入っている日時。空のときは `null` |
| `label` | `String` | 見出しの文字 |
| `isRequired` | `Boolean` | 「必須」を付けるか |
| `message` | `String?` | 枠の下に出すメッセージ。ないときは `null` |
| `onValueChange` | `(Instant?) -> Unit` | 日時が決まったときに、その日時を渡して呼ぶ。「×」を押したときに、`null` を渡して呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

| 中で持つ値 | 型 | 始めの値 | 持ち方 |
|---|---|---|---|
| `isDialogOpen`（ダイアログが開いているか） | `Boolean` | `false` | `rememberSaveable` |

`Column` を 1 つ置き、受け取った `modifier` を渡す。中に、上から順に置く。

| 順 | 部品 | 条件 | 内容 |
|---|---|---|---|
| 1 | `InputLabel`（4.1.1） | 常に | `text` に `label`、`isRequired` に `isRequired` を渡す。`modifier` は `padding(start = 4.dp, bottom = 4.dp)`。`color` は、`message` が `null` の場合は `onSurfaceVariant`、`null` でない場合は `error` |
| 2 | `Row`（枠） | 常に | 下の表のとおりに作る |
| 3 | `Text` | `message` が `null` でない | `message` を出す。文字の大きさは `bodySmall`、色は `error`。`modifier` は `padding(start = 16.dp, top = 4.dp)` |

枠の `Row` には、次のとおりに渡す。

| `Row` の引数 | 渡すもの |
|---|---|
| `modifier` | 下の表のものを、この順に付けたもの |
| `verticalAlignment` | `Alignment.CenterVertically` |

| 順 | `modifier` に付けるもの | 役割 |
|---|---|---|
| 1 | `fillMaxWidth()` | 画面の幅いっぱいにする |
| 2 | `heightIn(min = 56.dp)` | 文字の欄と同じ高さにする |
| 3 | `clip(OutlinedTextFieldDefaults.shape)` | 押したときの色の広がりを、枠の角の丸みに合わせる |
| 4 | `border` | 太さは `1.dp`、形は `OutlinedTextFieldDefaults.shape`。色は、`message` が `null` の場合は `outline`、`null` でない場合は `error` |
| 5 | `clickable` | 押したら `isDialogOpen` を `true` に変える。`role` は `Role.Button`、`onClickLabel` は `label` の後ろに「を選ぶ」を付けた文字 |
| 6 | `padding(start = 16.dp)` | 枠と文字のあいだを空ける |

枠の `Row` の中に、左から順に置く。

| 順 | 部品 | 条件 | 内容 |
|---|---|---|---|
| 1 | `Text` | `value` が `null` でない | 端末のタイムゾーンで見た日時を、`formatDateTime` で 2.2 の⑥と同じ形にして出す。`modifier` は `weight(1f)` |
| | | `value` が `null` | 「選ぶ」を出す。色は `onSurfaceVariant`。`modifier` は `weight(1f)` |
| 2 | `IconButton` | `value` が `null` でない | 押したら、`null` を渡して `onValueChange` を呼ぶ。中に `Icon` を置き、画像は `R.drawable.ic_close`、`contentDescription` は `label` の後ろに「を空にする」を付けた文字 |

`isDialogOpen` が `true` の場合、`DateTimePickerDialog`（4.5.2）を出し、次のとおりに渡す。

| `DateTimePickerDialog` の引数 | 渡すもの |
|---|---|
| `initialValue` | `value` |
| `onConfirm` | 受け取った日時を渡して `onValueChange` を呼び、`isDialogOpen` を `false` に変える |
| `onDismiss` | `isDialogOpen` を `false` に変える |

#### 4.5.2 日時を選ぶダイアログ（`DateTimePickerDialog`）

公開範囲：`private`（`TicketSaleInputScreen.kt` の中だけで使う）

```
日付のダイアログ ──（次へ）──→ 時刻のダイアログ ──（決定）──→ onConfirm
      └（閉じる）→ onDismiss         └（閉じる）→ onDismiss
```

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `initialValue` | `Instant?` | 始めに選んでおく日時。空の欄では `null` |
| `onConfirm` | `(Instant) -> Unit` | 日付と時刻の両方が決まったときに、その日時を渡して呼ぶ |
| `onDismiss` | `() -> Unit` | 途中で閉じたときに呼ぶ |

| 中で持つ値 | 型 | 始めの値 | 持ち方 |
|---|---|---|---|
| `selectedDate`（先に決めた日付） | `LocalDate?` | `null` | `rememberSaveable` |

始めに選んでおく日付と時刻は、次のとおり。タイムゾーンは、端末のもの（`ZoneId.systemDefault()`）を使う。

| `initialValue` | 日付 | 時刻 |
|---|---|---|
| `null` | 今日 | 0:00 |
| `null` でない | `initialValue` の日付 | `initialValue` の時刻 |

`selectedDate` で、出すダイアログを決める。

| `selectedDate` | 出すもの |
|---|---|
| `null` | 日付のダイアログ（`DatePickerDialog`） |
| `null` でない | 時刻のダイアログ（`TimePickerDialog`） |

日付のダイアログには、次のとおりに渡す。状態（`datePickerState`）は、`rememberDatePickerState` の `LocalDate` を受け取る形で作る。

| `DatePickerDialog` の引数 | 渡すもの |
|---|---|
| `onDismissRequest` | `onDismiss` |
| `confirmButton` | 「次へ」の `TextButton`。押したら、`datePickerState.getSelectedDate()` を `selectedDate` に入れる。`getSelectedDate()` が `null` の場合は押せない（`enabled` を `false` にする） |
| `dismissButton` | 「キャンセル」の `TextButton`。押したら `onDismiss` を呼ぶ |
| 中身 | `DatePicker`。`state` に `datePickerState` を渡す |

時刻のダイアログには、次のとおりに渡す。状態（`timePickerState`）は、`rememberTimePickerState` で作り、`is24Hour` を `true` にする。

| `TimePickerDialog` の引数 | 渡すもの |
|---|---|
| `onDismissRequest` | `onDismiss` |
| `title` | 「時刻を選ぶ」の `Text` |
| `confirmButton` | 「決定」の `TextButton`。押したら、`selectedDate` と、`timePickerState` の `hour`、`minute` を合わせ（秒は 0）、端末のタイムゾーンの日時として `Instant` に直し、`onConfirm` に渡す |
| `dismissButton` | 「キャンセル」の `TextButton`。押したら `onDismiss` を呼ぶ |
| 中身 | `TimePicker`。`state` に `timePickerState` を渡す |

#### 4.5.3 方式の切り替え

方式を切り替えると、次のように変わる。

| 切り替え | 当落発表の日時の欄 | 当落発表の日時に入れた値 | 「必須」を付ける日時 |
|---|---|---|---|
| 未選択 → 抽選 | 出したまま | そのまま | 締切の日時 |
| 未選択 → 先着 | 隠す | 覚えておく | 申込開始の日時 |
| 抽選 → 先着 | 隠す | 覚えておく | 申込開始の日時 |
| 先着 → 抽選 | 出す | 覚えていた値を欄に戻す | 締切の日時 |

### 4.6 保存したあとと、保存せずに戻るとき

#### 4.6.1 戻る動き

| 場面 | 動き |
|---|---|
| 登録で保存した | 一覧に戻る。一覧には、保存した受付が並び順（2.1）どおりの位置に入っている |
| 編集で保存した | 詳細に戻る。詳細には、直した値が出ている |
| 保存せずに戻る。`isInputChanged`（4.2.3）が `false` | そのまま 1 つ前の画面に戻る |
| 保存せずに戻る。`isInputChanged` が `true` | 確かめのダイアログ（4.6.2）を出す。「破棄」で 1 つ前の画面に戻り、「キャンセル」で入力画面に残る |

- 「戻る」は、画面の上の戻るボタンと、端末の戻る操作（ジェスチャーやボタン）の両方を指す

#### 4.6.2 破棄を確かめるダイアログ（`DiscardInputDialog`）

公開範囲：`private`（`TicketSaleInputScreen.kt` の中だけで使う）

```
入力した内容を破棄しますか

              [キャンセル]  [破棄]
```

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `onConfirm` | `() -> Unit` | 「破棄」を押したときに呼ぶ |
| `onDismiss` | `() -> Unit` | 「キャンセル」を押したとき、ダイアログの外側を押したとき、ダイアログが出ているあいだに端末の戻る操作をしたときに呼ぶ |

`AlertDialog` を 1 つ置き、次のとおりに渡す。

| `AlertDialog` の引数 | 渡すもの |
|---|---|
| `onDismissRequest` | `onDismiss` |
| `text` | 「入力した内容を破棄しますか」の `Text` |
| `confirmButton` | 「破棄」の `TextButton`。押したら `onConfirm` を呼ぶ |
| `dismissButton` | 「キャンセル」の `TextButton`。押したら `onDismiss` を呼ぶ |

## 5. 削除

```
「〇〇 3rd Live（ファンクラブ先行）」を削除しますか？
削除すると、元に戻せません。

              [キャンセル]  [削除]
```

- 削除は、詳細画面（3 章）の「削除」からだけ行う
- 「削除」を押すと、確かめのダイアログを出す。ダイアログには、イベント名と受付の種類を出す
- ダイアログの「削除」で、受付をデータベースから消し、一覧に戻る
- ダイアログの「キャンセル」で、詳細画面に残る

## 6. エラーのときの扱い

エラーは、画面の下に短いメッセージ（Snackbar）で知らせる。

| 起きること | 起きる場面の例 | 動き | メッセージ |
|---|---|---|---|
| 保存に失敗する | 端末の空き容量がない | 入力画面に残る。入れた内容はそのまま（4.4） | 保存できませんでした。もう一度お試しください |
| 削除に失敗する | 端末の空き容量がない | 詳細画面に残る | 削除できませんでした。もう一度お試しください |
| 受付の読み込みに失敗する（一覧、詳細、編集） | データベースのファイルが壊れている | 例外を捕捉しない（異常終了） | なし |
| 申込ページを開けない | ブラウザが入っていない、URL の形が正しくない | 詳細画面に残る | 申込ページを開けませんでした |
| 詳細画面を開いたら、その受付がデータベースにない | アプリが裏で止められ、戻ってくるまでのあいだに受付が消えていた | 一覧に戻る。メッセージは一覧画面に出す | この受付は見つかりませんでした |
| 入力画面を編集で開いたら、その受付がデータベースにない | 同上 | 一覧に戻る。メッセージは一覧画面に出す | この受付は見つかりませんでした |
| 編集で保存を押したら、その受付がデータベースにない | 入力画面を開いているあいだに受付が消えていた | 一覧に戻る。入れた内容は残らない。メッセージは一覧画面に出す | この受付は見つかりませんでした |
| 削除のダイアログで「削除」を押したら、その受付がデータベースにない | ダイアログを開いているあいだに受付が消えていた | 一覧に戻る。メッセージは一覧画面に出す | この受付は見つかりませんでした |
