# ローカル回帰試験

Java 11 以上の JDK と Apache Tomcat 10.1（JSP が利用できる配布物）が必要です。
リポジトリのルートから、Tomcat 配布物のディレクトリを指定して実行します。

```sh
export CATALINA_HOME=/path/to/apache-tomcat-10.1
tmp=$(mktemp -d)
mkdir "$tmp/classes"
cp="$CATALINA_HOME/lib/*:$CATALINA_HOME/bin/tomcat-juli.jar"
javac --release 11 -encoding UTF-8 -cp "$cp" -d "$tmp/classes" \
  src/main/java/sugoroku/SugorokuServlet.java tests/SessionIsolationTest.java
java -cp "$tmp/classes:$cp" sugoroku.SessionIsolationTest \
  "$PWD/src/main/webapp" "$tmp/tomcat"
```

本番への通信はありません。127.0.0.1 の空きポートで Tomcat を起動し、2つの独立した
Cookie セッションで進行位置、同時サイコロ、表示の再読み込み、ゴール、リスタートを検証します。
アプリを配備するときは、追跡済みの古い `build/classes` ではなくソースをクリーンビルドしてください。
