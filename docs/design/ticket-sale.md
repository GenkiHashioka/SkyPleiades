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

受付ごとに、逃すと申し込めなくなる時点を 1 つ決める。一覧の並べ方（2.2.2）に使う。

| 方式 | 逃すと終わる時点 |
|---|---|
| 抽選 | 締切の日時 |
| 先着 | 申込開始の日時 |

逃すと終わる時点は、受付の拡張プロパティ（`cutoffAt`）で取り出す。

入力画面で確かめるので、逃すと終わる時点は、どの受付にも必ずある。それでも `NULL` だった受付は、2.1 の④と 2.2.2 のとおりに扱う。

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

- すべての受付を読むときは、DAO も Repository も並べ替えない（2.2.2）
- 1 回だけ読む操作と、書き込みの操作は、DAO も Repository も `suspend` にする
- Repository は、DAO の `update` と `delete` が `0` を返したら、`TicketSaleNotFoundException`（`Exception` を継承する）を投げる
- Room や SQLite の例外（端末の空き容量がないときなど）は、Repository では捕まえず、そのまま ViewModel に届ける。画面での知らせ方は 5 章

### 1.4 画面に出す文字

一覧、詳細、入力の画面で同じ文字を出すために、次の 2 つを使う。どちらも `ui` パッケージに置く。

| もの | 名前 | ファイル | 公開範囲 |
|---|---|---|---|
| 受付の方式の文字を返す拡張プロパティ | `SaleMethod.label`（`String`） | `SaleMethodLabel.kt` | `internal` |
| 日時を文字にする関数 | `formatDateTime`（`String` を返す） | `FormatDateTime.kt` | `internal` |

`SaleMethod.label` は、次の文字を返す。

| `SaleMethod` | 返す文字 |
|---|---|
| `LOTTERY` | 抽選 |
| `FIRST_COME` | 先着 |

`formatDateTime` は、`instant`（`Instant?`）と `zoneId`（`ZoneId`）を受け取り、次の文字を返す。

| `instant` | 返す文字 |
|---|---|
| `null` でない | `zoneId` の地域で見た日時を、`2027-01-20 23:59` の形（年は 4 桁、月・日・時・分は 2 桁、時刻は 24 時間）にした文字 |
| `null` | 未入力 |

- 形を決める `dateTimeFormatter` は、`FormatDateTime.kt` に `private` で置く

## 2. 一覧

登録した受付を、逃すと終わる時点（1.2）が近い順に並べる。

### 2.1 画面に出すもの

```
① 〇〇 3rd Live
② 宝鐘マリン
③ ファンクラブ先行・抽選
④ 締切 2027-01-20 23:59

⑤ 終わった受付
   △△ 2nd Live
   一般・先着
   申込開始 2026-12-01 10:00

                  [⑥ 受付を追加]
```

番号は、下の表と対応させるためのもので、画面には出さない。

①〜④は、受付 1 件分。今より先の受付も、終わった受付も、同じ形で出す。押すと、詳細画面（3 章）を開く。

| 番号 | 元の項目 | 条件 | 出す文字 |
|---|---|---|---|
| ① | `eventName` | 常に | 値のまま |
| ② | `oshiName` | `null` でない | 値のまま |
| | | `null` | 何も出さない。段を詰めて、①のすぐ下に③を出す |
| ③ | `saleType`、`saleMethod` | 常に | `saleType` の値、「・」、`saleMethod` の `label`（1.4）を続けた文字 |
| ④ | `saleMethod`、`cutoffAt`（1.2） | `saleMethod` が `LOTTERY` | 「締切」、半角の空白 1 つ、`cutoffAt` を `formatDateTime`（1.4）に渡した結果を続けた文字。`cutoffAt` が `null` の場合は「締切 未入力」 |
| | | `saleMethod` が `FIRST_COME` | 「申込開始」、半角の空白 1 つ、`cutoffAt` を `formatDateTime` に渡した結果を続けた文字。`cutoffAt` が `null` の場合は「申込開始 未入力」 |

- どの段も左にそろえる。横幅に収まらない文字は、折り返してすべて出す。「…」で省略しない
- 申込 URL と、逃すと終わる時点ではないほうの日時は、一覧には出さない

⑤と⑥は、次のとおり。

| 番号 | 出すもの | 条件 | 出す文字 | 押したとき |
|---|---|---|---|---|
| ⑤ | 終わった受付の見出し | `endedTicketSales`（2.2.1）が 1 件以上 | 終わった受付 | — |
| ⑥ | 追加のボタン。画面の右下に置く | 常に | 受付を追加 | 入力画面（4 章）を、登録で開く |

#### 2.1.1 受付の 1 行（`TicketSaleRow`）

公開範囲：`private`（`TicketSaleListScreen.kt` の中だけで使う）

```
〇〇 3rd Live
宝鐘マリン
ファンクラブ先行・抽選
締切 2027-01-20 23:59
```

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `ticketSale` | `TicketSale` | 出す受付 |
| `onClick` | `() -> Unit` | この行を押したときに呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

`Column` を 1 つ置き、`modifier` に、受け取った `modifier` へ `fillMaxWidth()`、`clickable(onClick = onClick)` をこの順に足したものを渡す。中に、上から順に置く。日時の `zoneId` には、`ZoneId.systemDefault()` を渡す。

| 順 | 部品 | 条件 | 文字 |
|---|---|---|---|
| 1 | `Text` | 常に | 2.1 の① |
| 2 | `Text` | `oshiName` が `null` でない | 2.1 の② |
| 3 | `Text` | 常に | 2.1 の③ |
| 4 | `Text` | 常に | 2.1 の④ |

#### 2.1.2 受付の一覧（`TicketSaleList`）

公開範囲：`private`（`TicketSaleListScreen.kt` の中だけで使う）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `upcomingTicketSales` | `List<TicketSale>` | 今より先の受付 |
| `endedTicketSales` | `List<TicketSale>` | 終わった受付 |
| `onTicketSaleClick` | `(Long) -> Unit` | 受付を押したときに呼ぶ。押した受付の `id` を渡す |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

受け取った順のまま出し、並べ替えない。

| `upcomingTicketSales` | `endedTicketSales` | 置くもの |
|---|---|---|
| 0 件 | 0 件 | `Box`。`modifier` は、受け取った `modifier` に `fillMaxSize()` を足したもの。`contentAlignment` は `Alignment.Center`。中に「登録した受付はありません」の `Text` を置く |
| 上のほか | | `LazyColumn`。`modifier` は、受け取った `modifier`。`contentPadding` は `PaddingValues(bottom = 88.dp)`（最後の受付が、追加のボタンに隠れないようにする） |

`LazyColumn` の中に、上から順に置く。

| 順 | 置くもの | 条件 | 内容 |
|---|---|---|---|
| 1 | `item` | `upcomingTicketSales` が 0 件 | 「今より先の受付はありません」の `Text` |
| | `items` | `upcomingTicketSales` が 1 件以上 | 受付ごとに `TicketSaleRow`（2.1.1）を置く。`key` は受付の `id` |
| 2 | `item` | `endedTicketSales` が 1 件以上 | 「終わった受付」の `Text` |
| 3 | `items` | `endedTicketSales` が 1 件以上 | 受付ごとに `TicketSaleRow` を置く。`key` は受付の `id` |

| `TicketSaleRow` の引数 | 渡すもの |
|---|---|
| `ticketSale` | その行の受付 |
| `onClick` | その行の受付の `id` を渡して、`onTicketSaleClick` を呼ぶ |

#### 2.1.3 描く関数（`TicketSaleListScreen`）

公開範囲：`public`（Kotlin の既定。何も書かない）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `uiState` | `TicketSaleListUiState` | 画面の状態（2.2.1） |
| `onTicketSaleClick` | `(Long) -> Unit` | 受付を押したときに呼ぶ。押した受付の `id` を渡す |
| `onAddClick` | `() -> Unit` | 追加のボタンを押したときに呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

`Scaffold` を 1 つ置き、次のとおりに渡す。

| `Scaffold` の引数 | 渡すもの |
|---|---|
| `modifier` | 受け取った `modifier` |
| `floatingActionButton` | `ExtendedFloatingActionButton`。押したら `onAddClick` を呼ぶ。文字は「受付を追加」 |

`Scaffold` の中身は、`uiState` で決める。

| `uiState` | 出すもの |
|---|---|
| `Loading` | 何も出さない |
| `Loaded` | `TicketSaleList`（2.1.2）。`upcomingTicketSales` に `uiState.upcomingTicketSales`、`endedTicketSales` に `uiState.endedTicketSales`、`onTicketSaleClick` に受け取った `onTicketSaleClick`、`modifier` に `Modifier.padding(innerPadding)` を渡す |

#### 2.1.4 ViewModel とつなぐ関数（`TicketSaleListRoute`）

公開範囲：`public`（Kotlin の既定。何も書かない）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `onTicketSaleClick` | `(Long) -> Unit` | 受付を押したときに呼ぶ。押した受付の `id` を渡す |
| `onAddClick` | `() -> Unit` | 追加のボタンを押したときに呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |
| `viewModel` | `TicketSaleListViewModel` | 既定の値は `viewModel(factory = TicketSaleListViewModel.Factory)` |

上から順に、次のことをする。

| 順 | すること |
|---|---|
| 1 | ViewModel の `uiState` を、`collectAsStateWithLifecycle()` で取り出す |
| 2 | `TicketSaleListScreen` を呼び、`uiState`、`onTicketSaleClick`、`onAddClick`、`modifier` を渡す |

#### 2.1.5 プレビュー

公開範囲：`private`

| 状態 | 確かめること |
|---|---|
| 今より先の受付も、終わった受付も 0 件 | 画面の中央に「登録した受付はありません」が出る |
| 今より先の受付が 0 件で、終わった受付がある | 「今より先の受付はありません」の下に、「終わった受付」の見出しと受付が出る |
| 今より先の受付も、終わった受付もある。推しが `null` の受付と、`cutoffAt` が `null` の受付を含む | 推しの段が詰まる。日時が「未入力」になる |

### 2.2 一覧の ViewModel

```
observeAll（受付） ──────────┐
                             ├─（combine）─→ arrangeTicketSales ──→ 画面の状態 ──→ 画面
everyMinuteFlow（今の時刻）──┘              （2.2.2）              （2.2.1）
（2.2.3）
```

#### 2.2.1 画面の状態（`TicketSaleListUiState`）

`sealed interface` で作り、`TicketSaleListUiState.kt` に置く。

| 状態 | 種類 | 意味 | 持つもの |
|---|---|---|---|
| `Loading` | `data object` | データベースから、まだ受付が届いていない | なし |
| `Loaded` | `data class` | 受付が届き、並べ替えと振り分けが済んだ | `upcomingTicketSales`（今より先の受付。`List<TicketSale>`）、`endedTicketSales`（終わった受付。`List<TicketSale>`） |

#### 2.2.2 並べ方（`arrangeTicketSales`）

公開範囲：`public`（Kotlin の既定。何も書かない）。`TicketSaleListUiState.kt` に置く。

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `ticketSales` | `List<TicketSale>` | すべての受付 |
| `now` | `Instant` | 今の時刻。この関数の中では、今の時刻を取らない |

返すもの：`TicketSaleListUiState.Loaded`

受付を、`cutoffAt`（1.2。抽選では締切の日時、先着では申込開始の日時）で 2 つに分ける。

| `cutoffAt` | 入れる先 |
|---|---|
| `null` | `upcomingTicketSales` |
| `cutoffAt` に 1 分を足した時刻が、`now` より後 | `upcomingTicketSales` |
| `cutoffAt` に 1 分を足した時刻が、`now` と同じか、前 | `endedTicketSales` |

分けたあと、次のとおりに並べる。

| 並べるもの | 1 番目の決まり | `cutoffAt` が `null` の受付 | `cutoffAt` が同じ受付 |
|---|---|---|---|
| `upcomingTicketSales` | `cutoffAt` が早い順 | 最後 | `id` の小さい順（登録した順） |
| `endedTicketSales` | `cutoffAt` が遅い順（終わったのが新しい順） | 入らない | `id` の小さい順（登録した順） |

#### 2.2.3 今の時刻（`everyMinuteFlow`）

公開範囲：`private`（`TicketSaleListViewModel.kt` の中だけで使う）

受け取るもの：なし。返すもの：`Flow<Instant>`

| とき | 流すもの |
|---|---|
| 見張り始めたとき | そのときの今の時刻を、待たずに 1 回流す |
| そのあと、毎分 0 秒 | そのときの今の時刻 |

#### 2.2.4 ViewModel（`TicketSaleListViewModel`）

| コンストラクタで受け取るもの | 型 | 意味 |
|---|---|---|
| `ticketSaleRepository` | `TicketSaleRepository` | 受付の Repository |

画面には、`uiState`（`StateFlow<TicketSaleListUiState>`）を渡す。Repository の `observeAll` と `everyMinuteFlow`（2.2.3）を `combine` で組み合わせ、どちらかが値を流すたびに `arrangeTicketSales`（2.2.2）を呼び、`stateIn` で `StateFlow` にする。

| `stateIn` の引数 | 渡すもの |
|---|---|
| `scope` | `viewModelScope` |
| `started` | `SharingStarted.WhileSubscribed(5_000)` |
| `initialValue` | `Loading` |

| とき | 動き |
|---|---|
| 一覧画面が見えなくなって 5 秒たった | 受付と今の時刻の見張りを止める |
| 止めたあと、一覧画面が見えるようになった | 見張り直し、そのときの今の時刻で並べ直す |

`companion object` に、factory のプロパティ（`Factory`）を置く。

## 3. 詳細

1 件の受付を確かめる。申込ページを開く、編集に進む、削除する。

### 3.1 画面に出すもの

```
① ←   ② 受付の詳細            ③ 編集

④ 〇〇 3rd Live
⑤ ファンクラブ先行・抽選

⑥ 推し
   宝鐘マリン

⑦ 申込開始の日時
   2027-01-10 12:00

⑧ 締切の日時
   2027-01-20 23:59

⑨ 当落発表の日時
   未入力

⑩ 申込 URL
   https://example.com/...    ⑪ 開く

⑫ 削除
```

番号は、下の表と対応させるためのもので、画面には出さない。

①〜③は、画面の上のバー（`TopAppBar`）に入れる。「条件」の `Loading`、`Loaded`、`NotFound` は、画面の状態（3.2.1）を指す。

| 番号 | 出すもの | 条件 | 出す文字 | 押したとき |
|---|---|---|---|---|
| ① | 戻るボタン | 常に | なし（左向きの矢印） | 1 つ前の画面に戻る |
| ② | 画面の名前 | 常に | 受付の詳細 | — |
| ③ | 編集のボタン | `Loaded` | 編集 | 入力画面（4 章）を、編集で開く |

④〜⑫は、`Loaded` の場合だけ、上のバーの下に、この順で縦に並べる。`Loading` と `NotFound` の場合は、上のバーのほかは何も出さない。

| 番号 | 見出し | 元の項目 | 条件 | 出す文字 |
|---|---|---|---|---|
| ④ | — | `eventName` | 常に | 値のまま |
| ⑤ | — | `saleType`、`saleMethod` | 常に | `saleType` の値、「・」、`saleMethod` の `label`（1.4）を続けた文字 |
| ⑥ | 推し | `oshiName` | `null` でない | 値のまま |
| | | | `null` | 未入力 |
| ⑦ | 申込開始の日時 | `applicationStartAt` | 常に | `formatDateTime`（1.4）の結果。`null` の場合は「未入力」 |
| ⑧ | 締切の日時 | `applicationDeadlineAt` | 常に | `formatDateTime` の結果。`null` の場合は「未入力」 |
| ⑨ | 当落発表の日時 | `resultAnnouncementAt` | `saleMethod` が `LOTTERY` | `formatDateTime` の結果。`null` の場合は「未入力」 |
| | | | `saleMethod` が `FIRST_COME` | 見出しも値も出さない |
| ⑩ | 申込 URL | `applicationUrl` | `null` でない | 値のまま |
| | | | `null` | 未入力 |
| ⑪ | — | `applicationUrl` | `null` でない | 開く |
| | | | `null` | 出さない |
| ⑫ | — | — | 常に | 削除（3.3） |

- 横幅に収まらない文字は、折り返してすべて出す。「…」で省略しない

#### 3.1.1 見出しと値（`DetailItem`）

公開範囲：`private`（`TicketSaleDetailScreen.kt` の中だけで使う）

```
締切の日時
2027-01-20 23:59
```

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `label` | `String` | 見出しの文字 |
| `value` | `String` | 値の文字 |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

`Column` を 1 つ置き、受け取った `modifier` を渡す。中に、上から順に置く。

| 順 | 部品 | 文字 | 文字の大きさ（`style`） | 色（`color`） |
|---|---|---|---|---|
| 1 | `Text` | `label` | `bodySmall` | `onSurfaceVariant` |
| 2 | `Text` | `value` | `bodyLarge` | 渡さない |

#### 3.1.2 受付の中身（`TicketSaleDetailContent`）

公開範囲：`private`（`TicketSaleDetailScreen.kt` の中だけで使う）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `ticketSale` | `TicketSale` | 出す受付 |
| `onOpenUrlClick` | `(String) -> Unit` | 「開く」を押したときに呼ぶ。申込 URL を渡す |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

`Column` を 1 つ置き、次のとおりに渡す。

| `Column` の引数 | 渡すもの |
|---|---|
| `modifier` | 受け取った `modifier` に、`fillMaxWidth()`、`verticalScroll(rememberScrollState())`、`padding(16.dp)` を、この順に足したもの |
| `verticalArrangement` | `Arrangement.spacedBy(16.dp)` |

`Column` の中に、上から順に置く。日時の `zoneId` には、`ZoneId.systemDefault()` を渡す。

| 順 | 部品 | 条件 | 内容 |
|---|---|---|---|
| 1 | `Column` | 常に | 中に `Text` を 2 つ、上から順に置く。1 つ目は④で、文字の大きさは `headlineSmall`。2 つ目は⑤で、文字の大きさは `bodyLarge` |
| 2 | `DetailItem` | 常に | `label` に「推し」、`value` に⑥を渡す |
| 3 | `DetailItem` | 常に | `label` に「申込開始の日時」、`value` に⑦を渡す |
| 4 | `DetailItem` | 常に | `label` に「締切の日時」、`value` に⑧を渡す |
| 5 | `DetailItem` | `saleMethod` が `LOTTERY` | `label` に「当落発表の日時」、`value` に⑨を渡す |
| 6 | `Row` | 常に | 下の表のとおりに作る |
| 7 | 削除のボタン | 常に | 3.3 |

6 の `Row` は、`verticalAlignment` に `Alignment.CenterVertically` を渡し、中に、左から順に置く。

| 順 | 部品 | 条件 | 内容 |
|---|---|---|---|
| 1 | `DetailItem` | 常に | `label` に「申込 URL」、`value` に⑩を渡す。`modifier` は `weight(1f)` |
| 2 | `TextButton` | `applicationUrl` が `null` でない | 文字は「開く」。押したら、`applicationUrl` を渡して `onOpenUrlClick` を呼ぶ |

#### 3.1.3 描く関数（`TicketSaleDetailScreen`）

公開範囲：`public`（Kotlin の既定。何も書かない）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `uiState` | `TicketSaleDetailUiState` | 画面の状態（3.2.1） |
| `onEditClick` | `() -> Unit` | 編集を押したときに呼ぶ |
| `onBack` | `() -> Unit` | 1 つ前の画面に戻るときに呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |

| 中で持つ値 | 型 | 作り方 | 使い方 |
|---|---|---|---|
| `snackbarHostState` | `SnackbarHostState` | `remember` | 申込ページを開けなかったメッセージを出す |
| `coroutineScope` | `CoroutineScope` | `rememberCoroutineScope()` | `showSnackbar`（`suspend` の関数）を呼ぶ |
| `uriHandler` | `UriHandler` | `LocalUriHandler.current` | 申込ページを開く |

`Scaffold` を 1 つ置き、次のとおりに渡す。

| `Scaffold` の引数 | 渡すもの |
|---|---|
| `modifier` | 受け取った `modifier` |
| `topBar` | 下の `TopAppBar` |
| `snackbarHost` | `SnackbarHost`。`snackbarHostState` を渡す |

| `TopAppBar` の引数 | 渡すもの |
|---|---|
| `navigationIcon` | `IconButton`。押したら `onBack` を呼ぶ。中に `Icon` を置き、画像は `R.drawable.ic_arrow_back`、`contentDescription` は「戻る」 |
| `title` | `Text`。文字は「受付の詳細」 |
| `actions` | `uiState` が `Loaded` の場合だけ、`TextButton` を置く。押したら `onEditClick` を呼ぶ。文字は「編集」 |

`Scaffold` の中身は、`uiState` で決める。

| `uiState` | 出すもの |
|---|---|
| `Loading` | 何も出さない |
| `NotFound` | 何も出さない |
| `Loaded` | `TicketSaleDetailContent`（3.1.2）。`ticketSale` に `uiState.ticketSale`、`modifier` に `Modifier.padding(innerPadding)` を渡す。`onOpenUrlClick` の動きは、下の表のとおり |

`onOpenUrlClick` では、受け取った URL を `uriHandler.openUri` に渡す。

| `openUri` の結果 | 動き |
|---|---|
| 開けた | 何もしない |
| `IllegalArgumentException` が投げられた | 例外を捕捉し、`coroutineScope.launch` の中で `snackbarHostState.showSnackbar` を呼び、「申込ページを開けませんでした」を出す。`duration` に `SnackbarDuration.Short` を渡す |

#### 3.1.4 ViewModel とつなぐ関数（`TicketSaleDetailRoute`）

公開範囲：`public`（Kotlin の既定。何も書かない）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `ticketSaleId` | `Long` | 出す受付の `id` |
| `onEditClick` | `() -> Unit` | 編集を押したときに呼ぶ |
| `onNotFound` | `() -> Unit` | 受付がデータベースにないときに呼ぶ |
| `onBack` | `() -> Unit` | 1 つ前の画面に戻るときに呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |
| `viewModel` | `TicketSaleDetailViewModel` | 既定の値は `viewModel(factory = TicketSaleDetailViewModel.createFactory(ticketSaleId))` |

上から順に、次のことをする。

| 順 | すること |
|---|---|
| 1 | ViewModel の `uiState` を、`collectAsStateWithLifecycle()` で取り出す |
| 2 | `LaunchedEffect` のキーに `uiState` を渡し、`NotFound` の場合に `onNotFound` を呼ぶ |
| 3 | `TicketSaleDetailScreen` を呼び、`uiState`、`onEditClick`、`onBack`、`modifier` を渡す |

#### 3.1.5 プレビュー

公開範囲：`private`

| 状態 | 確かめること |
|---|---|
| 抽選で、すべての項目が入っている。イベント名と申込 URL は、1 行に収まらない長さ | 長い文字が折り返す。「開く」が URL の右に出る |
| 抽選で、推し、申込開始の日時、当落発表の日時、申込 URL が `null` | 4 つの値が「未入力」になる。「開く」が出ない |
| 先着 | 当落発表の日時の見出しも値も出ない |

### 3.2 詳細の ViewModel

#### 3.2.1 画面の状態（`TicketSaleDetailUiState`）

`sealed interface` で作り、`TicketSaleDetailUiState.kt` に置く。

| 状態 | 種類 | 意味 | 持つもの |
|---|---|---|---|
| `Loading` | `data object` | データベースから、まだ受付が届いていない | なし |
| `Loaded` | `data class` | 受付が届いた | `ticketSale`（`TicketSale`） |
| `NotFound` | `data object` | 受付がデータベースにない。一覧に戻る | なし |

#### 3.2.2 ViewModel（`TicketSaleDetailViewModel`）

| コンストラクタで受け取るもの | 型 | 意味 |
|---|---|---|
| `ticketSaleId` | `Long` | 出す受付の `id` |
| `ticketSaleRepository` | `TicketSaleRepository` | 受付の Repository |

画面には、`uiState`（`StateFlow<TicketSaleDetailUiState>`）を渡す。Repository の `observeById` に `ticketSaleId` を渡し、流れてきた値を `map` で次の状態に変え、`stateIn` で `StateFlow` にする。

| `observeById` が流した値 | 状態 |
|---|---|
| `null` でない | `Loaded`。`ticketSale` に、流れてきた受付を入れる |
| `null` | `NotFound` |

| `stateIn` の引数 | 渡すもの |
|---|---|
| `scope` | `viewModelScope` |
| `started` | `SharingStarted.WhileSubscribed(5_000)` |
| `initialValue` | `Loading` |

`companion object` に、factory を返す関数を置く。

| 関数 | 受け取るもの | 返すもの | 動き |
|---|---|---|---|
| `createFactory` | `ticketSaleId`（`Long`） | `ViewModelProvider.Factory` | `viewModelFactory` と `initializer` で factory を作る。`initializer` の中で、受け取った `ticketSaleId` と、`appContainer` の `ticketSaleRepository` を渡して、ViewModel を作る |

### 3.3 削除

```
「〇〇 3rd Live（ファンクラブ先行）」を削除しますか？
削除すると、元に戻せません。

              [キャンセル]  [削除]
```

- 削除は、詳細画面の「削除」からだけ行う。「削除」の文字の色は `error` にする
- 「削除」を押すと、確かめのダイアログを出す。ダイアログには、イベント名と受付の種類を出す
- ダイアログの「削除」で、受付をデータベースから消し、一覧に戻る。一覧画面の下のメッセージ（Snackbar）で「削除しました」を出す
- ダイアログの「キャンセル」で、詳細画面に残る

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

①〜③は、画面の上のバー（`TopAppBar`）に入れる。「条件」の `LOADING` と `NOT_FOUND` は、入力画面の段階（`inputStatus`。4.2.3）を指す。

| 番号 | 出すもの | 条件 | 出す文字 | 押したとき |
|---|---|---|---|---|
| ① | 戻るボタン | 常に | なし（左向きの矢印） | 4.6 |
| ② | 画面の名前 | 登録 | 受付を追加 | — |
| | | 編集 | 受付を編集 | — |
| ③ | 保存のボタン | `LOADING` でも `NOT_FOUND` でもない | 保存 | 4.4 |

④〜⑪は、`LOADING` でも `NOT_FOUND` でもない場合だけ、上のバーの下に、この順で縦に並べる。`LOADING` と `NOT_FOUND` の場合は、①と②のほかは何も出さない。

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
| 2 | `Text` | この選択肢の方式の `label`（1.4）。`LOTTERY` の場合は「抽選」、`FIRST_COME` の場合は「先着」 |

#### 4.1.4 描く関数（`TicketSaleInputScreen`）

公開範囲：`public`（Kotlin の既定。何も書かない）

| 受け取るもの | 型 | 意味 |
|---|---|---|
| `uiState` | `TicketSaleInputUiState` | 画面の状態（4.2.3） |
| `isNewTicketSale` | `Boolean` | 登録の場合は `true`、編集の場合は `false` |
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
| `isInputVisible` | `Boolean`。値は下の表のとおり | 描くたびに `uiState.inputStatus` から求める | 保存のボタンと、入力の欄を出すか |

| `uiState.inputStatus` | `isInputVisible` |
|---|---|
| `LOADING`、`NOT_FOUND` | `false` |
| `EDITING`、`SAVING`、`FAILED`、`SAVED` | `true` |

`LaunchedEffect` のキーに `uiState.inputStatus` を渡し、`FAILED` の場合に、上から順に次のことをする。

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
| `title` | `Text`。文字は、`isNewTicketSale` が `true` の場合は「受付を追加」、`false` の場合は「受付を編集」 |
| `actions` | `isInputVisible` が `true` の場合だけ、`TextButton` を置く。押したら `onSaveClick` を呼ぶ。文字は「保存」 |

`isInputVisible` が `true` の場合だけ、`Scaffold` の中に `Column` を 1 つ置き、次のとおりに渡す。`false` の場合は、何も置かない。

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
| `ticketSaleId` | `Long?` | 編集では直す受付の `id`、登録では `null` |
| `onSaved` | `() -> Unit` | 保存できたときに呼ぶ |
| `onNotFound` | `() -> Unit` | 直す受付がデータベースにないときに呼ぶ |
| `onBack` | `() -> Unit` | 保存せずに、1 つ前の画面に戻るときに呼ぶ |
| `modifier` | `Modifier` | 既定の値は `Modifier` |
| `viewModel` | `TicketSaleInputViewModel` | 既定の値は `viewModel(factory = TicketSaleInputViewModel.createFactory(ticketSaleId))` |

上から順に、次のことをする。

| 順 | すること |
|---|---|
| 1 | ViewModel の `uiState` を、`collectAsStateWithLifecycle()` で取り出す |
| 2 | `LaunchedEffect` のキーに `uiState.inputStatus` を渡し、`SAVED` の場合に `onSaved`、`NOT_FOUND` の場合に `onNotFound` を呼ぶ。ほかの値の場合、何もしない |
| 3 | `TicketSaleInputScreen` を呼び、次のとおりに渡す |

| `TicketSaleInputScreen` の引数 | 渡すもの |
|---|---|
| `uiState` | 1 で取り出した状態 |
| `isNewTicketSale` | `ticketSaleId` が `null` の場合は `true`、`null` でない場合は `false` |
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
| 編集で開き、読み終わったとき（抽選で、すべての項目が入っている） | 画面の名前が「受付を編集」になる。すべての欄に値が出る |

### 4.2 入力の ViewModel

入力の ViewModel（`TicketSaleInputViewModel`）は、入力中の値を持ち、そこから画面の状態を作って、画面に渡す。

```
入力中の値 ──→ 入力の写し ─────┐
（4.2.1）     （4.2.2）        │
initialInput ──────────────────┤
isCheckingInput ───────────────┼──→ 画面の状態 ──→ 画面
inputStatus ───────────────────┘    （4.2.3）
```

| コンストラクタで受け取るもの | 型 | 意味 |
|---|---|---|
| `ticketSaleRepository` | `TicketSaleRepository` | 受付の Repository |
| `savedStateHandle` | `SavedStateHandle` | 入力中の値を預けるところ |
| `ticketSaleId` | `Long?` | 編集では直す受付の `id`、登録では `null`。`save` でも使うので、`private val` で持つ |

#### 4.2.1 入力中の値

| 値 | プロパティ | 型 | 始めの値 | `SavedStateHandle` に預けるか | 画面から直接見えるか |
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
| 入力画面の段階（4.2.3） | `inputStatus` | `InputStatus` | `initialInput`（4.2.2）が `null` の場合は `LOADING`、`null` でない場合は `EDITING` | 預けない | 見えない（`private`） |

編集では、始めの値で作ったあと、保存済みの値を読み込んで入れる（4.2.5）。

イベント名、受付の種類、推し、申込 URL のほかは、Compose の状態（`mutableStateOf`）で持つ。預けるかどうかで、作り方が変わる。

| 値 | 作り方 | 預けるときのキー |
|---|---|---|
| イベント名、受付の種類、推し、申込 URL | `savedStateHandle.saveable(saver = TextFieldState.Saver)` で、`TextFieldState` を作る | プロパティの名前から自動で付く |
| 受付の方式、申込開始の日時、締切の日時、当落発表の日時、`isCheckingInput` | `savedStateHandle.saveable` で、`mutableStateOf` を作る | プロパティの名前から自動で付く |
| `inputStatus` | `mutableStateOf` だけで作る | — |

アプリが裏で止められて、戻ったときは、次の値から始める。

| 値 | 始める値 |
|---|---|
| 預けるもの | 預けた値 |
| 預けないもの | 表の「始めの値」 |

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

`TicketSaleInput` は、`SavedStateHandle` に預けられるように、`java.io.Serializable` を実装する。

入力を変えたかを調べるために、元の値を写しの形で 1 つ持つ。

| 値 | プロパティ | 型 | `SavedStateHandle` に預けるか | 画面から直接見えるか |
|---|---|---|---|---|
| 元の値 | `initialInput` | `TicketSaleInput?`（`var`） | 預ける。`savedStateHandle.saveable` で、`mutableStateOf` を作る | 見えない（`private`） |

| `ticketSaleId` | `initialInput` の始めの値 | そのあと |
|---|---|---|
| `null`（登録） | すべての項目が、上の表の「空のときの値」の写し | 変わらない |
| `null` でない（編集） | `null`（まだ読み込んでいない） | 読み終わったら、読み込んだ受付の写しになる（4.2.5） |

- `initialInput`、`inputStatus`、`uiState` は、この順に上から置く

受付（`TicketSale`）から写しを作る関数（`TicketSale.toTicketSaleInput`）は、`TicketSaleInput.kt` に置く。公開範囲は `public`（何も書かない）。受け取るものはなく、`TicketSaleInput` を返す。

| 写しの項目 | 受付の値 | 入れる値 |
|---|---|---|
| `eventName`、`saleType`、`saleMethod` | 常に | 受付の同じ名前の項目の値 |
| `oshiName`、`applicationUrl` | `null` でない | 受付の同じ名前の項目の値 |
| | `null` | `""` |
| `applicationStartAt`、`applicationDeadlineAt`、`resultAnnouncementAt` | 常に | 受付の同じ名前の項目の値。`null` の場合は `null` |

写しは、次のところで使う。

| 使うところ | 使い方 |
|---|---|
| 画面の状態を作る（4.2.3） | `createUiState` の中で、写しの値を画面の状態に入れる |
| 決まりを確かめる（4.3） | 写しを `validateTicketSaleInput` に渡す |
| 保存する（4.4） | 写しを `toTicketSale` で受付（`TicketSale`）に変換する |
| 入力を変えたかを調べる（4.2.3） | 元の値（`initialInput`）と、今の写しを `==` で比べる |

#### 4.2.3 画面の状態

入力画面の段階（`InputStatus`）は、`enum class` で作り、`TicketSaleInputUiState.kt` に置く。

| 値 | 意味 | 次に変わるとき |
|---|---|---|
| `LOADING` | 読み込み中。編集で、保存済みの値をまだ読み終わっていない | 受付があったら `EDITING`、なかったら `NOT_FOUND` になる（4.2.5） |
| `EDITING` | 入力中。まだ保存していない。登録と編集の両方で使う | 保存を押して、4.3 の決まりをすべて満たしている場合、`SAVING` になる |
| `SAVING` | 保存中。データベースに書いている | 成功したら `SAVED`、直す受付がなかったら `NOT_FOUND`、ほかの理由で失敗したら `FAILED` になる（4.4） |
| `FAILED` | 保存失敗。メッセージをまだ出し終えていない。入力は続けられる | メッセージが消えたら、`EDITING` になる。メッセージが消える前に保存を押して、4.3 の決まりをすべて満たしている場合、`SAVING` になる |
| `SAVED` | 保存済み。書き終わった | 変わらない。画面を閉じる（4.6） |
| `NOT_FOUND` | 直す受付がデータベースにない | 変わらない。一覧に戻る（4.6） |

画面の状態（`TicketSaleInputUiState`）は、写し、元の値（`initialInput`）、`isCheckingInput`、`inputStatus` から作る。

| 項目 | 型 | 条件 | 入れる値 |
|---|---|---|---|
| `saleMethod` | `SaleMethod?` | 常に | 写しの `saleMethod` |
| `applicationStartAt` | `Instant?` | 常に | 写しの `applicationStartAt` |
| `applicationDeadlineAt` | `Instant?` | 常に | 写しの `applicationDeadlineAt` |
| `resultAnnouncementAt` | `Instant?` | 常に（先着を選んでいるときも） | 写しの `resultAnnouncementAt` |
| `messages` | `TicketSaleInputMessages` | `isCheckingInput` が `false` | すべての項目が `null` の `TicketSaleInputMessages()` |
| | | `isCheckingInput` が `true` | 写しを `validateTicketSaleInput`（4.3）に渡した結果 |
| `inputStatus` | `InputStatus` | 常に | `inputStatus` の値 |
| `isInputChanged` | `Boolean` | 元の値（`initialInput`）が `null`（まだ読み込んでいない） | `false` |
| | | 写しが、元の値（`initialInput`）と同じ（`==`） | `false` |
| | | 写しが、元の値と違う。文字の欄に空白だけを打った場合も含む | `true` |

画面の状態は、`uiState`（`StateFlow<TicketSaleInputUiState>`）で画面に渡す。`createUiState`（4.2.4）を `snapshotFlow` で囲んで変化を見張り、`stateIn` で `StateFlow` にする。次のときに作る。

| とき | 動き |
|---|---|
| 画面を開いたとき | そのときの値から作り、すぐに渡す |
| 4.2.1 の表の値か、`initialInput` のどれか 1 つが変わったとき | 作り直して渡す |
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
| `clearSaveFailure` | なし | 保存に失敗したメッセージが消えた | `inputStatus` が `FAILED` の場合、`EDITING` に変える。ほかの値の場合、何もしない |

ViewModel の中だけで使う関数（`private`）は、次のとおり。

| 関数 | 受け取るもの | 返すもの | 動き |
|---|---|---|---|
| `currentInput` | なし | `TicketSaleInput` | 今の入力中の値から、写しを作る（4.2.2 の表） |
| `createUiState` | なし | `TicketSaleInputUiState` | `currentInput` で作った写し、`initialInput`、`isCheckingInput`、`inputStatus` から、画面の状態を作る（4.2.3 の表） |
| `loadTicketSale` | 直す受付の `id`（`Long`） | なし | 保存済みの値を読み込み、入力中の値と `initialInput` に入れる（4.2.5） |

`companion object` に、factory を返す関数を置く。

| 関数 | 受け取るもの | 返すもの | 動き |
|---|---|---|---|
| `createFactory` | `ticketSaleId`（`Long?`） | `ViewModelProvider.Factory` | `viewModelFactory` と `initializer` で factory を作る。`initializer` の中で、`appContainer` の `ticketSaleRepository`、`createSavedStateHandle()` の結果、受け取った `ticketSaleId` を渡して、ViewModel を作る |

#### 4.2.5 保存済みの値の読み込み

ViewModel が作られたとき（`init`）に、読み込むかどうかを決める。`init` は、すべてのプロパティより下に置く。

| 場面 | `ticketSaleId` | `initialInput` | 動き |
|---|---|---|---|
| 登録で開いた | `null` | `null` でない | 読み込まない |
| 編集で初めて開いた | `null` でない | `null` | `loadTicketSale` を呼ぶ |
| 編集で読み込んでいるあいだに裏で止められ、戻った | `null` でない | `null` | `loadTicketSale` を呼ぶ |
| 編集で読み終わったあとに裏で止められ、戻った | `null` でない | `null` でない（預けた値） | 読み込まない。入力中の値は、預けた値のまま |

- 画面を回転しても、ViewModel は作り直されないので、もう一度読み込まない

`loadTicketSale` は、`viewModelScope.launch` の中で、`TicketSaleRepository` の `getById` を呼ぶ。結果で、次のとおりに動く。

| `getById` の結果 | 動き |
|---|---|
| `null` でない | 下の「値を入れる順」のとおりに入れる |
| `null` | `inputStatus` を `NOT_FOUND` に変える |
| 例外が投げられた | 捕捉しない（異常終了） |

値を入れる順は、次のとおり。

| 順 | すること |
|---|---|
| 1 | 読み込んだ受付から、`toTicketSaleInput`（4.2.2）で写しを作る |
| 2 | `eventNameState`、`saleTypeState`、`oshiNameState`、`applicationUrlState` に、写しの文字を `setTextAndPlaceCursorAtEnd` で入れる |
| 3 | `saleMethod`、`applicationStartAt`、`applicationDeadlineAt`、`resultAnnouncementAt` に、写しの値を入れる |
| 4 | `initialInput` に、写しを入れる |
| 5 | `inputStatus` を `EDITING` に変える |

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
- 今より前の日時（すでに過ぎた日時）も、そのまま保存できる。保存した受付は、一覧の「終わった受付」に並ぶ（2.2.2）
- 決まりを確かめる関数（`validateTicketSaleInput`）は、入力の写しを受け取り、項目ごとのメッセージ（`TicketSaleInputMessages`）を返す。満たしている項目のメッセージは `null` にする

### 4.4 保存を押したとき

保存のボタンは、出ているあいだ、いつでも押せる。押すと、画面が ViewModel の `save` を呼ぶ。`save` の動きは、`inputStatus`（4.2.3）と入力で決まる。

| `inputStatus` | 4.3 の決まり | 動き |
|---|---|---|
| `EDITING`、`FAILED` | すべて満たしている | 下の「保存の順」のとおりに保存する |
| | 満たしていないものがある | 保存しない。`isCheckingInput` を `true` に変える（メッセージが出る。4.2.3） |
| `LOADING`、`SAVING`、`SAVED`、`NOT_FOUND` | 確かめない | 保存の処理を始めない（続けて 2 回押しても、登録は 1 件） |

- 「すべて満たしている」は、今の写しを `validateTicketSaleInput`（4.3）に渡した結果が、すべての項目が `null` の `TicketSaleInputMessages()` と等しい（`==`）こととする

保存の順は、次のとおり。

| 順 | 動かす場所 | すること |
|---|---|---|
| 1 | `viewModelScope.launch` の前 | `inputStatus` を `SAVING` に変える |
| 2 | `viewModelScope.launch` の前 | `currentInput` で作った写しを、`toTicketSale` で受付（`TicketSale`）に変換する。`id` には、`ticketSaleId` が `null` の場合は `0`、`null` でない場合は `ticketSaleId` を渡す |
| 3 | `viewModelScope.launch` の中 | 受付を `TicketSaleRepository` に渡す。`ticketSaleId` が `null` の場合は `insert`、`null` でない場合は `update` を呼ぶ |
| 4 | `viewModelScope.launch` の中 | `insert` か `update` の結果で、下の表のとおりに動く |

例外は、表の上から順に捕捉する。

| `insert` か `update` の結果 | 動き |
|---|---|
| 成功した | `inputStatus` を `SAVED` に変える |
| 取り消された（`CancellationException`）。保存中に入力画面が閉じられたときなど | `inputStatus` を変えず、例外を投げ直す |
| 直す受付がなかった（`TicketSaleNotFoundException`）。`update` だけが投げる | `inputStatus` を `NOT_FOUND` に変える |
| ほかの例外（`Exception`）が投げられた | 例外を `Log.e` でログに残し、`inputStatus` を `FAILED` に変える |

- ログのタグは `TicketSaleInputViewModel`、メッセージは「受付を保存できなかった」とする
- 例外を捕捉するのは、`insert` と `update` だけにする。`toTicketSale` の例外は捕捉しない（異常終了）

保存に失敗したメッセージは、描く関数（`TicketSaleInputScreen`）が、画面の状態の `inputStatus` を `LaunchedEffect` で見て出す。

| とき | 動き |
|---|---|
| `inputStatus` が `FAILED` になった | 画面の下のメッセージ（Snackbar）で「保存できませんでした。もう一度お試しください」を出す。ボタンは付けない。短い時間（`SnackbarDuration.Short`）で消す |
| メッセージが消えた | ViewModel の `clearSaveFailure`（4.2.4）を呼ぶ |
| メッセージが出ているあいだに、画面を回転した | 同じメッセージを、もう一度出す |
| メッセージが出ているあいだに保存を押し、`inputStatus` が `SAVING` になった | メッセージを消す |

`toTicketSale` は、`id`（`Long`。既定の値は `0`）を受け取り、写しを次のとおりに受付に変換する。

| 項目 | 条件 | 保存する値 |
|---|---|---|
| `id` | 常に | 受け取った `id`。`0` の場合は、`insert` したときにデータベースが振る |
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
| 1 | `Text` | `value` が `null` でない | 端末のタイムゾーンで見た日時を、`formatDateTime`（1.4）で `2027-01-20 23:59` の形にして出す。`modifier` は `weight(1f)` |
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
| 登録で保存した | 一覧に戻る。一覧には、保存した受付が並び順（2.2.2）どおりの位置に入っている |
| 編集で保存した | 詳細に戻る。詳細には、直した値が出ている |
| 編集で開いたとき、または保存を押したときに、直す受付がデータベースになかった（`inputStatus` が `NOT_FOUND`） | 確かめのダイアログを出さずに、一覧に戻る。メッセージは出さない |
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

## 5. エラーのときの扱い

エラーのメッセージは、画面の下に短く出す（Snackbar）。メッセージが「なし」のものは、何も出さない。

| 起きること | 起きる場面の例 | 動き | メッセージ |
|---|---|---|---|
| 保存に失敗する | 端末の空き容量がない | 入力画面に残る。入れた内容はそのまま（4.4） | 保存できませんでした。もう一度お試しください |
| 削除に失敗する | 端末の空き容量がない | 詳細画面に残る | 削除できませんでした。もう一度お試しください |
| 受付の読み込みに失敗する（一覧、詳細、編集） | データベースのファイルが壊れている | 例外を捕捉しない（異常終了） | なし |
| 申込ページを開けない | ブラウザが入っていない、URL の形が正しくない | 詳細画面に残る | 申込ページを開けませんでした |
| 詳細画面を開いたら、その受付がデータベースにない | アプリが裏で止められ、戻ってくるまでのあいだに受付が消えていた | 一覧に戻る | なし |
| 入力画面を編集で開いたら、その受付がデータベースにない | 詳細画面で編集を押してから、読み終わるまでのあいだに受付が消えていた | 一覧に戻る（4.2.5） | なし |
| 編集で保存を押したら、その受付がデータベースにない | 入力画面を開いているあいだか、アプリが裏で止められているあいだに受付が消えていた | 一覧に戻る。入れた内容は残らない（4.4） | なし |
| 削除のダイアログで「削除」を押したら、その受付がデータベースにない | ダイアログを開いているあいだに受付が消えていた | 一覧に戻る | なし |
