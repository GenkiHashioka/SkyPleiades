# 0006 - 画面の移り方には Jetpack Navigation 3 を使う

**ステータス**: 採用
**日付**: 2026-11-29

## 背景

#10 で、一覧、詳細、入力の 3 つの画面を作る（[基本設計書](../architecture.md) の 3 章）。画面の移り方では、今までに開いた画面の履歴（バックスタック）を持ち、戻るボタンで 1 つずつ戻れるようにする必要がある。

画面をつなぐライブラリを、最初の画面を作る #10 で決める必要があった。Jetpack には、Navigation Compose（Navigation 2 系）と Navigation 3 の 2 つがある。Navigation 3 は、2025 年 11 月に 1.0 が安定版になった（[Android Developers Blog](https://android-developers.googleblog.com/2025/11/jetpack-navigation-3-is-stable.html)）。

## 決定

画面の移り方には、Jetpack Navigation 3 を使う。バックスタックは、アプリの側で持つリストとして扱う。

## 得られるもの

- **画面の移り方も、状態として扱える**：バックスタックは自分で持つリストなので、進むときは足し、戻るときは消す。基本設計書 1.1 の「状態を持ち、状態から画面を描く」考え方が、そのまま当てはまる
- **中で何が起きているかが見えやすい**：バックスタックがライブラリの中に隠れない
- **あとで移行せずに済む**：Google は、Navigation Compose を使っているアプリにも Navigation 3 への移行を検討するよう勧めている

## 犠牲にするもの

- **解説の記事が少ない**：新しいライブラリなので、日本語の記事は Navigation Compose より少ない。公式のガイドとサンプル（recipes）を中心に読む
- **バックスタックの扱いを、自分で書く量が増える**：Navigation Compose の `NavController` が代わりにしていたことの一部を、自分で書く

## 検討した代替案

- **Navigation Compose（Navigation 2 系）**：使われてきた期間が長く、解説の記事が多い。ただ、バックスタックをライブラリの中（`NavController`）が持つので、中で何が起きているかが見えにくい。Google が Navigation 3 への移行を勧めているので、新しく始めるなら移行の手間を先に払う形になる。却下
- **ライブラリを使わず、自分で状態を持って画面を切り替える**：仕組みはいちばんよく分かる。ただ、戻るボタンの扱いや、アプリが裏で止められたあとの履歴の復元を、自分で作ることになる。却下

## 関連

- [基本設計書](../architecture.md) の 3 章
- [ADR 0004 - 画面の層とデータの層に分け、Repository を置き、ドメイン層は置かない](0004-ui-and-data-layers-with-repository.md)
- Issue #10 — この判断をした Issue
